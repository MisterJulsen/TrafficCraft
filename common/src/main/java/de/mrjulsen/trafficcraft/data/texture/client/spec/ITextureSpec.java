package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;
import de.mrjulsen.trafficcraft.data.texture.TextureId;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface ITextureSpec {

    Set<TextureId> dependencies();
    NativeImage compile(Map<TextureId, TextureDefinition<?>> definitions) throws IOException;

    default Optional<ResourceLocation> vanillaFile(Map<TextureId, TextureDefinition<?>> definitions) throws IOException {
        return Optional.empty();
    }
}
