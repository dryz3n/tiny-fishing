package com.tinyfishing.ui;

import com.hypixel.hytale.logger.HytaleLogger;
import com.hypixel.hytale.server.core.asset.common.CommonAsset;
import com.hypixel.hytale.server.core.asset.common.CommonAssetModule;
import com.hypixel.hytale.server.core.asset.common.CommonAssetRegistry;
import com.tinyfishing.item.CodexEntryDefinition;
import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.foreign.MemorySegment;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import javax.imageio.ImageIO;

/** Generated once from the active pack, after Hytale has registered the portraits. */
public final class FishSilhouette extends CommonAsset {
    private final byte[] png;

    private FishSilhouette(String path, byte[] png) {
        super(path, png);
        this.png = png;
    }

    static String path(CodexEntryDefinition slot) {
        return "UI/Custom/TinyFishing/Silhouettes/" + slot.id() + ".png";
    }

    public static void register(String pack, List<CodexEntryDefinition> slots, HytaleLogger logger) {
        int loaded = 0;
        for (var slot : slots) {
            try {
                var portrait = CommonAssetRegistry.getByName(slot.iconPath());
                if (portrait == null) {
                    throw new IOException("Missing portrait " + slot.iconPath());
                }
                byte[] shadow = render(portrait.getBlob().join());
                CommonAssetModule.get().addCommonAsset(pack, new FishSilhouette(path(slot), shadow), false);
                loaded++;
            } catch (IOException | RuntimeException e) {
                logger.at(Level.WARNING).withCause(e).log("Could not load silhouette for %s", slot.id());
            }
        }
        logger.at(Level.INFO).log("Loaded %d of %d fishing silhouettes", loaded, slots.size());
    }

    static byte[] render(byte[] portrait) throws IOException {
        var image = ImageIO.read(new ByteArrayInputStream(portrait));
        if (image == null) {
            throw new IOException("Unsupported fish portrait");
        }
        int width = image.getWidth();
        int height = image.getHeight();
        var shadow = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        var graphics = shadow.createGraphics();
        try {
            graphics.drawImage(image, 0, 0, null);
            // Keep only the portrait's alpha channel, including translucent edges.
            graphics.setComposite(AlphaComposite.SrcIn);
            graphics.setPaint(new GradientPaint(0, 0, new Color(0x507889), 0, height, new Color(0x28465d)));
            graphics.fillRect(0, 0, width, height);
        } finally {
            graphics.dispose();
        }
        var bytes = new ByteArrayOutputStream();
        ImageIO.write(shadow, "png", bytes);
        return bytes.toByteArray();
    }

    @Override
    protected CompletableFuture<byte[]> getBlob0() {
        return CompletableFuture.completedFuture(png);
    }

    @Override
    protected MemorySegment readBlobPrefix(int length) {
        return MemorySegment.ofArray(png).asSlice(0, Math.min(length, png.length));
    }
}
