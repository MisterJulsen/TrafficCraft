package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

public interface ITextureSpec {

    Set<TextureRef<?>> dependencies();
    NativeImage compile(Map<TextureRef<?>, TextureAsset<?>> assets) throws IOException;

    default Optional<ResourceLocation> vanillaFile(Map<TextureRef<?>, TextureAsset<?>> assets) throws IOException {
        return Optional.empty();
    }

    default ITextureSpec then(UnaryOperator<ITextureSpec> op) {
        return op.apply(this);
    }
}
