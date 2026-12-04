package de.mrjulsen.trafficcraft.data.texture.client;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.*;
import de.mrjulsen.trafficcraft.data.texture.client.spec.ITextureSpec;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

public final class TextureCache {

    public enum State { LOADING, READY, FAILED }

    public static final TextureCache INSTANCE = new TextureCache();

    private static final ResourceLocation EMPTY_LOCATION = new ResourceLocation(TrafficCraft.MOD_ID, "dynamic_texture/empty");

    private final Map<ITextureSpec, Entry> entries = new HashMap<>();
    private final Cache<ResourceId.Custom, CompletableFuture<Optional<TextureDefinition<?>>>> customDefinitions = CacheBuilder.newBuilder().weakValues().build();
    private long nextResourceId;
    private boolean emptyRegistered;

    private TextureCache() {}

    public static void init() {
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, TextureCacheReloadListener.INSTANCE);
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> Minecraft.getInstance().execute(INSTANCE::clear));
    }

    public TextureInstance acquire(ITextureSpec spec) {
        return acquire(spec, $ -> {});
    }

    public TextureInstance acquire(ITextureSpec spec, Consumer<TextureInstance> onUpdate) {
        requireRenderThread();
        if (!emptyRegistered) {
            Minecraft.getInstance().getTextureManager().register(EMPTY_LOCATION, new DynamicTexture(new NativeImage(1, 1, true)));
            emptyRegistered = true;
        }

        Entry entry = entries.computeIfAbsent(spec, Entry::new);
        TextureInstance textureInstance = new TextureInstance(entry, onUpdate);
        entry.textureInstances.add(textureInstance);
        if (entry.state == State.READY) {
            onUpdate.accept(textureInstance);
        } else if (!entry.loading) {
            entry.load();
        }
        return textureInstance;
    }

    public CompletableFuture<Optional<TextureDefinition<?>>> definition(ResourceKey<?> key) {
        requireRenderThread();
        if (key.id() instanceof ResourceId.BuiltIn builtIn) {
            Registry<TextureDefinition<?>> reg = key.type().getRegistry(Minecraft.getInstance().getConnection().registryAccess());
            return CompletableFuture.completedFuture(reg.getOptional(builtIn.location()));
        }


        ResourceId.Custom custom = (ResourceId.Custom)key.id();
        CompletableFuture<Optional<TextureDefinition<?>>> cached = customDefinitions.getIfPresent(custom);
        if (cached != null) return cached;

        CompletableFuture<Optional<TextureDefinition<?>>> future = TextureNetwork.load(key.type(), custom).exceptionally(e -> {
            TrafficCraft.LOGGER.error("Failed to request custom texture {}.", custom.uuid(), e);
            return Optional.empty();
        });
        customDefinitions.put(custom, future);
        future.thenAccept(result -> {
            if (result.isEmpty()) customDefinitions.asMap().remove(custom, future);
        });
        return future;
    }

    public void reload() {
        requireRenderThread();
        List.copyOf(entries.values()).forEach(Entry::load);
    }

    public void clear() {
        requireRenderThread();
        List<Entry> all = List.copyOf(entries.values());
        entries.clear();
        customDefinitions.invalidateAll();
        all.forEach(Entry::unload);
    }

    public int size() {
        return entries.size();
    }

    private static void requireRenderThread() {
        if (!Minecraft.getInstance().isSameThread()) {
            throw new IllegalStateException("Textures can only be accessed from the render thread.");
        }
    }

    public static final class TextureInstance implements AutoCloseable {

        private final Entry entry;
        private final Consumer<TextureInstance> onUpdate;
        private volatile boolean closed;

        private TextureInstance(Entry entry, Consumer<TextureInstance> onUpdate) {
            this.entry = entry;
            this.onUpdate = onUpdate;
        }

        public ResourceLocation location() {
            ResourceLocation location = entry.location;
            return closed || location == null ? EMPTY_LOCATION : location;
        }

        public State state() {
            return entry.state;
        }

        public boolean isClosed() {
            return closed;
        }

        public <M> Optional<M> meta(ResourceKey<M> id) {
            TextureDefinition<?> definition = entry.definitions.get(id);
            return definition == null ? Optional.empty() : definition.meta(id.type());
        }

        @Override
        public void close() {
            closed = true;
            Minecraft.getInstance().execute(() -> entry.remove(this));
        }
    }

    public static final class Scope implements AutoCloseable {

        private final Map<ITextureSpec, TextureInstance> instances = new HashMap<>();
        private final Consumer<TextureInstance> onUpdate;

        public Scope() {
            this(textureInstance -> {});
        }

        public Scope(Consumer<TextureInstance> onUpdate) {
            this.onUpdate = onUpdate;
        }

        public TextureInstance get(ITextureSpec spec) {
            TextureInstance textureInstance = instances.get(spec);
            if (textureInstance == null || textureInstance.isClosed()) {
                textureInstance = INSTANCE.acquire(spec, onUpdate);
                instances.put(spec, textureInstance);
            }
            return textureInstance;
        }

        @Override
        public void close() {
            instances.values().forEach(TextureInstance::close);
            instances.clear();
        }
    }

    private final class Entry {

        private final ITextureSpec spec;

        private final Set<TextureInstance> textureInstances = new HashSet<>();
        private Map<ResourceKey<?>, CompletableFuture<Optional<TextureDefinition<?>>>> requests = Map.of();
        private boolean loading;
        private int loadId;
        private boolean dynamic;

        private volatile State state = State.LOADING;
        private volatile ResourceLocation location;
        private volatile Map<ResourceKey<?>, TextureDefinition<?>> definitions = Map.of();

        private Entry(ITextureSpec spec) {
            this.spec = spec;
        }

        private void load() {
            int currentLoad = ++loadId;
            loading = true;
            if (state == State.FAILED) {
                state = State.LOADING;
            }

            Map<ResourceKey<?>, CompletableFuture<Optional<TextureDefinition<?>>>> pending = new HashMap<>(spec.dependencies().size());
            spec.dependencies().forEach(id -> pending.put(id, definition(id)));
            requests = pending;

            CompletableFuture.allOf(pending.values().toArray(CompletableFuture[]::new)).whenComplete((v, e) -> Minecraft.getInstance().execute(() -> {
                if (currentLoad == loadId) finish();
            }));
        }

        private void finish() {
            loading = false;
            try {
                Map<ResourceKey<?>, TextureDefinition<?>> loaded = new HashMap<>();
                for (Map.Entry<ResourceKey<?>, CompletableFuture<Optional<TextureDefinition<?>>>> request : requests.entrySet()) {
                    loaded.put(request.getKey(), request.getValue().join().orElseThrow(() -> new IOException("Texture not found: " + request.getKey())));
                }

                Optional<ResourceLocation> file = spec.vanillaFile(loaded);
                ResourceLocation newLocation = file.isPresent() ? file.get() : upload(spec.compile(loaded));
                releaseTexture();
                location = newLocation;
                dynamic = file.isEmpty();
                definitions = Map.copyOf(loaded);
                state = State.READY;
            } catch (Exception e) {
                TrafficCraft.LOGGER.error("Failed to load texture: {}", spec, e);
                releaseTexture();
                definitions = Map.of();
                state = State.FAILED;
            }
            List.copyOf(textureInstances).forEach(textureInstance -> {
                if (!textureInstance.closed) textureInstance.onUpdate.accept(textureInstance);
            });
        }

        private ResourceLocation upload(NativeImage image) {
            ResourceLocation newLocation = new ResourceLocation(TrafficCraft.MOD_ID, "dynamic_texture/" + nextResourceId++);
            Minecraft.getInstance().getTextureManager().register(newLocation, new DynamicTexture(image));
            return newLocation;
        }

        private void remove(TextureInstance textureInstance) {
            if (textureInstances.remove(textureInstance) && textureInstances.isEmpty()) {
                entries.remove(spec, this);
                unload();
            }
        }

        private void unload() {
            loadId++;
            loading = false;
            requests = Map.of();
            definitions = Map.of();
            textureInstances.forEach(textureInstance -> textureInstance.closed = true);
            textureInstances.clear();
            releaseTexture();
        }

        private void releaseTexture() {
            if (dynamic && location != null) {
                ResourceLocation oldLocation = location;
                Minecraft.getInstance().tell(() -> Minecraft.getInstance().getTextureManager().release(oldLocation));
            }
            location = null;
            dynamic = false;
        }
    }
}
