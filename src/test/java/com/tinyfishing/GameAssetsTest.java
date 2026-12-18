package com.tinyfishing;

import com.hypixel.hytale.logger.HytaleLogger;
import com.tinyfishing.config.TinyFishingConfigLoader;
import com.tinyfishing.fishing.CodexService;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.zip.ZipFile;
import org.bson.BsonDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.*;

@EnabledIfSystemProperty(named = "hytale.assets", matches = ".+")
class GameAssetsTest {
    private static String read(ZipFile assets, String path) throws IOException {
        var entry = assets.getEntry(path);
        assertNotNull(entry, path);
        try (var stream = assets.getInputStream(entry)) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void everyAquaticRoleIsCatchableInEachOfItsWorldAndBeaconEnvironments() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        Map<String, String> fishByRole = new HashMap<>();
        for (var fish : config.fishDefinitions()) {
            String role = fish.itemId().replaceFirst("^Fish_", "").replaceFirst("_Item$", "");
            assertNull(fishByRole.put(role, fish.id()), role);
        }
        Map<String, Set<String>> catches = new HashMap<>();
        for (var region : config.fishingRegions()) {
            var ids = region.fishEntries().stream().map(e -> e.targetId()).collect(Collectors.toSet());
            assertEquals(region.fishEntries().size(), ids.size(), region.regionId());
            region.environmentIds().forEach(env -> catches.put(env, ids));
        }
        try (var assets = new ZipFile(System.getProperty("hytale.assets"))) {
            var roles = assets.stream().map(e -> e.getName())
                .filter(p -> p.startsWith("Server/NPC/Roles/Aquatic/") && p.endsWith(".json"))
                .map(p -> p.substring(p.lastIndexOf('/') + 1, p.length() - 5)).collect(Collectors.toSet());
            assertEquals(roles, fishByRole.keySet());
            var spawns = assets.stream().map(e -> e.getName())
                .filter(p -> p.matches("Server/NPC/Spawn/(World|Beacons)/.*\\.json") && !p.contains("/Tests/")).toList();
            var missing = new TreeSet<String>();
            var matched = new HashSet<String>();
            for (String path : spawns) {
                var spawn = BsonDocument.parse(read(assets, path));
                if (!spawn.isArray("Environments") || !spawn.isArray("NPCs")) {
                    continue;
                }
                for (var npc : spawn.getArray("NPCs")) {
                    var role = npc.asDocument().getString("Id", null);
                    if (role == null || !roles.contains(role.getValue())) {
                        continue;
                    }
                    var fish = fishByRole.get(role.getValue());
                    for (var env : spawn.getArray("Environments")) {
                        String id = env.asString().getValue();
                        matched.add(id);
                        if (!catches.getOrDefault(id, Set.of()).contains(fish)) {
                            missing.add(id + " / " + fish);
                        }
                    }
                }
            }
            assertFalse(matched.isEmpty(), "No aquatic spawns found in the game archive");
            assertTrue(missing.isEmpty(), "Missing habitat matches: " + missing);
        }
    }

    @Test
    void allVanillaFishHaveMatchingItemsIconsNamesAndBaseQualities() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        var codex = new CodexService(config);
        try (var assets = new ZipFile(System.getProperty("hytale.assets"))) {
            var vanilla = assets.stream().map(e -> e.getName())
                .filter(p -> p.matches("Server/Item/Items/Fish/Fish_.*_Item\\.json")).collect(Collectors.toSet());
            for (var fish : config.fishDefinitions()) {
                var slot = codex.forFish(fish.id()).slot();
                String path = "Server/Item/Items/Fish/" + fish.itemId() + ".json";
                assertTrue(vanilla.remove(path), path);
                var item = BsonDocument.parse(read(assets, path));
                assertTrue(fish.rarity().equalsIgnoreCase(item.getString("Quality").getValue()), fish.id());
                assertEquals(slot.displayName(), fish.displayName(), fish.id());
                assertEquals(slot.nameKey(), item.getDocument("TranslationProperties").getString("Name").getValue());
                String role = fish.itemId().replaceFirst("^Fish_", "").replaceFirst("_Item$", "");
                assertEquals("Icons/ModelsGenerated/" + role + ".png", slot.iconPath());
                assertNotNull(assets.getEntry("Common/" + slot.iconPath()), slot.iconPath());
            }
            assertTrue(vanilla.isEmpty(), "New fish missing from the codex: " + vanilla);
        }
    }

    @Test
    void regionsRewardsAndFishNamesExist() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        try (var assets = new ZipFile(System.getProperty("hytale.assets"))) {
            Set<String> environments = assets.stream().map(e -> e.getName())
                .filter(p -> p.startsWith("Server/Environments/"))
                .map(p -> p.substring(p.lastIndexOf('/') + 1)).collect(Collectors.toSet());
            Set<String> ids = assets.stream().map(e -> e.getName())
                .filter(p -> p.startsWith("Server/Item/Items/"))
                .map(p -> p.substring(p.lastIndexOf('/') + 1)).collect(Collectors.toSet());
            config.prizeItems().forEach(id -> assertTrue(ids.contains(id + ".json"), id));
            for (var region : config.fishingRegions()) {
                region.environmentIds().forEach(id -> assertTrue(environments.contains(id + ".json"), id));
                region.trashEntries().forEach(e -> assertTrue(ids.contains(e.itemId() + ".json"), e.itemId()));
            }
            for (String locale : new String[]{"en-US", "es-ES"}) {
                String path = "Server/Languages/" + locale + "/server.lang";
                var base = new Properties();
                base.load(new StringReader(read(assets, path)));
                for (var slot : config.codexEntries()) {
                    String key = slot.nameKey().substring("server.".length());
                    assertFalse(base.getProperty(key, "").isBlank(), locale + " " + key);
                    if (locale.equals("en-US")) {
                        assertEquals(base.getProperty(key), slot.displayName(), key);
                    }
                }
            }
        }
    }
}
