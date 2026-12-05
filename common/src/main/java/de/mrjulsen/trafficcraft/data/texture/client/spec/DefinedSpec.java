package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.TextureDecoder;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public record DefinedSpec(TextureRef<?> ref) implements ITextureSpec {

    @Override
    public Set<TextureRef<?>> dependencies() {
        return Set.of(ref);
    }

    @Override
    public NativeImage compile(Map<TextureRef<?>, TextureAsset<?>> assets) throws IOException {
        return TextureDecoder.load(assets.get(ref));
    }

    @Override
    public Optional<ResourceLocation> vanillaFile(Map<TextureRef<?>, TextureAsset<?>> assets) throws IOException {
        TextureAsset<?> asset = assets.get(ref);
        if (asset.source() instanceof TextureAsset.Source.Resource resource && asset.type().getDecoder().isVanilla()) {
            return Optional.of(TextureDecoder.toTextureFilePath(resource.location()));
        }
        return Optional.empty();
    }
}