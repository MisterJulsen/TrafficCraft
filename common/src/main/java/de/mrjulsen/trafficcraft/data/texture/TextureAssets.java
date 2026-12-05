/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.data.texture;

import de.mrjulsen.trafficcraft.TrafficCraft;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

public abstract class TextureAssets {

    private static TextureAssets client;

    private final Map<TextureRef<?>, Entry<?>> entries = new HashMap<>();

    public static TextureAssets of(Level level) {
        if (!level.isClientSide()) {
            return ServerTextureAssets.INSTANCE;
        }
        if (client == null) {
            throw new IllegalStateException("The client texture assets have not been initialized.");
        }
        return client;
    }

    protected static void setClient(TextureAssets assets) {
        client = assets;
    }

    public <M> Handle<M> acquire(TextureRef<M> ref, Consumer<Handle<M>> onLoaded) {
        requireOwnerThread();
        @SuppressWarnings("unchecked")
        Entry<M> entry = (Entry<M>) entries.get(ref);
        boolean created = entry == null;
        if (created) {
            entry = new Entry<>(ref);
            entries.put(ref, entry);
        }

        Handle<M> handle = new Handle<>(entry, onLoaded);
        entry.handles.add(handle);
        if (created) {
            entry.load();
        } else if (entry.loaded) {
            onLoaded.accept(handle);
        }
        return handle;
    }

    public <M> Handle<M> acquire(TextureRef<M> ref) {
        return acquire(ref, handle -> {});
    }

    public <M> CompletableFuture<Optional<TextureAsset<M>>> request(TextureRef<M> ref) {
        CompletableFuture<Optional<TextureAsset<M>>> result = new CompletableFuture<>();
        acquire(ref, handle -> {
            result.complete(handle.asset());
            handle.close();
        });
        return result;
    }

    public void clear() {
        requireOwnerThread();
        List<Entry<?>> all = List.copyOf(entries.values());
        entries.clear();
        all.forEach(Entry::invalidate);
    }

    public int size() {
        return entries.size();
    }

    protected abstract <M> CompletableFuture<Optional<TextureAsset<M>>> loadCustom(TextureType<M> type, TextureId.Custom id);
    @Nullable protected abstract RegistryAccess registryAccess();
    protected abstract Executor executor();
    protected abstract boolean isOwnerThread();

    private void requireOwnerThread() {
        if (!isOwnerThread()) {
            throw new IllegalStateException("Texture assets can only be accessed from the " + (this == client ? "render" : "server") + " thread.");
        }
    }

    private <M> CompletableFuture<Optional<TextureAsset<M>>> loadAsset(TextureRef<M> ref) {
        if (ref.id() instanceof TextureId.BuiltIn builtIn) {
            RegistryAccess access = registryAccess();
            return CompletableFuture.completedFuture(access == null ? Optional.empty() : ref.type().registry(access).flatMap(registry -> registry.getOptional(builtIn.location())));
        }
        return loadCustom(ref.type(), (TextureId.Custom) ref.id());
    }


    private final class Entry<M> {

        private final TextureRef<M> ref;
        private final Set<Handle<M>> handles = new HashSet<>();
        private volatile TextureAsset<M> asset;
        private volatile boolean loaded;

        private Entry(TextureRef<M> ref) {
            this.ref = ref;
        }

        private TextureAssets owner() {
            return TextureAssets.this;
        }

        private void load() {
            CompletableFuture<Optional<TextureAsset<M>>> future;
            try {
                future = loadAsset(ref);
            } catch (Exception e) {
                future = CompletableFuture.failedFuture(e);
            }

            if (future.isDone()) {
                finish(future);
            } else {
                CompletableFuture<Optional<TextureAsset<M>>> pending = future;
                pending.whenComplete((result, error) -> executor().execute(() -> finish(pending)));
            }
        }

        private void finish(CompletableFuture<Optional<TextureAsset<M>>> future) {
            if (entries.get(ref) != this) {
                return;
            }
            try {
                asset = future.join().orElse(null);
                if (asset == null) {
                    TrafficCraft.LOGGER.warn("Texture asset not found: {}", ref);
                }
            } catch (Exception e) {
                TrafficCraft.LOGGER.error("Failed to load texture asset: {}", ref, e);
            }
            loaded = true;
            List.copyOf(handles).forEach(handle -> {
                if (!handle.closed) handle.onLoaded.accept(handle);
            });
        }

        private void release(Handle<M> handle) {
            if (handles.remove(handle) && handles.isEmpty()) {
                entries.remove(ref, this);
            }
        }

        private void invalidate() {
            asset = null;
            handles.forEach(handle -> handle.closed = true);
            handles.clear();
        }
    }

    public static final class Handle<M> implements AutoCloseable {

        private final TextureAssets.Entry<M> entry;
        private final Consumer<Handle<M>> onLoaded;
        private volatile boolean closed;

        private Handle(TextureAssets.Entry<M> entry, Consumer<Handle<M>> onLoaded) {
            this.entry = entry;
            this.onLoaded = onLoaded;
        }

        public TextureRef<M> ref() {
            return entry.ref;
        }

        public boolean isLoaded() {
            return !closed && entry.loaded;
        }

        public Optional<TextureAsset<M>> asset() {
            return closed ? Optional.empty() : Optional.ofNullable(entry.asset);
        }

        public Optional<M> meta() {
            return asset().map(TextureAsset::meta);
        }

        public boolean isClosed() {
            return closed;
        }

        @Override
        public void close() {
            if (closed) {
                return;
            }
            closed = true;
            TextureAssets owner = entry.owner();
            if (owner.isOwnerThread()) {
                entry.release(this);
            } else {
                owner.executor().execute(() -> entry.release(this));
            }
        }
    }
}
