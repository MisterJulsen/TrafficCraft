package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public record MaskedSpec(ITextureSpec mask, ITextureSpec base) implements ITextureSpec {

    @Override
    public Set<TextureRef<?>> dependencies() {
        Set<TextureRef<?>> ids = new HashSet<>();
        ids.addAll(mask.dependencies());
        ids.addAll(base.dependencies());
        return ids;
    }

    @Override
    public NativeImage compile(Map<TextureRef<?>, TextureAsset<?>> assets) throws IOException {
        try (NativeImage maskImage = mask.compile(assets)) {
            NativeImage image = base.compile(assets);
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    int maskX = x * maskImage.getWidth() / image.getWidth();
                    int maskY = y * maskImage.getHeight() / image.getHeight();
                    int maskAlpha = maskImage.getPixelRGBA(maskX, maskY) >>> 24;
                    int abgr = image.getPixelRGBA(x, y);
                    int alpha = (abgr >>> 24) * maskAlpha / 255;
                    image.setPixelRGBA(x, y, (alpha << 24) | (abgr & 0xFFFFFF));
                }
            }
            return image;
        }
    }
}