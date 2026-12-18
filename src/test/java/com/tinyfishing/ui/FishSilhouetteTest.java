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
    private static final int QUESTION_MARK = 0xff9dc0c6;
    private static final int BUBBLE = 0xff427088;

    @Test
    void everySlotHasADistinctCenteredSilhouette() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        var shapes = new HashSet<BitSet>();
        for (var slot : config.codexEntries()) {
            try (var input = getClass().getResourceAsStream("/Common/" + slot.silhouettePath())) {
                assertNotNull(input, slot.id());
                var image = ImageIO.read(input);
                assertNotNull(image, slot.id());
                int width = image.getWidth();
                int height = image.getHeight();
                assertEquals(84, width, slot.id());
                assertEquals(56, height, slot.id());
                var shape = new BitSet();
                boolean hasQuestionMark = false;
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int color = image.getRGB(x, y);
                        int alpha = color >>> 24;
                        if (x == 0 || y == 0 || x == width - 1 || y == height - 1) {
                            assertEquals(0, alpha, "Clipped silhouette: " + slot.id());
                        }
                        assertEquals(image.getRGB(x - x % 2, y - y % 2), color, slot.id());
                        if (color == QUESTION_MARK) {
                            hasQuestionMark = true;
                        }
                        if (alpha == 255 && color != BUBBLE) {
                            shape.set(y * width + x);
                        }
                    }
                }
                assertTrue(hasQuestionMark, "Missing pixel question mark: " + slot.id());
                assertTrue(shape.get(height / 2 * width + width / 2), "Empty center: " + slot.id());
                assertTrue(shapes.add(shape), "Duplicate silhouette: " + slot.id());
            }
        }
    }
}
