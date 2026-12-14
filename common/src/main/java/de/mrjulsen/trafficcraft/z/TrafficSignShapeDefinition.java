package de.mrjulsen.trafficcraft.z;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.mrjulsen.mcdragonlib.util.TextUtils;
import de.mrjulsen.trafficcraft.util.BitMask;
import de.mrjulsen.trafficcraft.util.RelativeDirection;
import net.minecraft.Util;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.*;

public record TrafficSignShapeDefinition(
        ResourceLocation modelId,
        Optional<ResourceLocation> iconId,
        Component name,
        Component description,
        Optional<VoxelShapeDefinition> voxelShape,
        Map<Direction.Axis, List<RelativeDirection>> postParts,
        BitMask drawShape
) {

    private static final Map<Direction.Axis, List<RelativeDirection>> DEFAULT_PARTS = Map.of(
            Direction.Axis.Y, List.of(RelativeDirection.TOP, RelativeDirection.BOTTOM),
            Direction.Axis.X, List.of(RelativeDirection.LEFT, RelativeDirection.RIGHT),
            Direction.Axis.Z, List.of(RelativeDirection.LEFT, RelativeDirection.RIGHT)
    );

    private static final BitMask DEFAULT_BIT_MASK = new BitMask(32, 32);
    static {
        DEFAULT_BIT_MASK.fill(0, DEFAULT_BIT_MASK.length(), true);
    }

    private static final Codec<Map<Direction.Axis, List<RelativeDirection>>> AXIS_MAP_CODEC = Codec.unboundedMap(Codec.STRING, RelativeDirection.CODEC.listOf()).flatXmap(TrafficSignShapeDefinition::decodeKeys, TrafficSignShapeDefinition::encodeKeys);


    public static final Codec<TrafficSignShapeDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("model_id").forGetter(TrafficSignShapeDefinition::modelId),
            ResourceLocation.CODEC.optionalFieldOf("icon_id").forGetter(TrafficSignShapeDefinition::iconId),
            ExtraCodecs.COMPONENT.optionalFieldOf("name", TextUtils.empty()).forGetter(TrafficSignShapeDefinition::name),
            ExtraCodecs.COMPONENT.optionalFieldOf("description", TextUtils.empty()).forGetter(TrafficSignShapeDefinition::description),
            VoxelShapeDefinition.CODEC.optionalFieldOf("shape").forGetter(TrafficSignShapeDefinition::voxelShape),
            AXIS_MAP_CODEC.optionalFieldOf("post_parts", DEFAULT_PARTS).forGetter(TrafficSignShapeDefinition::postParts),
            BitMask.CODEC.optionalFieldOf("draw_area", DEFAULT_BIT_MASK).forGetter(TrafficSignShapeDefinition::drawShape)
    ).apply(instance, TrafficSignShapeDefinition::new));


    private static DataResult<? extends Map<String, List<RelativeDirection>>> encodeKeys(Map<Direction.Axis, List<RelativeDirection>> map) {
        Map<List<RelativeDirection>, String> entriesByValue = new HashMap<>(map.size());
        for (Map.Entry<Direction.Axis, List<RelativeDirection>> entry : map.entrySet()) {
            entriesByValue.compute(entry.getValue(), (key, oldVal) -> (oldVal == null ? "" : oldVal) + entry.getKey().getName());
        }
        Map<String, List<RelativeDirection>> result = new HashMap<>(entriesByValue.size());
        for (Map.Entry<List<RelativeDirection>, String> entry : entriesByValue.entrySet()) {
            result.put(entry.getValue(), entry.getKey());
        }
        return DataResult.success(result);
    }

    private static DataResult<? extends Map<Direction.Axis, List<RelativeDirection>>> decodeKeys(Map<String, List<RelativeDirection>> map) {
        Map<Direction.Axis, List<RelativeDirection>> result = new HashMap<>(Direction.Axis.values().length);
        for (Map.Entry<String, List<RelativeDirection>> entry : map.entrySet()) {
            for (char c : entry.getKey().toCharArray()) {
                final char axis = c;
                Direction.Axis ax = Direction.Axis.byName(String.valueOf(axis));
                if (ax == null) {
                    return DataResult.error(() -> "Invalid axis " + axis + ".");
                }
                result.merge(ax, entry.getValue(), (k, v) -> {
                    List<RelativeDirection> l = new ArrayList<>(k.size() + v.size());
                    l.addAll(k);
                    l.addAll(v);
                    return l;
                });
            }
        }
        return DataResult.success(result);
    }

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