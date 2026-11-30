package de.mrjulsen.trafficcraft.data.v2.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.v2.TextureDefinition;
import de.mrjulsen.trafficcraft.data.v2.TextureId;
import de.mrjulsen.trafficcraft.data.v2.client.decoder.TextureDecoder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record PlainSpec(ResourceLocation texture) implements ITextureSpec {

    @Override
    public Set<TextureId> dependencies() {
        return Set.of();
    }

    @Override
    public NativeImage compile(Map<TextureId, TextureDefinition<?>> definitions) throws IOException {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(TextureDecoder.file(texture))) {
            return NativeImage.read(stream);
        }
    }

    @Override
    public Optional<ResourceLocation> vanillaFile(Map<TextureId, TextureDefinition<?>> definitions) {
        return Optional.of(TextureDecoder.file(texture));
    }
}