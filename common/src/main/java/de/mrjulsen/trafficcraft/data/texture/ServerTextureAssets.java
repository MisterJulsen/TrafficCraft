/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.data.texture;

import dev.architectury.event.events.common.LifecycleEvent;
import net.minecraft.Util;
import net.minecraft.core.RegistryAccess;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** The texture assets of the running server. Custom assets are read from the world folder. */
public final class ServerTextureAssets extends TextureAssets {

    public static final ServerTextureAssets INSTANCE = new ServerTextureAssets();

    private volatile MinecraftServer server;

    private ServerTextureAssets() {}

    public static void init() {
        LifecycleEvent.SERVER_BEFORE_START.register(server -> INSTANCE.server = server);
        LifecycleEvent.SERVER_STOPPED.register(server -> {
            INSTANCE.clear();
            INSTANCE.server = null;
        });
    }

    @Override
    protected <M> CompletableFuture<Optional<TextureAsset<M>>> loadCustom(TextureType<M> type, TextureId.Custom id) {
        MinecraftServer server = requireServer();
        return CompletableFuture.supplyAsync(() -> CustomTextures.load(server, type, id).map(CustomTextures.Stored::asset), Util.ioPool());
    }

    @Override
    @Nullable
    protected RegistryAccess registryAccess() {
        MinecraftServer server = this.server;
        return server == null ? null : server.registryAccess();
    }

    @Override
    protected Executor executor() {
        return requireServer();
    }

    @Override
    protected boolean isOwnerThread() {
        MinecraftServer server = this.server;
        return server != null && server.isSameThread();
    }

    private MinecraftServer requireServer() {
        MinecraftServer server = this.server;
        if (server == null) {
            throw new IllegalStateException("No server is running.");
        }
        return server;
    }
}
