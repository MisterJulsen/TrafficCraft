package de.mrjulsen.trafficcraft.data;

import de.mrjulsen.trafficcraft.data.texture.ResourceId;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public record NamedTextureKey(ResourceId textureKey, String name) {

    private static final String NBT_NAME = "Name";
    private static final String NBT_ID = "TextureKey";

    public CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();
        nbt.put(NBT_ID, textureKey.toNbt());
        nbt.putString(NBT_NAME, name);
        return nbt;
    }

    /** @return the key, or {@code null} if the data contains no valid texture id. */
    @Nullable
    public static NamedTextureKey fromNbt(CompoundTag nbt) {
        return ResourceId.fromNbt(nbt.getCompound(NBT_ID))
                .map(id -> new NamedTextureKey(id, nbt.getString(NBT_NAME)))
                .orElse(null);
    }

    @Override
    public @NotNull String toString() {
        return name();
    }
}
