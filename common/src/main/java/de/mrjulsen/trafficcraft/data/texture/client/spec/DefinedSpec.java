package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.ResourceKey;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.TextureDecoder;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record DefinedSpec(ResourceKey<?> key) implements ITextureSpec {

    @Override
    public Set<ResourceKey<?>> dependencies() {
        return Set.of(key);
    }

    @Override
    public NativeImage compile(Map<ResourceKey<?>, TextureDefinition<?>> definitions) throws IOException {
        return TextureDecoder.load(definitions.get(key));
    }

    @Override
    public Optional<ResourceLocation> vanillaFile(Map<ResourceKey<?>, TextureDefinition<?>> definitions) throws IOException {
        TextureDefinition<?> definition = definitions.get(key);
        if (definition.source() instanceof TextureDefinition.Source.Resource resource && definition.type().getDecoder().isVanilla()) {
            return Optional.of(TextureDecoder.toTextureFilePath(resource.location()));
        }
        return Optional.empty();
    }
}