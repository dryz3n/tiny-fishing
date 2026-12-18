package com.tinyfishing.ui;

import com.hypixel.hytale.logger.HytaleLogger;
import com.tinyfishing.config.TinyFishingConfigLoader;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.zip.ZipFile;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import static org.junit.jupiter.api.Assertions.*;

class FishSilhouetteTest {
    @Test
    void hidesColorsAndPreservesTransparency() throws IOException {
        var image = new BufferedImage(4, 1, BufferedImage.TYPE_INT_ARGB);
        image.setRGB(1, 0, 0xffff0000);
        image.setRGB(2, 0, 0xff00ff00);
        image.setRGB(3, 0, 0x800000ff);
        var input = new ByteArrayOutputStream();
        ImageIO.write(image, "png", input);
        var shadow = ImageIO.read(new ByteArrayInputStream(FishSilhouette.render(input.toByteArray())));
        assertEquals(0, shadow.getRGB(0, 0));
        assertEquals(shadow.getRGB(1, 0), shadow.getRGB(2, 0));
        assertEquals(255, shadow.getRGB(1, 0) >>> 24);
        assertEquals(128, shadow.getRGB(3, 0) >>> 24);
    }

    @Test
    @EnabledIfSystemProperty(named = "hytale.assets", matches = ".+")
    void everyShadowMatchesItsOwnGamePortrait() throws IOException {
        var config = new TinyFishingConfigLoader(HytaleLogger.getLogger()).loadBundled();
        try (var assets = new ZipFile(System.getProperty("hytale.assets"))) {
            for (var slot : config.codexEntries()) {
                byte[] portrait;
                try (var input = assets.getInputStream(assets.getEntry("Common/" + slot.iconPath()))) {
                    portrait = input.readAllBytes();
                }
                var image = ImageIO.read(new ByteArrayInputStream(portrait));
                var shadow = ImageIO.read(new ByteArrayInputStream(FishSilhouette.render(portrait)));
                assertEquals(image.getWidth(), shadow.getWidth());
                assertEquals(image.getHeight(), shadow.getHeight());
                for (int y = 0; y < image.getHeight(); y++) {
                    for (int x = 0; x < image.getWidth(); x++) {
                        assertEquals(image.getRGB(x, y) >>> 24, shadow.getRGB(x, y) >>> 24, slot.id());
                    }
                }
            }
        }
    }
}
