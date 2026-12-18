package com.tinyfishing;

import com.hypixel.hytale.logger.HytaleLogger;
import com.tinyfishing.config.TinyFishingConfigLoader;
import com.tinyfishing.data.ResourceTextLoader;
import com.tinyfishing.fishing.CodexService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Set;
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
                assertEquals(slot.nameKey(), item.getDocument("TranslationProperties").getString("Name").getValue());
                assertNotNull(assets.getEntry("Common/" + slot.iconPath()), slot.iconPath());
            }
            assertTrue(vanilla.isEmpty(), "New fish missing from the codex: " + vanilla);
        }
    }

    @Test
    void regionsRewardsAndTranslationsExist() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        try (var assets = new ZipFile(System.getProperty("hytale.assets"))) {
            Set<String> ids = assets.stream().map(e -> e.getName())
                .filter(p -> p.startsWith("Server/Environments/") || p.startsWith("Server/Item/Items/"))
                .map(p -> p.substring(p.lastIndexOf('/') + 1)).collect(Collectors.toSet());
            config.prizeItems().forEach(id -> assertTrue(ids.contains(id + ".json"), id));
            for (var region : config.fishingRegions()) {
                region.environmentIds().forEach(id -> assertTrue(ids.contains(id + ".json"), id));
                region.trashEntries().forEach(e -> assertTrue(ids.contains(e.itemId() + ".json"), e.itemId()));
            }
            for (String locale : new String[]{"en-US", "es-ES"}) {
                String path = "Server/Languages/" + locale + "/server.lang";
                String base = read(assets, path);
                String mod = new ResourceTextLoader().loadRequired(path);
                for (var slot : config.codexEntries()) {
                    String key = slot.nameKey().substring("server.".length());
                    assertTrue(base.contains(key + " = "), key);
                }
                for (var region : config.fishingRegions()) {
                    assertTrue(mod.contains("tinyFishing.region." + region.regionId() + " = "), region.regionId());
                }
            }
        }
    }
}
