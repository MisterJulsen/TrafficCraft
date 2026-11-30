package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;
import de.mrjulsen.trafficcraft.data.texture.TextureId;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.TextureDecoder;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record DefinedSpec(TextureId id) implements ITextureSpec {

    @Override
    public Set<TextureId> dependencies() {
        return Set.of(id);
    }

    @Override
    public NativeImage compile(Map<TextureId, TextureDefinition<?>> definitions) throws IOException {
        return TextureDecoder.load(definitions.get(id));
    }

    @Override
    public Optional<ResourceLocation> vanillaFile(Map<TextureId, TextureDefinition<?>> definitions) throws IOException {
        TextureDefinition<?> definition = definitions.get(id);
        if (definition.source() instanceof TextureDefinition.Source.Resource resource && TextureDecoder.of(definition).isVanilla()) {
            return Optional.of(TextureDecoder.file(resource.location()));
        }
        return Optional.empty();
    }
}