package de.mrjulsen.trafficcraft.registry.builtin;

import de.mrjulsen.mcdragonlib.block.DLSyncedBlockEntity;
import de.mrjulsen.mcdragonlib.util.Cache;
import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.block.data.attachments.IAttachableBlockEntity;
import de.mrjulsen.trafficcraft.block.data.attachments.IPostAttachment;
import de.mrjulsen.trafficcraft.util.NonnullSupplier;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public final class PostAttachmentRegistry {
    private PostAttachmentRegistry() {}


    @FunctionalInterface
    public interface PostAttachmentFactory<T extends IPostAttachment<?>> {
        <B extends BlockEntity & IAttachableBlockEntity> T create(Properties context);
    }


    private static final Map<ResourceLocation, PostAttachmentRegistryObject<? extends IPostAttachment<?>>> TYPES = new HashMap<>();
    private static final Cache<Map<Item, PostAttachmentRegistryObject<? extends IPostAttachment<?>>>> TYPES_BY_ITEM = new Cache<>(() -> {
        Map<Item, PostAttachmentRegistryObject<? extends IPostAttachment<?>>> map = new HashMap<>(TYPES.size());
        for (PostAttachmentRegistryObject<? extends IPostAttachment<?>> e : TYPES.values()) {
            map.put(e.item().get(), e);
        }
        return map;
    });

    public static <T extends IPostAttachment<?>> PostAttachmentRegistryObject<T> register(ResourceLocation id, NonnullSupplier<Item> item, PostAttachmentFactory<T> factory) {
        PostAttachmentRegistryObject<T> type = new PostAttachmentRegistryObject<>(id, item, factory);
        TYPES.put(id, type);
        return type;
    }

    public static <T extends IPostAttachment<T>> Optional<T> load(CompoundTag tag, Properties params) {
        return Optional.ofNullable(PostAttachmentRegistryObject.load(tag, params, PostAttachmentRegistry::get));
    }

    @SuppressWarnings("unchecked")
    private static <T extends IPostAttachment<?>> PostAttachmentRegistryObject<T> get(ResourceLocation id) {
        return (PostAttachmentRegistryObject<T>)TYPES.get(id);
    }

    public static Optional<PostAttachmentRegistryObject<?>> getForItem(Item item) {
        return Optional.ofNullable(TYPES_BY_ITEM.get().get(item));
    }





    public record PostAttachmentRegistryObject<T extends IPostAttachment<?>>(ResourceLocation id, NonnullSupplier<Item> item, PostAttachmentFactory<T> factory) {

        public static final String NBT_ID = "Id";

        public CompoundTag wrap(IPostAttachment<?> data) {
            CompoundTag tag = data.serializeNbt();
            tag.putString(NBT_ID, id.toString());
            return tag;
        }

        T unwrap(CompoundTag tag, Properties context) {
            T instance = create(context);
            instance.deserializeNbt(tag);
            return instance;
        }

        public static <T extends IPostAttachment<?>> T load(CompoundTag tag, Properties context, Function<ResourceLocation, PostAttachmentRegistryObject<T>> registryGetter) {
            ResourceLocation typeId = DLUtils.resourceLocation(tag.getString(NBT_ID));
            PostAttachmentRegistryObject<T> type = registryGetter.apply(typeId);
            if (type == null) {
                TrafficCraft.LOGGER.warn("Unable to load post attachment. An attachment type with id '{}' does not exist.", typeId);
                return null;
            }
            return type.unwrap(tag, context);
        }

        T create(Properties context) {
            return factory.create(context);
        }
    }



    public static class Properties {
        private final IAttachableBlockEntity blockEntity;
        private final Direction direction;

        private SoundType sound;

        public <B extends DLSyncedBlockEntity & IAttachableBlockEntity> Properties(B blockEntity, Direction direction) {
            this.blockEntity = blockEntity;
            this.direction = direction;
        }

        @SuppressWarnings("unchecked")
        public <B extends DLSyncedBlockEntity & IAttachableBlockEntity> B getBlockEntity() {
            return (B)blockEntity;
        }

        public Direction getDirection() {
            return direction;
        }

        public SoundType getSoundType() {
            return sound;
        }


        public Properties soundType(SoundType sound) {
            this.sound = sound;
            return this;
        }
    }

}
