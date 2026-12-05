package de.mrjulsen.trafficcraft.data.texture.client;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;
import de.mrjulsen.trafficcraft.data.texture.TextureAssets;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;
import de.mrjulsen.trafficcraft.data.texture.client.spec.ITextureSpec;
import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.registry.ReloadListenerRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;

import java.io.IOException;
import java.util.*;
import java.util.function.Consumer;

public final class TextureCache {

    public enum State { LOADING, READY, FAILED }

    public static final TextureCache INSTANCE = new TextureCache();

    private static final ResourceLocation EMPTY_LOCATION = new ResourceLocation(TrafficCraft.MOD_ID, "dynamic_texture/empty");

    private final Map<ITextureSpec, CompiledTexture> textures = new HashMap<>();
    private long nextTextureId;
    private boolean emptyRegistered;

    private TextureCache() {}

    public static void init() {
        ReloadListenerRegistry.register(PackType.CLIENT_RESOURCES, TextureCacheReloadListener.INSTANCE);
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(player -> Minecraft.getInstance().execute(INSTANCE::clear));
    }

    public Handle acquire(ITextureSpec spec) {
        return acquire(spec, handle -> {});
    }

    public Handle acquire(ITextureSpec spec, Consumer<Handle> onUpdate) {
        requireRenderThread();
        if (!emptyRegistered) {
            Minecraft.getInstance().getTextureManager().register(EMPTY_LOCATION, new DynamicTexture(new NativeImage(1, 1, true)));
            emptyRegistered = true;
        }

        CompiledTexture texture = textures.get(spec);
        boolean created = texture == null;
        if (created) {
            texture = new CompiledTexture(spec);
            textures.put(spec, texture);
        }

        Handle handle = new Handle(texture, onUpdate);
        texture.handles.add(handle);
        if (created) {
            texture.load();
        } else if (texture.state != State.LOADING) {
            onUpdate.accept(handle);
        }
        return handle;
    }

    public void reload() {
        requireRenderThread();
        List.copyOf(textures.values()).forEach(CompiledTexture::compile);
    }

    public void clear() {
        requireRenderThread();
        List<CompiledTexture> all = List.copyOf(textures.values());
        textures.clear();
        all.forEach(CompiledTexture::unload);
    }

    public int size() {
        return textures.size();
    }

    private static void requireRenderThread() {
        if (!Minecraft.getInstance().isSameThread()) {
            throw new IllegalStateException("Textures can only be accessed from the render thread.");
        }
    }

    public static final class Handle implements AutoCloseable {

        private final CompiledTexture texture;
        private final Consumer<Handle> onUpdate;
        private volatile boolean closed;

        private Handle(CompiledTexture texture, Consumer<Handle> onUpdate) {
            this.texture = texture;
            this.onUpdate = onUpdate;
        }

        public ResourceLocation location() {
            ResourceLocation location = texture.location;
            return closed || location == null ? EMPTY_LOCATION : location;
        }

        public State state() {
            return texture.state;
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
            Minecraft.getInstance().execute(() -> texture.release(this));
        }
    }

    public static final class Scope implements AutoCloseable {

        private final Map<ITextureSpec, Handle> handles = new HashMap<>();
        private final Consumer<Handle> onUpdate;

        public Scope() {
            this(handle -> {});
        }

        public Scope(Consumer<Handle> onUpdate) {
            this.onUpdate = onUpdate;
        }

        public Handle get(ITextureSpec spec) {
            Handle handle = handles.get(spec);
            if (handle == null || handle.isClosed()) {
                handle = INSTANCE.acquire(spec, onUpdate);
                handles.put(spec, handle);
            }
            return handle;
        }

        @Override
        public void close() {
            handles.values().forEach(Handle::close);
            handles.clear();
        }
    }

    private final class CompiledTexture {

        private final ITextureSpec spec;
        private final Set<Handle> handles = new HashSet<>();
        private final List<TextureAssets.Handle<?>> assets = new ArrayList<>();

        private volatile State state = State.LOADING;
        private volatile ResourceLocation location;
        private boolean dynamic;

        private CompiledTexture(ITextureSpec spec) {
            this.spec = spec;
        }

        private void load() {
            for (TextureRef<?> ref : spec.dependencies()) {
                assets.add(ClientTextureAssets.INSTANCE.acquire(ref, asset -> compileWhenLoaded()));
            }
            compileWhenLoaded();
        }

        private void compileWhenLoaded() {
            if (state == State.LOADING && assets.size() == spec.dependencies().size() && assets.stream().allMatch(TextureAssets.Handle::isLoaded)) {
                compile();
            }
        }

        private void compile() {
            if (state == State.LOADING && !assets.stream().allMatch(TextureAssets.Handle::isLoaded)) {
                return;
            }
            try {
                Map<TextureRef<?>, TextureAsset<?>> loaded = new HashMap<>();
                for (TextureAssets.Handle<?> asset : assets) {
                    loaded.put(asset.ref(), asset.asset().orElseThrow(() -> new IOException("Texture asset not found: " + asset.ref())));
                }

                Optional<ResourceLocation> file = spec.vanillaFile(loaded);
                ResourceLocation newLocation = file.isPresent() ? file.get() : upload(spec.compile(loaded));
                releaseTexture();
                location = newLocation;
                dynamic = file.isEmpty();
                state = State.READY;
            } catch (Exception e) {
                TrafficCraft.LOGGER.error("Failed to load texture: {}", spec, e);
                releaseTexture();
                state = State.FAILED;
            }
            List.copyOf(handles).forEach(handle -> {
                if (!handle.closed) handle.onUpdate.accept(handle);
            });
        }

        private ResourceLocation upload(NativeImage image) {
            ResourceLocation newLocation = new ResourceLocation(TrafficCraft.MOD_ID, "dynamic_texture/" + nextTextureId++);
            Minecraft.getInstance().getTextureManager().register(newLocation, new DynamicTexture(image));
            return newLocation;
        }

        private void release(Handle handle) {
            if (handles.remove(handle) && handles.isEmpty() && textures.get(spec) == this) {
                textures.remove(spec);
                unload();
            }
        }

        private void unload() {
            handles.forEach(handle -> handle.closed = true);
            handles.clear();
            assets.forEach(TextureAssets.Handle::close);
            assets.clear();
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
