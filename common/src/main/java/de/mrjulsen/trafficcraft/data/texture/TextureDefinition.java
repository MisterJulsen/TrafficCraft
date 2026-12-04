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
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

import java.nio.ByteBuffer;
import java.util.Optional;

public record TextureDefinition<M>(TextureType<M> type, M meta, Source source) {

    @SuppressWarnings("unchecked")
    public <T> Optional<T> meta(TextureType<T> type) {
        return this.type == type ? Optional.of((T) meta) : Optional.empty();
    }

    public CompoundTag toNbt() {
        Tag tag = type.getCodec().encodeStart(NbtOps.INSTANCE, this).getOrThrow(false, e -> TrafficCraft.LOGGER.error("Failed to encode texture definition: {}", e));
        return (CompoundTag) tag;
    }

    public static <M> Optional<TextureDefinition<M>> fromNbt(TextureType<M> type, CompoundTag tag) {
        return type.getCodec().parse(NbtOps.INSTANCE, tag).resultOrPartial(e -> TrafficCraft.LOGGER.error("Failed to decode texture definition: {}", e));
    }

    public static <M> Optional<M> meta(LevelAccessor level, ResourceKey<M> key) {
        if (key.id() instanceof ResourceId.BuiltIn b) {
            return level.registryAccess()
                    .registry(key.type().getRegistryKey())
                    .map(r -> r.get(b.location()))
                    .map(TextureDefinition::meta);
        } else if (key.id() instanceof ResourceId.Custom c && level instanceof ServerLevel sl) {
            return serverCustom(sl.getServer(), key.type(), c);
        }
        return Optional.empty();
    }

    @SuppressWarnings("unchecked")
    private static <M> Optional<M> serverCustom(MinecraftServer server, TextureType<M> type, ResourceId.Custom id) {
        return CustomTextures.load(server, type, id).map(s -> s.definition().meta());
    }

    static <M> Codec<TextureDefinition<M>> codec(TextureType<M> type, MapCodec<M> metaCodec) {
        return RecordCodecBuilder.create(instance -> instance.group(
                metaCodec.forGetter(TextureDefinition::meta),
                Source.CODEC.forGetter(TextureDefinition::source)
        ).apply(instance, (meta, source) -> new TextureDefinition<>(type, meta, source)));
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
