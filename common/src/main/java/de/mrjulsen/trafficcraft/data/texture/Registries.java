package de.mrjulsen.trafficcraft.data.texture;

import com.mojang.datafixers.util.Unit;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.mrjulsen.trafficcraft.TrafficCraft;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

public final class Registries {
    private Registries() {}

    public static final TextureType<TrafficSign> TRAFFIC_SIGN = TextureType.register(new ResourceLocation(TrafficCraft.MOD_ID, "traffic_sign"), TrafficSign.CODEC, new ResourceLocation(TrafficCraft.MOD_ID, "argb"));
    public static final TextureType<Unit> MASK_PLACEHOLDER = TextureType.register(new ResourceLocation(TrafficCraft.MOD_ID, "mask"), MapCodec.unit(Unit.INSTANCE), new ResourceLocation(TrafficCraft.MOD_ID, "mask"));

    public static void init() {}

    public record TrafficSign(Optional<ResourceLocation> model, String name, String description, String category, Optional<ResourceLocation> background) {

        static final MapCodec<TrafficSign> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                ResourceLocation.CODEC.optionalFieldOf("model").forGetter(TrafficSign::model),
                Codec.STRING.optionalFieldOf("name", "").forGetter(TrafficSign::name),
                Codec.STRING.optionalFieldOf("description", "").forGetter(TrafficSign::description),
                Codec.STRING.optionalFieldOf("category", "").forGetter(TrafficSign::category),
                ResourceLocation.CODEC.optionalFieldOf("background").forGetter(TrafficSign::background)
        ).apply(instance, TrafficSign::new));
    }
}
