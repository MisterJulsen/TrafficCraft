package de.mrjulsen.trafficcraft.z;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.mrjulsen.mcdragonlib.util.TextUtils;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public record TrafficSignShapeDefinition(ResourceLocation modelId, Optional<ResourceLocation> iconId, Component name, Component description, Optional<VoxelShapeDefinition> voxelShape) {

    public static final Codec<TrafficSignShapeDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("model_id").forGetter(TrafficSignShapeDefinition::modelId),
            ResourceLocation.CODEC.optionalFieldOf("icon_id").forGetter(TrafficSignShapeDefinition::iconId),
            ExtraCodecs.COMPONENT.optionalFieldOf("name", TextUtils.empty()).forGetter(TrafficSignShapeDefinition::name),
            ExtraCodecs.COMPONENT.optionalFieldOf("description", TextUtils.empty()).forGetter(TrafficSignShapeDefinition::description),
            VoxelShapeDefinition.CODEC.optionalFieldOf("shape").forGetter(TrafficSignShapeDefinition::voxelShape)
    ).apply(instance, TrafficSignShapeDefinition::new));


    public record VoxelShapeDefinition(double[][] shapes) {

        private static final Codec<double[]> BOX_CODEC = Codec.DOUBLE.listOf().comapFlatMap(
                list -> Util.fixedSize(list, 4).map(l -> l.stream().mapToDouble(Double::doubleValue).toArray()),
                arr -> Arrays.stream(arr).boxed().toList()
        );

        public static final Codec<VoxelShapeDefinition> CODEC = BOX_CODEC.listOf().xmap(
                list -> new VoxelShapeDefinition(list.toArray(double[][]::new)),
                def -> List.of(def.shapes())
        );

        public VoxelShape toVoxelShape(double z1, double z2) {
            VoxelShape[] vs = new VoxelShape[shapes.length];
            for (int i = 0; i < shapes.length; i++) {
                double[] sh = shapes[i];
                double x1 = Math.min(sh[0], sh[2]);
                double x2 = Math.max(sh[0], sh[2]);
                double y1 = Math.min(sh[1], sh[3]);
                double y2 = Math.max(sh[1], sh[3]);
                vs[i] = Block.box(x1, y1, z1, x2, y2, z2);
            }
            return Shapes.or(Shapes.empty(), vs);
        }
    }
}