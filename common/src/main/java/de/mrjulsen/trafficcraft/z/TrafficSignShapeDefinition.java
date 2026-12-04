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

    public record VoxelShapeDefinition(Shape[] shapes) {

        public record Shape(double[] from, double[] to) {
            public static final Codec<double[]> VEC2_CODEC = Codec.DOUBLE.listOf().comapFlatMap(
                    list -> Util.fixedSize(list, 2).map(l -> new double[] { l.get(0), l.get(1) }),
                    a -> List.of(a[0], a[1])
            );

            public static final Codec<Shape> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                    VEC2_CODEC.fieldOf("from").forGetter(Shape::from),
                    VEC2_CODEC.fieldOf("to").forGetter(Shape::from)
            ).apply(instance, Shape::new));
        }

        public static final Codec<VoxelShapeDefinition> CODEC = Shape.CODEC.listOf().xmap(
                list -> new VoxelShapeDefinition(list.toArray(Shape[]::new)),
                def -> List.of(def.shapes())
        );

        public VoxelShape toVoxelShape(double z1, double z2) {
            VoxelShape[] vs = new VoxelShape[shapes.length];
            for (int i = 0; i < shapes.length; i++) {
                Shape sh = shapes[i];
                double x1 = Math.min(sh.from[0], sh.to[0]);
                double x2 = Math.max(sh.from[0], sh.to[0]);
                double y1 = Math.min(sh.from[1], sh.to[1]);
                double y2 = Math.max(sh.from[1], sh.to[1]);
                vs[i] = Block.box(x1, y1, z1, x2, y2, z2);
            }
            VoxelShape fs = Shapes.or(Shapes.empty(), vs);
            return fs;
        }
    }
}