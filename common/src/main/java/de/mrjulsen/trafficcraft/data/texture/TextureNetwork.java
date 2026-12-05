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
import de.mrjulsen.trafficcraft.z.TrafficSignMeta;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.LiteralContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiPredicate;

public final class TextureNetwork {

    private static final NetworkPacketType.SendAndReceive<NetworkDirection.C2S, Request, Response> LOAD = ModNetworkManager.NETWORK.registerSendAndReceivePacket("load_texture", NetworkDirection.C2S, TextureNetwork::handleLoad, Request::new, Response::new);
    private static final NetworkPacketType.SendAndReceive<NetworkDirection.C2S, Request, Response> SAVE = ModNetworkManager.NETWORK.registerSendAndReceivePacket("save_texture", NetworkDirection.C2S, TextureNetwork::handleSave, Request::new, Response::new);

    private static final int MAX_NAME_LENGTH = 20;

    private static BiPredicate<ServerPlayer, TextureAsset<?>> savePermission = (player, asset) -> false;

    private TextureNetwork() {}

    public static void init(BiPredicate<ServerPlayer, TextureAsset<?>> savePermission) {
        TextureNetwork.savePermission = Objects.requireNonNull(savePermission);
    }

    public static boolean canSave(ServerPlayer player, TextureAsset<?> asset) {
        return true;
        /*
        return player.containerMenu instanceof TrafficSignWorkbenchMenu menu
                && menu.patternSlot.getItem().getItem() instanceof PatternCatalogueItem
                && asset.type() == Registries.TRAFFIC_SIGN && isValidSign((TrafficSignMeta) asset.meta());

         */
    }

    private static boolean isValidSign(TrafficSignMeta sign) {
        return isPlainText(sign.name(), MAX_NAME_LENGTH)
                && isPlainText(sign.description(), 0)
                && sign.category().isEmpty()
                && sign.shapeId().flatMap(TrafficSignShape::getShapeByModel).isPresent();
    }

    private static boolean isPlainText(Component text, int maxLength) {
        return (text.getContents() == ComponentContents.EMPTY || text.getContents() instanceof LiteralContents)
                && text.getSiblings().isEmpty()
                && text.getStyle().isEmpty()
                && text.getString().length() <= maxLength;
    }

    public static <M> CompletableFuture<Optional<TextureAsset<M>>> load(TextureType<M> type, TextureId.Custom id) {
        return send(LOAD, type, id.toNbt()).thenApply(response -> response.isEmpty() ? Optional.empty() : TextureAsset.fromNbt(type, response));
    }

    public static CompletableFuture<Optional<TextureId.Custom>> save(TextureAsset<?> asset) {
        return send(SAVE, asset.type(), asset.toNbt()).thenApply(TextureNetwork::customId);
    }

    private static CompletableFuture<CompoundTag> send(NetworkPacketType.SendAndReceive<NetworkDirection.C2S, Request, Response> packet, TextureType<?> type, CompoundTag content) {
        CompletableFuture<CompoundTag> future = new CompletableFuture<>();
        packet.send(NetworkDirection.toServer(), new Request(type, content), response -> future.complete(response.content), () -> {
            TrafficCraft.LOGGER.warn("Custom texture request timed out.");
            future.complete(new CompoundTag());
        });
        return future;
    }

    private static Response handleLoad(Request request, NetworkPacketContext context) {
        Optional<TextureType<?>> type = request.type();
        Optional<TextureId.Custom> id = customId(request.content);
        if (type.isEmpty() || id.isEmpty()) {
            return new Response(new CompoundTag());
        }
        return new Response(CustomTextures.load(Objects.requireNonNull(context.getPlayer().getServer()), type.get(), id.get())
                .map(stored -> stored.asset().toNbt())
                .orElseGet(CompoundTag::new));
    }

    private static Response handleSave(Request request, NetworkPacketContext context) {
        ServerPlayer player = (ServerPlayer) context.getPlayer();
        Optional<? extends TextureAsset<?>> asset = request.type().flatMap(type -> TextureAsset.fromNbt(type, request.content));
        if (asset.isEmpty()) {
            return new Response(new CompoundTag());
        }
        // Packet handlers do not run on the server thread.
        return context.queueResult(() -> {
            if (savePermission.test(player, asset.get())) {
                try {
                    return new Response(CustomTextures.save(player.server, asset.get(), player.getUUID()).toNbt());
                } catch (Exception e) {
                    TrafficCraft.LOGGER.error("Failed to save custom texture of player {}.", player.getUUID(), e);
                }
            }
            return new Response(new CompoundTag());
        });
    }

    private static Optional<TextureId.Custom> customId(CompoundTag tag) {
        return TextureId.fromNbt(tag).flatMap(id -> id instanceof TextureId.Custom custom ? Optional.of(custom) : Optional.empty());
    }

    public static final class Request extends NetworkPacketData {

        private static final String NBT_TYPE = "Type";
        private static final String NBT_CONTENT = "Content";

        private String typeId = "";
        private CompoundTag content = new CompoundTag();

        public Request(DLStatus status) {
            super(status);
        }

        private Request(TextureType<?> type, CompoundTag content) {
            super(DLStatus.OK);
            this.typeId = type.getId().toString();
            this.content = content;
        }

        private Optional<TextureType<?>> type() {
            return Optional.ofNullable(ResourceLocation.tryParse(typeId)).flatMap(TextureType::getById);
        }

        @Override
        protected void write(CompoundTag nbt) {
            nbt.putString(NBT_TYPE, typeId);
            nbt.put(NBT_CONTENT, content);
        }

        @Override
        protected void read(CompoundTag nbt) {
            typeId = nbt.getString(NBT_TYPE);
            content = nbt.getCompound(NBT_CONTENT);
        }
    }

    public static final class Response extends NetworkPacketData {

        private static final String NBT_CONTENT = "Content";

        private CompoundTag content = new CompoundTag();

        public Response(DLStatus status) {
            super(status);
        }

        private Response(CompoundTag content) {
            super(DLStatus.OK);
            this.content = content;
        }

        @Override
        protected void write(CompoundTag nbt) {
            nbt.put(NBT_CONTENT, content);
        }

        @Override
        protected void read(CompoundTag nbt) {
            content = nbt.getCompound(NBT_CONTENT);
        }
    }
}
