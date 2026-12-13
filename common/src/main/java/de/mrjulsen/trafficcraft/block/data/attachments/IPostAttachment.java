package de.mrjulsen.trafficcraft.block.data.attachments;

import de.mrjulsen.mcdragonlib.client.ber.BERGraphics;
import de.mrjulsen.mcdragonlib.client.model.ModelContext;
import de.mrjulsen.mcdragonlib.client.model.mesh.Mesh;
import de.mrjulsen.mcdragonlib.data.INBTSerializable;
import de.mrjulsen.trafficcraft.registry.builtin.PostAttachmentRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

public interface IPostAttachment<T extends IPostAttachment<T>> extends INBTSerializable {

    record AttachmentArea(double offset, double width, double height) {
        public double halfAngle(Direction.Axis axis) {
            double size = axis == Direction.Axis.Y ? width : height;
            return Math.toDegrees(Math.atan(size / 2D / offset));
        }
    }

    float getRotation();
    PostAttachmentRegistry.PostAttachmentRegistryObject<T> getRegistryType();
    PostAttachmentRegistry.Properties getProperties();
    AttachmentArea requiredSpace();

    Mesh getModel(BlockState state, RandomSource random, ModelContext context);
    VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos);

    default InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return InteractionResult.PASS;
    }

    default void renderAdditional(BERGraphics<?> graphics, float partialTick) {}

    default List<ItemStack> getDrops(Level level, BlockState state, BlockPos pos, Player player) {
        return List.of(new ItemStack(getRegistryType().item().get()));
    }

    default void consumeItemsOnPlace(Level level, BlockState state, BlockPos pos, Player player, ItemStack stack) {
        stack.shrink(1);
    }

    default void tick(Level level, BlockPos pos) {}

    default void onLoad(Level level, BlockPos pos) {}

    default void onUnload(Level level, BlockPos pos) {}

    default void onCreated(Level level, BlockPos pos) {}

    default void onRemoved(Level level, BlockPos pos) {}


    default boolean requirePostPart(BlockGetter level, BlockPos pos, BlockState state, Direction.Axis rotationAxis, Direction direction) {
        return rotationAxis == direction.getAxis();
    }

    default Vec3 getRotationAxis(Direction.Axis axis) {
        Direction dir = getProperties().getDirection();
        Vec3 axisVec = Vec3.atLowerCornerOf(Direction.get(Direction.AxisDirection.POSITIVE, axis).getNormal());
        int sign = switch (axis) {
            case X -> -dir.getAxisDirection().getStep();
            case Z -> dir.getAxisDirection().getStep();
            case Y -> 1;
        };
        return axisVec.scale(sign);
    }

    default Vec3 getFacingVector(Direction.Axis axis, float rotation) {
        Vec3 normal = Vec3.atLowerCornerOf(getProperties().getDirection().getNormal());
        Vec3 right = getRotationAxis(axis).cross(normal);
        double rad = Math.toRadians(rotation);
        return normal.scale(Math.cos(rad)).add(right.scale(Math.sin(rad)));
    }
}
