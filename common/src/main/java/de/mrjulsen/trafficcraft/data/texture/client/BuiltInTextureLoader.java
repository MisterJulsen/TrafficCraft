package de.mrjulsen.trafficcraft.data.texture.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;
import de.mrjulsen.trafficcraft.data.texture.TextureId;
import de.mrjulsen.trafficcraft.data.texture.TextureType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class BuiltInTextureLoader extends SimpleJsonResourceReloadListener {

    public static final BuiltInTextureLoader INSTANCE = new BuiltInTextureLoader();

    private volatile Map<TextureId.BuiltIn, TextureDefinition<?>> definitions = Map.of();

    private BuiltInTextureLoader() {
        super(new Gson(), "custom_textures");
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<TextureId.BuiltIn, TextureDefinition<?>> loaded = new HashMap<>();

        files.forEach((location, json) -> TextureDefinition.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(e -> TrafficCraft.LOGGER.error("Skipping texture definition {}: {}", location, e))
                .ifPresent(definition -> loaded.put(new TextureId.BuiltIn(location), definition)));

        definitions = Map.copyOf(loaded);

        TrafficCraft.LOGGER.info("Loaded {} texture definitions.", loaded.size());
        TextureCache.INSTANCE.reload();
    }

    public Optional<TextureDefinition<?>> get(TextureId.BuiltIn id) {
        return Optional.ofNullable(definitions.get(id));
    }

    public <M> Map<TextureId.BuiltIn, M> getAll(TextureType<M> type) {
        Map<TextureId.BuiltIn, M> result = new HashMap<>();
        definitions.forEach((id, definition) -> definition.meta(type).ifPresent(meta -> result.put(id, meta)));
        return result;
    }
}
