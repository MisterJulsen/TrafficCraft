package de.mrjulsen.trafficcraft.data.texture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.TextureDecoder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class TextureType<M> {

    private static final Map<ResourceLocation, TextureType<?>> registry = new ConcurrentHashMap<>();

    public static <M> TextureType<M> register(ResourceLocation id, MapCodec<M> metaCodec, TextureDecoder decoder) {
        if (registry.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate texture type: " + id);
        }
        TextureType<M> type = new TextureType<>(id, metaCodec, decoder);
        registry.put(id, type);
        return type;
    }

    public static Optional<TextureType<?>> getById(ResourceLocation id) {
        return Optional.ofNullable(registry.get(id));
    }

    public static Map<ResourceLocation, TextureType<?>> getAll() {
        return Collections.unmodifiableMap(registry);
    }





    private final ResourceLocation id;
    private final Codec<TextureDefinition<M>> codec;
    private final ResourceKey<Registry<TextureDefinition<M>>> registryKey;
    private final TextureDecoder decoder;

    private TextureType(ResourceLocation id, MapCodec<M> metaCodec, TextureDecoder decoder) {
        this.id = id;
        this.decoder = decoder;
        this.codec = TextureDefinition.codec(this, metaCodec);
        this.registryKey = ResourceKey.createRegistryKey(id);
    }

    public ResourceLocation getId() {
        return id;
    }

    public Codec<TextureDefinition<M>> getCodec() {
        return codec;
    }

    public TextureDecoder getDecoder() {
        return decoder;
    }

    public ResourceKey<Registry<TextureDefinition<M>>> getRegistryKey() {
        return registryKey;
    }

    public Registry<TextureDefinition<?>> getRegistry(RegistryAccess access) {
        return access.registryOrThrow(registryKey);
    }


    public Registry<TextureDefinition<M>> getRegistry2(RegistryAccess access) {
        return access.registryOrThrow(registryKey);
    }
}
