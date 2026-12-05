package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.TextureDecoder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record PlainSpec(ResourceLocation texture) implements ITextureSpec {

    @Override
    public Set<TextureRef<?>> dependencies() {
        return Set.of();
    }

    @Override
    public NativeImage compile(Map<TextureRef<?>, TextureAsset<?>> assets) throws IOException {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(TextureDecoder.toTextureFilePath(texture))) {
            return NativeImage.read(stream);
        }
    }

    @Override
    public Optional<ResourceLocation> vanillaFile(Map<TextureRef<?>, TextureAsset<?>> assets) {
        return Optional.of(TextureDecoder.toTextureFilePath(texture));
    }
}