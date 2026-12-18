package com.tinyfishing.ui;

import com.hypixel.hytale.logger.HytaleLogger;
import com.tinyfishing.config.TinyFishingConfigLoader;
import java.io.IOException;
import java.util.BitSet;
import java.util.HashSet;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FishSilhouetteTest {
    @Test
    void everySlotHasADistinctCenteredSilhouette() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        var shapes = new HashSet<BitSet>();
        for (var slot : config.codexEntries()) {
            try (var input = getClass().getResourceAsStream("/Common/" + slot.silhouettePath())) {
                assertNotNull(input, slot.id());
                var image = ImageIO.read(input);
                assertNotNull(image, slot.id());
                assertEquals(128, image.getWidth(), slot.id());
                assertEquals(112, image.getHeight(), slot.id());
                var shape = new BitSet();
                for (int y = 0; y < 112; y++) {
                    for (int x = 0; x < 128; x++) {
                        int alpha = image.getRGB(x, y) >>> 24;
                        if (x == 0 || y == 0 || x == 127 || y == 111) {
                            assertEquals(0, alpha, "Clipped silhouette: " + slot.id());
                        }
                        if (alpha >= 128) {
                            shape.set(y * 128 + x);
                        }
                    }
                }
                assertTrue(shape.get(56 * 128 + 64), "Empty behind question mark: " + slot.id());
                assertTrue(shapes.add(shape), "Duplicate silhouette: " + slot.id());
            }
        }
    }
}
