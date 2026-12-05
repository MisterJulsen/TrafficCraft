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

    public record Stored<M>(TextureAsset<M> asset, UUID owner, long createdAt) {}

    private CustomTextures() {}

    public static TextureId.Custom save(MinecraftServer server, TextureAsset<?> asset, UUID owner) throws IOException {
        if (!(asset.source() instanceof TextureAsset.Source.Embedded image)
                || image.bytes().length == 0 || image.bytes().length > MAX_BYTES
                || image.width() < 1 || image.width() > MAX_SIZE
                || image.height() < 1 || image.height() > MAX_SIZE) {
            throw new IllegalArgumentException("Custom textures must contain an image of valid size.");
        }

        CompoundTag content = asset.toNbt();
        TextureId.Custom id = new TextureId.Custom(UUID.nameUUIDFromBytes(content.toString().getBytes(StandardCharsets.UTF_8)));
        Path path = resolve(server, asset.type(), id);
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

    public static <M> Optional<Stored<M>> load(MinecraftServer server, TextureType<M> type, TextureId.Custom id) {
        Path path = resolve(server, type, id);
        if (!Files.exists(path)) {
            return Optional.empty();
        }

        try {
            CompoundTag tag = NbtIo.readCompressed(path.toFile());
            return TextureAsset.fromNbt(type, tag.getCompound(NBT_DEFINITION)).map(asset -> new Stored<>(asset, tag.getUUID(NBT_OWNER), tag.getLong(NBT_CREATED)));
        } catch (Exception e) {
            TrafficCraft.LOGGER.error("Failed to load custom texture {} of type {}.", id.uuid(), type.getId(), e);
            return Optional.empty();
        }
    }

    private static Path resolve(MinecraftServer server, TextureType<?> type, TextureId.Custom id) {
        return server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(type.getId().getNamespace()).resolve(type.getId().getPath()).resolve(id.uuid() + ".nbt");
    }
}
