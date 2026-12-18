package com.tinyfishing.ui;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.modules.i18n.I18nModule;
import com.tinyfishing.config.TinyFishingConfigLoader;
import com.tinyfishing.data.ResourceTextLoader;
import java.io.IOException;
import java.io.StringReader;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FishingLanguageTest {
    private Properties translations(String language) throws IOException {
        String path = "Server/Languages/" + language + "/server.lang";
        var messages = new Properties();
        messages.load(new StringReader(new ResourceTextLoader().loadRequired(path)));
        return messages;
    }

    @Test
    void englishAndSpanishCoverEveryScreenCommandAndRegion() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        var keys = new HashSet<>(Set.of(
            "items.TinyFishing_Rod.name", "items.TinyFishing_Rod.description",
            "items.TinyFishing_Bobber_Item.name", "items.TinyFishing_Bobber_Item.description",
            "tinyFishing.title", "tinyFishing.found", "tinyFishing.close",
            "tinyFishing.newFish", "tinyFishing.newBest",
            "tinyFishing.commands.tf", "tinyFishing.commands.codex", "tinyFishing.commands.reset",
            "tinyFishing.quality.common", "tinyFishing.quality.uncommon", "tinyFishing.quality.rare",
            "tinyFishing.quality.epic", "tinyFishing.quality.legendary"
        ));
        config.fishingRegions().forEach(region -> keys.add("tinyFishing.region." + region.regionId()));
        var english = translations(I18nModule.DEFAULT_LANGUAGE);
        var spanish = translations("es-ES");
        assertEquals("Fishing Codex", english.getProperty("tinyFishing.title"));
        assertEquals("Códice de pesca", spanish.getProperty("tinyFishing.title"));
        assertEquals(english.stringPropertyNames(), spanish.stringPropertyNames());
        for (String key : keys) {
            assertFalse(english.getProperty(key, "").isBlank(), key);
            assertFalse(spanish.getProperty(key, "").isBlank(), key);
        }
    }
}
