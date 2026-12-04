package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.ResourceKey;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;

import java.io.IOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public record MaskedSpec(ITextureSpec mask, ITextureSpec base) implements ITextureSpec {

    @Override
    public Set<ResourceKey<?>> dependencies() {
        Set<ResourceKey<?>> ids = new HashSet<>();
        ids.addAll(mask.dependencies());
        ids.addAll(base.dependencies());
        return ids;
    }

    @Override
    public NativeImage compile(Map<ResourceKey<?>, TextureDefinition<?>> definitions) throws IOException {
        try (NativeImage maskImage = mask.compile(definitions)) {
            NativeImage image = base.compile(definitions);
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