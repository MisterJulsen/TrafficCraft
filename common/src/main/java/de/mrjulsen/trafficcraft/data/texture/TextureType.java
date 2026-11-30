package de.mrjulsen.trafficcraft.data.texture;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TextureType<M> {

    private static final Map<ResourceLocation, TextureType<?>> REGISTRY = new ConcurrentHashMap<>();

    public static final Codec<TextureType<?>> CODEC = ResourceLocation.CODEC.comapFlatMap(TextureType::getById, TextureType::getId);

    public static <M> TextureType<M> register(ResourceLocation id, MapCodec<M> metaCodec, ResourceLocation defaultDecoder) {
        if (REGISTRY.containsKey(id)) {
            throw new IllegalArgumentException("Duplicate texture type: " + id);
        }
        TextureType<M> type = new TextureType<>(id, metaCodec, defaultDecoder);
        REGISTRY.put(id, type);
        return type;
    }

    private static DataResult<TextureType<?>> getById(ResourceLocation id) {
        TextureType<?> type = REGISTRY.get(id);
        return type == null ? DataResult.error(() -> "Unknown texture type: " + id) : DataResult.success(type);
    }





    private final ResourceLocation id;
    private final Codec<TextureDefinition<M>> codec;

    private TextureType(ResourceLocation id, MapCodec<M> metaCodec, ResourceLocation defaultDecoder) {
        this.id = id;
        this.codec = TextureDefinition.codec(this, metaCodec, defaultDecoder);
    }

    public ResourceLocation getId() {
        return id;
    }

    public Codec<TextureDefinition<M>> getCodec() {
        return codec;
    }
}
