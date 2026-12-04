package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.ResourceKey;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface ITextureSpec {

    Set<ResourceKey<?>> dependencies();
    NativeImage compile(Map<ResourceKey<?>, TextureDefinition<?>> definitions) throws IOException;

    default Optional<ResourceLocation> vanillaFile(Map<ResourceKey<?>, TextureDefinition<?>> definitions) throws IOException {
        return Optional.empty();
    }
}
