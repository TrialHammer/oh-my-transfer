package ink.ziip.ohmytransfer.config;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Brings an existing config.yml up to date with the bundled one after a plugin upgrade.
 */
public final class ConfigUpdater {
    private static final String VERSION_KEY = "config-version";
    private static final Set<String> USER_OWNED = Set.of("servers", "wormholes.server-map");

    private ConfigUpdater() {
    }

    public static Settings load(JavaPlugin plugin, boolean allowSecretGeneration) {
        try (var resource = plugin.getResource("config.yml")) {
            if (resource == null) throw new IllegalArgumentException("Missing bundled config.yml");
            return load(plugin.getDataFolder().toPath().resolve("config.yml"), resource.readAllBytes(),
                    allowSecretGeneration, plugin.getLogger());
        } catch (IOException e) {
            throw new IllegalArgumentException("Cannot read config.yml", e);
        }
    }

    static Settings load(Path file, byte[] bundled, boolean allowSecretGeneration, Logger logger) {
        try {
            ConfigDisk.Snapshot disk = ConfigDisk.read(file);
            if (!disk.exists() && !allowSecretGeneration) {
                throw new IllegalArgumentException("config.yml is missing. Restore it before reloading.");
            }
            YamlConfiguration defaults = parse(bundled);
            int current = version(defaults);
            if (current == 0) throw new IllegalArgumentException("Missing schema version in bundled config.yml");
            YamlConfiguration candidate = disk.exists() ? parse(disk.original()) : defaults;
            int installed = disk.exists() ? version(candidate) : 0;
            if (installed > current) {
                throw new IllegalArgumentException("config.yml uses schema " + installed + ", supported up to " + current);
            }
            List<String> added = disk.exists() ? addMissingKeys(candidate, defaults, USER_OWNED) : List.of();
            boolean generate = allowSecretGeneration && candidate.isString("secret")
                    && candidate.getString("secret").isBlank();
            if (generate) {
                byte[] secret = new byte[Settings.MIN_SECRET_BYTES];
                new SecureRandom().nextBytes(secret);
                candidate.set("secret", Base64.getEncoder().encodeToString(secret));
            }
            candidate.set(VERSION_KEY, current);
            // Always validate before persisting, especially before rotating any shared credential.
            Settings settings = Settings.load(candidate);
            if (!disk.exists() || installed < current || !added.isEmpty() || generate) {
                Path backup = disk.save(candidate.saveToString().getBytes(StandardCharsets.UTF_8), ".v" + installed);
                if (backup != null) logger.info("Backed up upgraded config.yml to " + backup.getFileName());
            }
            if (generate) logger.warning("Generated a random shared secret. Copy it to every server in the network.");
            return settings;
        } catch (IOException | InvalidConfigurationException e) {
            throw new IllegalArgumentException("Cannot load or safely update config.yml", e);
        }
    }

    private static YamlConfiguration parse(byte[] bytes) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().parseComments(true);
        yaml.loadFromString(ConfigDisk.utf8(bytes));
        return yaml;
    }

    private static int version(YamlConfiguration yaml) {
        Object value = yaml.get(VERSION_KEY);
        if (value == null) return 0;
        if (value instanceof Integer number && number >= 0) return number;
        throw new IllegalArgumentException(VERSION_KEY + " must be a non-negative integer");
    }

    /**
     * Copies every key that exists in {@code defaults} but not in {@code config}, together with its comments.
     * Existing values are never changed. Sections in {@code userOwned} are skipped entirely, because their
     * children are user data (e.g. the example server under {@code servers}) rather than options.
     *
     * @return the paths of the added values
     */
    public static List<String> addMissingKeys(ConfigurationSection config, ConfigurationSection defaults,
                                              Set<String> userOwned) {
        List<String> added = new ArrayList<>();
        merge(config, defaults, userOwned, "", added);
        return added;
    }

    private static void merge(ConfigurationSection config, ConfigurationSection defaults, Set<String> userOwned,
                              String parent, List<String> added) {
        for (String key : defaults.getKeys(false)) {
            String path = parent.isEmpty() ? key : parent + "." + key;
            if (VERSION_KEY.equals(path) || userOwned.contains(path)) continue;
            boolean present = config.contains(key, true);
            Object bundled = defaults.get(key);
            if (bundled instanceof ConfigurationSection children) {
                ConfigurationSection target = present
                        ? config.getConfigurationSection(key) : config.createSection(key);
                if (target != null) merge(target, children, userOwned, path, added);
            } else if (!present) {
                config.set(key, bundled);
                added.add(path);
            }
            if (!present) {
                config.setComments(key, defaults.getComments(key));
                config.setInlineComments(key, defaults.getInlineComments(key));
            }
        }
    }
}
