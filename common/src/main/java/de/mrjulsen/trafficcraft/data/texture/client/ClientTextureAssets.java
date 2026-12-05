/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.data.texture.client;

import de.mrjulsen.trafficcraft.data.texture.*;
import dev.architectury.event.events.client.ClientPlayerEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** The texture assets of the client. Custom assets are requested from the server. */
public final class ClientTextureAssets extends TextureAssets {
    private ClientTextureAssets() {}

    public static final ClientTextureAssets INSTANCE = new ClientTextureAssets();


    public static void init() {
        setClient(INSTANCE);
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> Minecraft.getInstance().execute(INSTANCE::clear));
    }

    @Override
    protected <M> CompletableFuture<Optional<TextureAsset<M>>> loadCustom(TextureType<M> type, TextureId.Custom id) {
        return TextureNetwork.load(type, id);
    }

    @Override
    @Nullable
    protected RegistryAccess registryAccess() {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        return connection == null ? null : connection.registryAccess();
    }

    @Override
    protected Executor executor() {
        return Minecraft.getInstance();
    }

    @Override
    protected boolean isOwnerThread() {
        return Minecraft.getInstance().isSameThread();
    }
}
