package de.mrjulsen.trafficcraft.data.texture;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

public sealed interface TextureId {

    String NBT_BUILT_IN = "BuiltIn";
    String NBT_CUSTOM = "Custom";

    record BuiltIn(ResourceLocation location) implements TextureId {}

    record Custom(UUID uuid) implements TextureId {}

    default CompoundTag toNbt() {
        CompoundTag tag = new CompoundTag();
        if (this instanceof BuiltIn builtIn) {
            tag.putString(NBT_BUILT_IN, builtIn.location().toString());
        } else if (this instanceof Custom custom) {
            tag.putUUID(NBT_CUSTOM, custom.uuid());
        }
        return tag;
    }

    static Optional<TextureId> fromNbt(CompoundTag tag) {
        if (tag.hasUUID(NBT_CUSTOM)) {
            return Optional.of(new Custom(tag.getUUID(NBT_CUSTOM)));
        }
        if (tag.contains(NBT_BUILT_IN)) {
            return Optional.ofNullable(ResourceLocation.tryParse(tag.getString(NBT_BUILT_IN))).map(x -> new BuiltIn(x));
        }
        return Optional.empty();
    }
}
