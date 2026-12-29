package de.mrjulsen.trafficcraft.data.texture;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.mrjulsen.trafficcraft.TrafficCraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.nio.ByteBuffer;
import java.util.Optional;


public record TextureAsset<M>(TextureType<M> type, M meta, Source source, Optional<Component> packName) {

    public static final String PACK_FIELD = "pack";

    public CompoundTag toNbt() {
        Tag tag = type.getCodec().encodeStart(NbtOps.INSTANCE, this).getOrThrow(false, e -> TrafficCraft.LOGGER.error("Failed to encode texture asset: {}", e));
        return (CompoundTag) tag;
    }

    public static <M> Optional<TextureAsset<M>> fromNbt(TextureType<M> type, CompoundTag tag) {
        return type.getCodec().parse(NbtOps.INSTANCE, tag).resultOrPartial(e -> TrafficCraft.LOGGER.error("Failed to decode texture asset: {}", e));
    }

    static <M> Codec<TextureAsset<M>> codec(TextureType<M> type, MapCodec<M> metaCodec) {
        return RecordCodecBuilder.create(instance -> instance.group(
                metaCodec.forGetter(TextureAsset::meta),
                Source.CODEC.forGetter(TextureAsset::source),
                ExtraCodecs.COMPONENT.optionalFieldOf(PACK_FIELD).forGetter(TextureAsset::packName)
        ).apply(instance, (meta, source, pack) -> new TextureAsset<>(type, meta, source, pack)));
    }




    
    public sealed interface Source {

        MapCodec<Source> CODEC = Codec.mapEither(ResourceLocation.CODEC.fieldOf("asset_id"), Embedded.CODEC.fieldOf("texture_data")).xmap(
                either -> either.map(Resource::new, embedded -> embedded),
                source -> source instanceof Resource resource ? Either.left(resource.location()) : Either.right((Embedded) source)
        );

        record Resource(ResourceLocation location) implements Source {}

        record Embedded(byte[] bytes, int width, int height) implements Source {

            static final Codec<Embedded> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    Codec.BYTE_BUFFER.xmap(Embedded::toArray, ByteBuffer::wrap).fieldOf("bytes").forGetter(Embedded::bytes),
                    Codec.INT.fieldOf("width").forGetter(Embedded::width),
                    Codec.INT.fieldOf("height").forGetter(Embedded::height)
            ).apply(instance, Embedded::new));

            private static byte[] toArray(ByteBuffer buffer) {
                byte[] bytes = new byte[buffer.remaining()];
                buffer.duplicate().get(bytes);
                return bytes;
            }
        }
    }
}
