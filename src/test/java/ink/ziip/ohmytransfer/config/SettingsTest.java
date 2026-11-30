package ink.ziip.ohmytransfer.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    private static final String SECRET = Base64.getEncoder().encodeToString(new byte[32]);

    @Test
    void singleServerIdIsStillSupported() throws Exception {
        Settings settings = load("");
        assertEquals("survival", settings.serverId());
        assertEquals(List.of("survival"), settings.serverIds());
        assertEquals("123", loadWithSecret("server-id: 123\n").serverId());
    }

    @Test
    void firstServerIdIsPrimaryAndAllNamesMatchExactly() throws Exception {
        Settings settings = loadWithSecret("""
                server-id:
                  - survival
                  - " smp "
                  - old-survival
                  - survival
                """);
        assertEquals("survival", settings.serverId());
        assertEquals(List.of("survival", "smp", "old-survival"), settings.serverIds());
        for (String id : settings.serverIds()) {
            assertTrue(settings.isLocalServer(id));
        }
        assertFalse(settings.isLocalServer("SMP"));
        assertFalse(settings.isLocalServer("creative"));
    }

    @Test
    void rejectsEmptyOrInvalidServerIds() {
        for (String value : List.of("[]", "[survival, '']", "[survival, 'two words']", "[survival, old.survival]",
                "[survival, ReLoAd]", "[survival, null]", "[survival, 123]", "{primary: survival}")) {
            var error = assertThrows(IllegalArgumentException.class,
                    () -> loadWithSecret("server-id: " + value + "\n"), value);
            assertTrue(error.getMessage().contains("server-id"), error.getMessage());
        }
    }

    @Test
    void floodgateBypassDefaultsToEnabled() throws Exception {
        assertTrue(load("").floodgateBypass());
    }

    @Test
    void floodgateBypassCanBeDisabled() throws Exception {
        assertFalse(load("receiver:\n  floodgate-bypass: false\n").floodgateBypass());
    }

    @Test
    void mapCompatIsDisabledByDefault() throws Exception {
        Settings.MapCompat mapCompat = load("").mapCompat();
        assertFalse(mapCompat.enabled());
        assertTrue(mapCompat.xaero());
        assertTrue(mapCompat.worldInfo());
        assertEquals(3, mapCompat.joinRepeat());
        assertEquals("", mapCompat.voxelMapServerIdentity());
    }

    @Test
    void mapCompatCanBeConfigured() throws Exception {
        Settings.MapCompat mapCompat = load("""
                map-compat:
                  enabled: true
                  xaero: false
                  world-info: true
                  join-repeat: 5
                  voxelmap-server-identity: "example-network_1"
                """).mapCompat();
        assertTrue(mapCompat.enabled());
        assertFalse(mapCompat.xaero());
        assertTrue(mapCompat.worldInfo());
        assertEquals(5, mapCompat.joinRepeat());
        assertEquals("example-network_1", mapCompat.voxelMapServerIdentity());
    }

    @Test
    void mapCompatJoinRepeatIsBounded() throws Exception {
        assertEquals(1, load("map-compat:\n  join-repeat: 0\n").mapCompat().joinRepeat());
        assertEquals(5, load("map-compat:\n  join-repeat: 99\n").mapCompat().joinRepeat());
    }

    @Test
    void rejectsInvalidVoxelMapIdentities() {
        for (String value : new String[]{"../world", "two words", "UpperCase", "_network", "x".repeat(65)}) {
            assertThrows(IllegalArgumentException.class,
                    () -> load("map-compat:\n  voxelmap-server-identity: \"" + value + "\"\n"), value);
        }
    }

    @Test
    void mapsWormholesPeerNamesWithoutChangingOmtIds() throws Exception {
        assertTrue(load("").wormholes().enabled());
        Settings.Wormholes bridge = load("""
                wormholes:
                  enabled: false
                  server-map:
                    OtherPeer: survival
                    broken: [survival]
                """).wormholes();
        assertFalse(bridge.enabled());
        assertTrue(bridge.mapValid());
        assertEquals("survival", bridge.targetId("OtherPeer"));
        assertEquals("unmapped", bridge.targetId("unmapped"));
        assertEquals("", bridge.targetId("broken"));
    }

    @Test
    void rejectsMalformedWormholesMapWithoutDisablingOmt() throws Exception {
        assertFalse(load("wormholes:\n  server-map: not-a-map\n").wormholes().mapValid());
    }

    private static Settings load(String extra) throws InvalidConfigurationException {
        return loadWithSecret("server-id: survival\n" + extra);
    }

    private static Settings loadWithSecret(String yaml) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString("secret: \"" + SECRET + "\"\n" + yaml);
        return Settings.load(config);
    }
}
