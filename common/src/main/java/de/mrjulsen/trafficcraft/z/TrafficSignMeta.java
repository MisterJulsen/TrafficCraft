package de.mrjulsen.trafficcraft.z;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.mcdragonlib.util.TextUtils;
import de.mrjulsen.trafficcraft.TrafficCraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;

import java.util.Optional;

public record TrafficSignMeta(Optional<ResourceLocation> shapeId, Component name, Component description, String category, boolean drawBackground) {

    public static final ResourceLocation MISC_SHAPE = DLUtils.resourceLocation(TrafficCraft.MOD_ID, "misc");

    public static final MapCodec<TrafficSignMeta> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.optionalFieldOf("shape").forGetter(TrafficSignMeta::shapeId),
            ExtraCodecs.COMPONENT.optionalFieldOf("name", TextUtils.empty()).forGetter(TrafficSignMeta::name),
            ExtraCodecs.COMPONENT.optionalFieldOf("description", TextUtils.empty()).forGetter(TrafficSignMeta::description),
            Codec.STRING.optionalFieldOf("category", "").forGetter(TrafficSignMeta::category),
            Codec.BOOL.optionalFieldOf("draw_background", false).forGetter(TrafficSignMeta::drawBackground)
    ).apply(instance, TrafficSignMeta::new));

    public boolean isNoShape() {
        return shapeId.map(MISC_SHAPE::equals).orElse(false);
    }
}