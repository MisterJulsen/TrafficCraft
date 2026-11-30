package de.mrjulsen.trafficcraft.data.texture;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.mrjulsen.trafficcraft.TrafficCraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.nio.ByteBuffer;
import java.util.Optional;

public record TextureDefinition<M>(TextureType<M> type, M meta, Source source, ResourceLocation decoder) {

    public static final Codec<TextureDefinition<?>> CODEC = TextureType.CODEC.dispatch(TextureDefinition::type, TextureType::getCodec);

    @SuppressWarnings("unchecked")
    public <T> Optional<T> meta(TextureType<T> type) {
        return this.type == type ? Optional.of((T) meta) : Optional.empty();
    }

    public CompoundTag toNbt() {
        Tag tag = CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow(false, e -> TrafficCraft.LOGGER.error("Failed to encode texture definition: {}", e));
        return (CompoundTag) tag;
    }

    public static Optional<TextureDefinition<?>> fromNbt(CompoundTag tag) {
        return CODEC.parse(NbtOps.INSTANCE, tag).resultOrPartial(e -> TrafficCraft.LOGGER.error("Failed to decode texture definition: {}", e));
    }

    static <M> Codec<TextureDefinition<M>> codec(TextureType<M> type, MapCodec<M> metaCodec, ResourceLocation defaultDecoder) {
        return RecordCodecBuilder.create(instance -> instance.group(
                metaCodec.forGetter(TextureDefinition::meta),
                Source.CODEC.forGetter(TextureDefinition::source),
                ResourceLocation.CODEC.optionalFieldOf("decoder", defaultDecoder).forGetter(TextureDefinition::decoder)
        ).apply(instance, (meta, source, decoder) -> new TextureDefinition<>(type, meta, source, decoder)));
    }









    public sealed interface Source {

        MapCodec<Source> CODEC = Codec.mapEither(ResourceLocation.CODEC.fieldOf("texture"), Embedded.CODEC.fieldOf("embedded")).xmap(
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
