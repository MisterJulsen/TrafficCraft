package de.mrjulsen.trafficcraft.data.texture;

import de.mrjulsen.mcdragonlib.data.DLStatus;
import de.mrjulsen.mcdragonlib.network.NetworkDirection;
import de.mrjulsen.mcdragonlib.network.NetworkPacketContext;
import de.mrjulsen.mcdragonlib.network.NetworkPacketData;
import de.mrjulsen.mcdragonlib.network.NetworkPacketType;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.block.data.TrafficSignShape;
import de.mrjulsen.trafficcraft.client.screen.menu.TrafficSignWorkbenchMenu;
import de.mrjulsen.trafficcraft.item.PatternCatalogueItem;
import de.mrjulsen.trafficcraft.registry.ModNetworkManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;

public final class TextureNetwork {

    private static final NetworkPacketType.SendAndReceive<NetworkDirection.C2S, Packet, Packet> LOAD = ModNetworkManager.NETWORK.registerSendAndReceivePacket("load_custom_texture", NetworkDirection.C2S, TextureNetwork::handleLoad, Packet::new, Packet::new);
    private static final NetworkPacketType.SendAndReceive<NetworkDirection.C2S, Packet, Packet> SAVE = ModNetworkManager.NETWORK.registerSendAndReceivePacket("save_custom_texture", NetworkDirection.C2S, TextureNetwork::handleSave, Packet::new, Packet::new);

    private static final int MAX_NAME_LENGTH = 20;

    private static BiPredicate<ServerPlayer, TextureDefinition<?>> savePermission = (player, definition) -> false;

    private TextureNetwork() {}

    public static void init(BiPredicate<ServerPlayer, TextureDefinition<?>> savePermission) {
        TextureNetwork.savePermission = Objects.requireNonNull(savePermission);
    }

    public static boolean canSave(ServerPlayer player, TextureDefinition<?> definition) {
        return player.containerMenu instanceof TrafficSignWorkbenchMenu menu
                && menu.patternSlot.getItem().getItem() instanceof PatternCatalogueItem
                && definition.decoder().equals(new ResourceLocation(TrafficCraft.MOD_ID, "argb"))
                && definition.meta(Registries.TRAFFIC_SIGN).filter(TextureNetwork::isValidSign).isPresent();
    }

    private static boolean isValidSign(Registries.TrafficSign sign) {
        return sign.name().length() <= MAX_NAME_LENGTH
                && sign.description().isEmpty()
                && sign.category().isEmpty()
                && sign.background().isEmpty()
                && sign.model().flatMap(TrafficSignShape::getShapeByModel).isPresent();
    }

    public static CompletableFuture<Optional<TextureDefinition<?>>> load(TextureId.Custom id) {
        return send(LOAD, id.toNbt()).thenApply(response -> response.isEmpty() ? Optional.empty() : TextureDefinition.fromNbt(response));
    }

    public static CompletableFuture<Optional<TextureId.Custom>> save(TextureDefinition<?> definition) {
        return send(SAVE, definition.toNbt()).thenApply(TextureNetwork::customId);
    }

    private static CompletableFuture<CompoundTag> send(NetworkPacketType.SendAndReceive<NetworkDirection.C2S, Packet, Packet> type, CompoundTag content) {
        CompletableFuture<CompoundTag> future = new CompletableFuture<>();
        type.send(NetworkDirection.toServer(), new Packet(content), response -> future.complete(response.content), () -> {
            TrafficCraft.LOGGER.warn("Custom texture request timed out.");
            future.complete(new CompoundTag());
        });
        return future;
    }

    private static Packet handleLoad(Packet packet, NetworkPacketContext context) {
        return new Packet(customId(packet.content)
                .flatMap(id -> CustomTextures.load(Objects.requireNonNull(context.getPlayer().getServer()), id))
                .map(stored -> stored.definition().toNbt())
                .orElseGet(CompoundTag::new));
    }

    private static Packet handleSave(Packet packet, NetworkPacketContext context) {
        ServerPlayer player = (ServerPlayer) context.getPlayer();
        Optional<TextureDefinition<?>> definition = TextureDefinition.fromNbt(packet.content);
        if (definition.isEmpty()) {
            return new Packet(new CompoundTag());
        }
        // Packet handlers do not run on the server thread.
        return context.queueResult(() -> {
            if (savePermission.test(player, definition.get())) {
                try {
                    return new Packet(CustomTextures.save(player.server, definition.get(), player.getUUID()).toNbt());
                } catch (Exception e) {
                    TrafficCraft.LOGGER.error("Failed to save custom texture of player {}.", player.getUUID(), e);
                }
            }
            return new Packet(new CompoundTag());
        });
    }

    private static Optional<TextureId.Custom> customId(CompoundTag tag) {
        return TextureId.fromNbt(tag).flatMap(id -> id instanceof TextureId.Custom custom ? Optional.of(custom) : Optional.empty());
    }

    public static final class Packet extends NetworkPacketData {

        private CompoundTag content = new CompoundTag();

        public Packet(DLStatus status) {
            super(status);
        }

        private Packet(CompoundTag content) {
            super(DLStatus.OK);
            this.content = content;
        }

        @Override
        protected void write(CompoundTag nbt) {
            nbt.put("Content", content);
        }

        @Override
        protected void read(CompoundTag nbt) {
            content = nbt.getCompound("Content");
        }
    }
}
