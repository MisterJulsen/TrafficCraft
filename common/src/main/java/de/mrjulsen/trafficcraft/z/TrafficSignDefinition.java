package de.mrjulsen.trafficcraft.z;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.mrjulsen.mcdragonlib.util.TextUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.Optional;

public record TrafficSignDefinition(Optional<ResourceLocation> shapeId, Component name, Component description, String category, boolean drawBackground) {

    public static final MapCodec<TrafficSignDefinition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("shape").forGetter(TrafficSignDefinition::shapeId),
            ExtraCodecs.COMPONENT.optionalFieldOf("name", TextUtils.empty()).forGetter(TrafficSignDefinition::name),
            ExtraCodecs.COMPONENT.optionalFieldOf("description", TextUtils.empty()).forGetter(TrafficSignDefinition::description),
            Codec.STRING.optionalFieldOf("category", "").forGetter(TrafficSignDefinition::category),
            Codec.BOOL.optionalFieldOf("draw_background", false).forGetter(TrafficSignDefinition::drawBackground)
    ).apply(instance, TrafficSignDefinition::new));
}