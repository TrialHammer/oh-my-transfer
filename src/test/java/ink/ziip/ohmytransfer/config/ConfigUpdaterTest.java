package ink.ziip.ohmytransfer.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class ConfigUpdaterTest {
    @TempDir Path directory;

    /** A config.yml written by an older plugin version: no receiver.match-by, user-edited values. */
    private static final String OLD_CONFIG = """
            # my own header comment
            server-id: survival
            secret: "c2VjcmV0c2VjcmV0c2VjcmV0c2VjcmV0c2VjcmV0MTI="
            cookie-key: "omt:ticket"
            ticket-ttl-seconds: 10
            clock-skew-seconds: 5
            receiver:
              require-ticket: false
              bypass-uuids:
              - 069a79f4-44e9-4726-a5be-fca90e38aaf5
              cookie-timeout-millis: 3000
              deny-message: "<red>nope</red>"
            servers:
              lobby:
                host: "10.0.0.1"
                port: 25565
            """;

    private static YamlConfiguration bundledDefaults() throws Exception {
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(
                ConfigUpdaterTest.class.getClassLoader().getResourceAsStream("config.yml")), StandardCharsets.UTF_8)) {
            return YamlConfiguration.loadConfiguration(reader);
        }
    }

    private static YamlConfiguration load(String yaml) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(yaml);
        return config;
    }

    @Test
    void addsNewOptionWithCommentsAndKeepsUserValues() throws Exception {
        YamlConfiguration config = load(OLD_CONFIG);
        YamlConfiguration defaults = bundledDefaults();
        config.setDefaults(defaults); // same setup as JavaPlugin#reloadConfig

        List<String> added = ConfigUpdater.addMissingKeys(config, defaults, Set.of("servers"));
        assertEquals(List.of(
                "receiver.match-by",
                "receiver.floodgate-bypass",
                "map-compat.enabled",
                "map-compat.xaero",
                "map-compat.world-info",
                "map-compat.join-repeat",
                "map-compat.voxelmap-server-identity",
                "wormholes.enabled"), added);

        // Round-trip through the file format, as saveConfig() would.
        YamlConfiguration saved = load(config.saveToString());
        assertEquals("uuid", saved.getString("receiver.match-by"));
        assertFalse(saved.getComments("receiver.match-by").isEmpty(), "comments of the new option are copied");
        assertTrue(saved.getBoolean("receiver.floodgate-bypass"));
        assertFalse(saved.getComments("receiver.floodgate-bypass").isEmpty(),
                "comments of the new option are copied");
        assertFalse(saved.getBoolean("map-compat.enabled"));
        assertTrue(saved.getBoolean("map-compat.xaero"));
        assertTrue(saved.getBoolean("map-compat.world-info"));
        assertEquals(3, saved.getInt("map-compat.join-repeat"));
        assertEquals("", saved.getString("map-compat.voxelmap-server-identity"));
        assertFalse(saved.getComments("map-compat.voxelmap-server-identity").isEmpty());

        assertEquals("survival", saved.getString("server-id"));
        assertEquals(10, saved.getInt("ticket-ttl-seconds"));
        assertFalse(saved.getBoolean("receiver.require-ticket"));
        assertEquals(List.of("069a79f4-44e9-4726-a5be-fca90e38aaf5"), saved.getStringList("receiver.bypass-uuids"));
        assertEquals("<red>nope</red>", saved.getString("receiver.deny-message"));
        assertTrue(config.saveToString().contains("# my own header comment"));
    }

    @Test
    void doesNotMergeExampleServers() throws Exception {
        YamlConfiguration config = load(OLD_CONFIG);
        YamlConfiguration defaults = bundledDefaults();
        config.setDefaults(defaults);

        ConfigUpdater.addMissingKeys(config, defaults, Set.of("servers"));

        YamlConfiguration saved = load(config.saveToString());
        assertEquals(Set.of("lobby"), saved.getConfigurationSection("servers").getKeys(false));
    }

    @Test
    void upToDateConfigIsUnchanged() throws Exception {
        YamlConfiguration defaults = bundledDefaults();
        YamlConfiguration config = load(defaults.saveToString());
        config.setDefaults(defaults);

        assertTrue(ConfigUpdater.addMissingKeys(config, defaults, Set.of("servers")).isEmpty());
    }

    @Test
    void missingSectionIsCreatedWithAllChildren() throws Exception {
        YamlConfiguration config = load("server-id: a\n");
        YamlConfiguration defaults = bundledDefaults();
        config.setDefaults(defaults);

        List<String> added = ConfigUpdater.addMissingKeys(config, defaults, Set.of("servers"));

        assertTrue(added.contains("receiver.require-ticket"));
        assertTrue(added.contains("receiver.match-by"));
        assertFalse(added.contains("server-id"));
        assertTrue(added.stream().noneMatch(path -> path.startsWith("servers")));
        YamlConfiguration saved = load(config.saveToString());
        assertTrue(saved.isConfigurationSection("receiver"));
        assertFalse(saved.contains("servers"));
    }

    @Test
    void legacyConfigKeepsItsSecretAndTargetsDuringUpgrade() throws Exception {
        Path file = directory.resolve("config.yml");
        Files.writeString(file, OLD_CONFIG);
        byte[] before = Settings.load(load(OLD_CONFIG)).secret();
        Settings settings = prepare(file, false);
        assertArrayEquals(before, settings.secret());
        assertEquals(Set.of("lobby"), settings.servers().keySet());
        assertEquals(1, load(Files.readString(file)).getInt("config-version"));
        try (var files = Files.list(directory)) {
            Path backup = files.filter(path -> path.toString().endsWith(".bak")).findFirst().orElseThrow();
            assertEquals(OLD_CONFIG, Files.readString(backup));
        }
    }

    @Test
    void badSurprisingOrFutureConfigIsNotRewritten() throws Exception {
        Path file = directory.resolve("config.yml");
        for (String invalid : List.of("receiver: [", "receiver: false", "config-version: 42", "secret: 5",
                "ticket-ttl-seconds: 9223372036854775807")) {
            String text = OLD_CONFIG + "\n" + invalid;
            Files.writeString(file, text);
            assertThrows(IllegalArgumentException.class, () -> prepare(file, true));
            assertEquals(text, Files.readString(file));
        }
        try (var files = Files.list(directory)) {
            assertEquals(1, files.count(), "invalid edits do not cause backups or staged replacements");
        }
    }

    @Test
    void onlyStartupMayGenerateASecret() throws Exception {
        Path file = directory.resolve("config.yml");
        String noSecret = "server-id: test\nsecret: ''\n";
        Files.writeString(file, noSecret);
        assertThrows(IllegalArgumentException.class, () -> prepare(file, false));
        assertEquals(noSecret, Files.readString(file));
        Settings initial = prepare(file, true);
        assertEquals(Settings.MIN_SECRET_BYTES, initial.secret().length);
        assertArrayEquals(initial.secret(), prepare(file, false).secret());
        byte[] exposed = initial.secret();
        exposed[0] ^= 1;
        assertArrayEquals(initial.secret(), prepare(file, false).secret());
    }

    private Settings prepare(Path file, boolean allowSecretGeneration) throws Exception {
        try (var resource = getClass().getClassLoader().getResourceAsStream("config.yml")) {
            return ConfigUpdater.load(file, Objects.requireNonNull(resource).readAllBytes(),
                    allowSecretGeneration, Logger.getAnonymousLogger());
        }
    }
}
