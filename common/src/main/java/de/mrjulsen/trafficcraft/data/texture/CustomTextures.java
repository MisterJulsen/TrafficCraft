package de.mrjulsen.trafficcraft.data.texture;

import de.mrjulsen.trafficcraft.TrafficCraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

public final class CustomTextures {

    public static final int MAX_BYTES = 1 << 16;
    public static final int MAX_SIZE = 256;

    private static final String NBT_DEFINITION = "Definition";
    private static final String NBT_OWNER = "Owner";
    private static final String NBT_CREATED = "Created";

    public record Stored<M>(TextureDefinition<M> definition, UUID owner, long createdAt) {}

    private CustomTextures() {}

    public static ResourceId.Custom save(MinecraftServer server, TextureDefinition<?> definition, UUID owner) throws IOException {
        if (!(definition.source() instanceof TextureDefinition.Source.Embedded image)
                || image.bytes().length == 0 || image.bytes().length > MAX_BYTES
                || image.width() < 1 || image.width() > MAX_SIZE
                || image.height() < 1 || image.height() > MAX_SIZE) {
            throw new IllegalArgumentException("Custom textures must contain an image of valid size.");
        }

        CompoundTag content = definition.toNbt();
        ResourceId.Custom id = new ResourceId.Custom(UUID.nameUUIDFromBytes(content.toString().getBytes(StandardCharsets.UTF_8)));
        Path path = resolve(server, definition.type(), id);
        if (!Files.exists(path)) {
            CompoundTag tag = new CompoundTag();
            tag.put(NBT_DEFINITION, content);
            tag.putUUID(NBT_OWNER, owner);
            tag.putLong(NBT_CREATED, System.currentTimeMillis());
            Files.createDirectories(path.getParent());
            NbtIo.writeCompressed(tag, path.toFile());
        }
        return id;
    }

    public static <M> Optional<Stored<M>> load(MinecraftServer server, TextureType<M> type, ResourceId.Custom id) {
        Path path = resolve(server, type, id);
        if (!Files.exists(path)) {
            return Optional.empty();
        }

        try {
            CompoundTag tag = NbtIo.readCompressed(path.toFile());
            return TextureDefinition.fromNbt(type, tag.getCompound(NBT_DEFINITION)).map(definition -> new Stored<>(definition, tag.getUUID(NBT_OWNER), tag.getLong(NBT_CREATED)));
        } catch (Exception e) {
            TrafficCraft.LOGGER.error("Failed to load custom texture {} of type {}.", id.uuid(), type.getId(), e);
            return Optional.empty();
        }
    }

    private static Path resolve(MinecraftServer server, TextureType<?> type, ResourceId.Custom id) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(type.getId().getNamespace()).resolve(type.getId().getPath()).resolve(id.uuid() + ".nbt");
    }
}
