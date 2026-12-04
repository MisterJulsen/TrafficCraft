package de.mrjulsen.trafficcraft.data.texture.client.decoder;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public abstract class TextureDecoder {

    private static final Map<ResourceLocation, TextureDecoder> DECODERS = new ConcurrentHashMap<>();

    public static <T extends TextureDecoder> T register(ResourceLocation id, T decoder) {
        if (DECODERS.putIfAbsent(id, decoder) != null) {
            throw new IllegalArgumentException("A texture decoder with this ID already exists: " + id);
        }
        return decoder;
    }

    public static TextureDecoder getById(ResourceLocation id) {
        TextureDecoder decoder = DECODERS.get(id);
        if (decoder == null) {
            throw new IllegalStateException("Unknown texture decoder: " + id);
        }
        return decoder;
    }

    public static NativeImage load(TextureDefinition<?> definition) throws IOException {
        TextureDecoder decoder = definition.type().getDecoder();
        if (definition.source() instanceof TextureDefinition.Source.Embedded embedded) {
            return decoder.decodeEmbedded(embedded.bytes(), embedded.width(), embedded.height());
        }

        ResourceLocation location = ((TextureDefinition.Source.Resource) definition.source()).location();
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(toTextureFilePath(location))) {
            return decoder.decodeFile(stream.readAllBytes());
        }
    }

    public static ResourceLocation toTextureFilePath(ResourceLocation texture) {
        return texture.withPath(path -> "textures/" + path + ".png");
    }





    public abstract NativeImage decodeFile(byte[] bytes) throws IOException;
    public abstract NativeImage decodeEmbedded(byte[] bytes, int width, int height) throws IOException;

    public boolean isVanilla() {
        return false;
    }
}
