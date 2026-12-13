package de.mrjulsen.trafficcraft.block;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import com.google.common.collect.Multimap;
import com.google.common.collect.MultimapBuilder;
import de.mrjulsen.mcdragonlib.util.MapCache;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.block.data.ITrafficPostLike;
import de.mrjulsen.trafficcraft.block.data.attachments.*;
import de.mrjulsen.trafficcraft.block.entity.PostBlockEntity;
import de.mrjulsen.trafficcraft.data.IBlockExtension;
import de.mrjulsen.trafficcraft.registry.ModBlockEntities;
import de.mrjulsen.trafficcraft.registry.ModBlockTags;
import de.mrjulsen.trafficcraft.registry.builtin.PostAttachmentRegistry;
import de.mrjulsen.trafficcraft.util.VoxelShapeRotator;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

public class TrafficSignPostBlock extends BaseEntityBlock implements SimpleWaterloggedBlock, ITrafficPostLike, IBlockExtension {

    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;

    public static final BooleanProperty NORTH = PipeBlock.NORTH;
    public static final BooleanProperty EAST = PipeBlock.EAST;
    public static final BooleanProperty SOUTH = PipeBlock.SOUTH;
    public static final BooleanProperty WEST = PipeBlock.WEST;
    public static final BooleanProperty UP = PipeBlock.UP;
    public static final BooleanProperty DOWN = PipeBlock.DOWN;
    public static final BooleanProperty EXTEND_BOTTOM = BooleanProperty.create("bottom_extension");

    public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = PipeBlock.PROPERTY_BY_DIRECTION.entrySet().stream().collect(Util.toMap());
    public static final Multimap<Axis, BooleanProperty> PROPERTY_BY_AXIS = MultimapBuilder.hashKeys().arrayListValues(2).build();
    static {
        for (Map.Entry<Direction, BooleanProperty> prop : PROPERTY_BY_DIRECTION.entrySet()) {
            PROPERTY_BY_AXIS.put(prop.getKey().getAxis(), prop.getValue());
        }
    }

    public static final VoxelShape SHAPE_BASE = Block.box(7, 7, 7, 9, 9, 9);
    public static final VoxelShape SHAPE_NORTH = Block.box(7, 7, 0, 9, 9, 7);
    public static final VoxelShape SHAPE_EAST = Block.box(9, 7, 7, 16, 9, 9);
    public static final VoxelShape SHAPE_SOUTH = Block.box(7, 7, 9, 9, 9, 16);
    public static final VoxelShape SHAPE_WEST = Block.box(0, 7, 7, 7, 9, 9);
    public static final VoxelShape SHAPE_UP = Block.box(7, 9, 7, 9, 16, 9);
    public static final VoxelShape SHAPE_DOWN = Block.box(7, 0, 7, 9, 7, 9);
    private static final VoxelShape SHAPE_EXTEND_DOWN = Block.box(7, -16, 7, 9, 0, 9);

    private static final MapCache<VoxelShape, BlockState, BlockState> SHAPES = new MapCache<>(state -> {
        VoxelShape shape = SHAPE_BASE;
        Axis axis = state.getValue(AXIS);

        boolean hasNorth = state.getValue(NORTH);
        boolean hasEast = state.getValue(EAST);
        boolean hasSouth = state.getValue(SOUTH);
        boolean hasWest = state.getValue(WEST);
        boolean hasUp = state.getValue(UP);
        boolean hasDown = state.getValue(DOWN);
        boolean hasNothing = !hasNorth && !hasEast && !hasSouth && !hasWest && !hasDown && !hasUp;

        if (hasNothing) {
            shape = switch (axis) {
                case X -> Shapes.or(shape, SHAPE_EAST, SHAPE_WEST);
                case Y -> Shapes.or(shape, SHAPE_UP, SHAPE_DOWN);
                case Z -> Shapes.or(shape, SHAPE_NORTH, SHAPE_SOUTH);
            };
        } else {
            if (hasNorth) shape = Shapes.or(shape, SHAPE_NORTH);
            if (hasEast) shape = Shapes.or(shape, SHAPE_EAST);
            if (hasSouth) shape = Shapes.or(shape, SHAPE_SOUTH);
            if (hasWest) shape = Shapes.or(shape, SHAPE_WEST);
            if (hasUp) shape = Shapes.or(shape, SHAPE_UP);
            if (hasDown) shape = Shapes.or(shape, SHAPE_DOWN);
        }

        if (state.getValue(EXTEND_BOTTOM)) {
            shape = Shapes.or(shape, SHAPE_EXTEND_DOWN);
        }

        return shape;
    }, BlockState::hashCode);


    private record AttachmentShapeKey(Class<?> clazz, VoxelShape rawShape, Quaternionf rotation) {}
    private final Map<AttachmentShapeKey, VoxelShape> transformedAttachmentShapes = new ConcurrentHashMap<>();


    public TrafficSignPostBlock() {
        super(BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(1.0f)
                .requiresCorrectToolForDrops()
                .sound(SoundType.LANTERN)
        );

        this.registerDefaultState(this.stateDefinition.any()
                .setValue(WATERLOGGED, false)
                .setValue(AXIS, Axis.Y)
                .setValue(NORTH, false)
                .setValue(SOUTH, false)
                .setValue(WEST, false)
                .setValue(EAST, false)
                .setValue(UP, false)
                .setValue(DOWN, false)
                .setValue(EXTEND_BOTTOM, false)
        );
    }


    private VoxelShape getAttachmentShape(BlockState state, BlockGetter level, BlockPos pos, PostBlockEntity blockEntity, IPostAttachment<?> attachment) {
        final Quaternionf rot = IAttachableBlockEntity.getAttachmentRotation(attachment, state.getValue(AXIS));
        final VoxelShape shape = attachment.getShape(state, level, pos);
        final AttachmentShapeKey key = new AttachmentShapeKey(attachment.getClass(), shape, rot);
        return transformedAttachmentShapes.computeIfAbsent(key, k -> VoxelShapeRotator.rotateByQuaternion(shape, rot).optimize());
    }

    @Override
    public VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
        VoxelShape shape = SHAPES.get(pState, pState);
        if (pLevel.getBlockEntity(pPos) instanceof PostBlockEntity be) {
            for (IPostAttachment<?> attachment : be.getAttachments().values()) {
                shape = Shapes.or(shape, getAttachmentShape(pState, pLevel, pPos, be, attachment));
            }
        }
        return shape;
    }

    @Override
    public boolean isPathfindable(BlockState pState, BlockGetter pLevel, BlockPos pPos, PathComputationType pType) {
        return false;
    }

    @Override
    public BlockState rotate(BlockState pState, Rotation pRot) {
        return switch (pRot) {
            case COUNTERCLOCKWISE_90, CLOCKWISE_90 -> switch (pState.getValue(AXIS)) {
                case X -> pState.setValue(AXIS, Axis.Z);
                case Z -> pState.setValue(AXIS, Axis.X);
                default -> pState;
            };
            default -> pState;
        };
    }

    private static boolean needsBottomExtension(BlockState pState, BlockState belowBlock) {
        if (pState.getValue(AXIS) != Axis.Y) return false;

        return belowBlock.hasProperty(BlockStateProperties.LAYERS)
                || belowBlock.is(ModBlockTags.POST_EXTENSION)
                || (belowBlock.getBlock() instanceof SlabBlock
                && belowBlock.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.BOTTOM);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState neighbourState, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        BlockState belowBlock = level.getBlockState(pos.below());

        return computeState(level, state, pos)
                .setValue(EXTEND_BOTTOM, needsBottomExtension(state, belowBlock));
    }

    @Override
    @SuppressWarnings("deprecation")
    public FluidState getFluidState(BlockState pState) {
        return pState.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(pState);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluidstate = context.getLevel().getFluidState(context.getClickedPos());
        BlockGetter level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Axis axis = context.getClickedFace().getAxis();

        BlockState newState = this.defaultBlockState()
                .setValue(WATERLOGGED, fluidstate.getType() == Fluids.WATER)
                .setValue(AXIS, axis);

        return computeState(context.getLevel(), newState, pos)
                .setValue(EXTEND_BOTTOM, needsBottomExtension(newState, level.getBlockState(pos.below())));
    }

    public BlockState computeState(LevelAccessor level, BlockState baseState, BlockPos pos) {
        BlockState newState = baseState;
        Axis axis = baseState.getValue(AXIS);

        EnumSet<Direction> connections = EnumSet.noneOf(Direction.class);
        boolean onlyAxisConnections = true;
        for (Direction dir : Direction.values()) {
            BlockPos neighborPos = pos.relative(dir);
            BlockState neighborState = level.getBlockState(neighborPos);

            boolean isSturdy = neighborState.isFaceSturdy(level, neighborPos, dir.getOpposite());
            boolean connects = connectsTo(level, pos, newState, neighborPos, neighborState, isSturdy, dir);

            if (connects) {
                connections.add(dir);

                if (dir.getAxis() != axis) {
                    onlyAxisConnections = false;
                }
            }
        }

        Collection<IPostAttachment<?>> attachments = level.getBlockEntity(pos) instanceof IAttachableBlockEntity be ? be.getAttachments().values() : List.of();
        for (Direction dir : Direction.values()) {
            newState = newState.setValue(PROPERTY_BY_DIRECTION.get(dir), isPartVisible(level, pos, baseState, dir, connections, attachments, axis, onlyAxisConnections));
        }
        return newState;
    }

    public boolean isPartVisible(LevelAccessor level, BlockPos pos, BlockState state, Direction dir, EnumSet<Direction> connections, Collection<IPostAttachment<?>> attachments, Axis axis, boolean onlyAxisConnections) {
        if (connections.contains(dir)) {
            return true;
        }
        if (!attachments.isEmpty()) {
            for (IPostAttachment<?> attachment : attachments) {
                if (attachment.requirePostPart(level, pos, state, axis, dir)) {
                    return true;
                }
            }
            return false;
        }
        if (dir.getAxis() != axis) {
            return false;
        }
        return onlyAxisConnections;
    }

    public BlockState updateAttachmentState(Level level, BlockState state, BlockPos pos) {
        boolean hasAttachment = level.getBlockEntity(pos) instanceof IAttachableBlockEntity be && !be.getAttachments().isEmpty();
        for (BooleanProperty b : PROPERTY_BY_AXIS.get(state.getValue(AXIS))) {
            state = state.setValue(b, hasAttachment);
        }
        return state;
    }

    public boolean connectsTo(LevelAccessor level, BlockPos pos, BlockState state, BlockPos targetPos, BlockState targetState, boolean targetSideSolid, Direction direction) {
        if (targetState.getBlock() instanceof ITrafficPostLike postLike) {
            return canConnect(level, pos, state, direction) && postLike.canConnect(level, targetPos, targetState, direction.getOpposite());
        }
        return state.getValue(AXIS).test(direction) && targetSideSolid;
    }

    @Override
    public boolean canConnect(BlockGetter level, BlockPos pos, BlockState state, Direction direction) {
        if (level.getBlockEntity(pos) instanceof PostBlockEntity be) {
            return be.getAttachment(direction).isEmpty();
        }
        return true;
    }

    @Override
    public boolean canAttach(BlockState pState, BlockPos pPos, Direction pDirection) {
        if (pDirection.getAxis() == Axis.Y) {
            return false;
        }

        boolean isVerticalFree =
                pState.getValue(AXIS) == Axis.Y
                        && !pState.getValue(EAST)
                        && !pState.getValue(WEST)
                        && !pState.getValue(NORTH)
                        && !pState.getValue(SOUTH);

        return isVerticalFree || pState.getValue(UP);
    }

    @Override
    protected void createBlockStateDefinition(Builder<Block, BlockState> pBuilder) {
        super.createBlockStateDefinition(pBuilder);
        pBuilder.add(WATERLOGGED, AXIS, NORTH, SOUTH, WEST, EAST, UP, DOWN, EXTEND_BOTTOM);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new PostBlockEntity(ModBlockEntities.POST.get(), pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }


    @Override
    public boolean trafficcraft$onDestroyed(BlockState state, Level level, BlockPos pos, Player player) {
        VoxelShape shape = getShape(state, level, pos, CollisionContext.empty());
        BlockHitResult hit = shape.clip(player.getEyePosition(), player.getEyePosition().add(player.getLookAngle().scale(TrafficCraft.blockReach(player))), pos);
        if (hit == null) {
            return false;
        }

        return getAttachmentAt(level, state, pos, hit).map(res -> {
            res.blockEntity().getAttachments().values().remove(res.attachment());
            res.blockEntity().notifyUpdate();

            BlockState newState = computeState(level, state, pos);
            level.setBlock(pos, newState, Block.UPDATE_ALL);
            level.sendBlockUpdated(pos, state, newState, Block.UPDATE_ALL);

            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
            if (!player.getAbilities().instabuild) {
                for (ItemStack stack : res.attachment().getDrops(level, state, pos, player)) {
                    Block.popResourceFromFace(level, pos, res.attachment().getProperties().getDirection(), stack);
                }
            }

            if (level instanceof ClientLevel lvl) {
                destroy(lvl, pos, state, res.attachment());
                SoundType soundtype = res.attachment().getProperties().getSoundType();
                level.playLocalSound(pos, soundtype.getBreakSound(), SoundSource.BLOCKS, (soundtype.getVolume() + 1.0F) / 2.0F, soundtype.getPitch() * 0.8F, false);

            }
            return true;
        }).orElse(false);
    }

    public void destroy(ClientLevel level, BlockPos pos, BlockState state, IPostAttachment<?> attachments) {
        if (!(level.getBlockEntity(pos) instanceof PostBlockEntity be)) {
            return;
        }

        AABB aabb = getAttachmentShape(state, level, pos, be, attachments).bounds();
        double d = aabb.minX;
        double e = aabb.minY;
        double f = aabb.minZ;
        double g = aabb.maxX;
        double h = aabb.maxY;
        double m = aabb.maxZ;

        double d1 = Math.min(1.0F, g - d);
        double d2 = Math.min(1.0F, h - e);
        double d3 = Math.min(1.0F, m - f);
        int i = Math.max(2, Mth.ceil(d1 / (double)0.25F));
        int j = Math.max(2, Mth.ceil(d2 / (double)0.25F));
        int k = Math.max(2, Mth.ceil(d3 / (double)0.25F));

        for(int l = 0; l < i; ++l) {
            for(int i1 = 0; i1 < j; ++i1) {
                for(int j1 = 0; j1 < k; ++j1) {
                    double d4 = ((double)l + (double)0.5F) / (double)i;
                    double d5 = ((double)i1 + (double)0.5F) / (double)j;
                    double d6 = ((double)j1 + (double)0.5F) / (double)k;
                    double d7 = d4 * d1 + d;
                    double d8 = d5 * d2 + e;
                    double d9 = d6 * d3 + f;
                    TerrainParticle p = new TerrainParticle(level, (double)pos.getX() + d7, (double)pos.getY() + d8, (double)pos.getZ() + d9, d4 - (double)0.5F, d5 - (double)0.5F, d6 - (double)0.5F, state, pos);
                    Minecraft.getInstance().particleEngine.add(p);
                }
            }
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = new ArrayList<>(super.getDrops(state, params));
        BlockEntity be = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof IAttachableBlockEntity abe) {
            for (IPostAttachment<?> attachment : abe.getAttachments().values()) {
                for (ItemStack stack : attachment.getDrops(params.getLevel(), state, be.getBlockPos(), null)) {
                    Block.popResourceFromFace(params.getLevel(), be.getBlockPos(), attachment.getProperties().getDirection(), stack);
                }
            }
        }

        return drops;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        Vec3 localPos = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());

        if (level.getBlockEntity(pos) instanceof PostBlockEntity be) {
            Map<Direction, IPostAttachment<?>> map = Map.copyOf(be.getAttachments());
            for (Map.Entry<Direction, IPostAttachment<?>> entry : map.entrySet()) {
                IPostAttachment<?> attachment = entry.getValue();
                VoxelShape shape = getAttachmentShape(state, level, pos, be, attachment);

                boolean isHit = shape.toAabbs().stream()
                        .map(bb -> bb.inflate(0.002))
                        .anyMatch(bb -> bb.contains(localPos));

                if (isHit) {
                    return attachment.use(state, level, pos, player, hand, hit);
                }
            }

            ItemStack stack = player.getItemInHand(hand);
            Axis axis = be.getBlockState().getValue(TrafficSignPostBlock.AXIS);

            if (hit.getDirection().getAxis() != Axis.Y && PostAttachmentRegistry.getForItem(stack.getItem()).map(obj -> {
                IPostAttachment<?> attachment = obj.factory().create(new PostAttachmentRegistry.Properties(be, hit.getDirection()));

                if (state.getOptionalValue(PROPERTY_BY_DIRECTION.get(hit.getDirection())).orElse(false) || (axis == hit.getDirection().getAxis() && !anyConnectionOnOtherAxis(state, hit.getDirection().getAxis()))) {
                    return false;
                }
                if (be.checkRotation(axis, attachment, attachment.getRotation())) {
                    return false;
                }

                be.getAttachments().put(hit.getDirection(), attachment);
                be.notifyUpdate();

                BlockState newState = computeState(level, state, pos);
                level.setBlock(pos, newState, Block.UPDATE_ALL);
                level.sendBlockUpdated(pos, state, newState, Block.UPDATE_ALL);

                SoundType soundtype = attachment.getProperties().getSoundType();
                level.playSound(player, pos, soundtype.getPlaceSound(), SoundSource.BLOCKS, (soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F);
                level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);

                if (!player.getAbilities().instabuild) {
                    attachment.consumeItemsOnPlace(level, state, pos, player, stack);
                }
                return true;
            }).orElse(false)) {
                return InteractionResult.SUCCESS;
            }
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    private record AttachmentResult(PostBlockEntity blockEntity, IPostAttachment<?> attachment) {}
    private Optional<AttachmentResult> getAttachmentAt(Level level, BlockState state, BlockPos pos, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof PostBlockEntity be) {
            Vec3 localPos = hit.getLocation().subtract(pos.getX(), pos.getY(), pos.getZ());
            Map<Direction, IPostAttachment<?>> map = Map.copyOf(be.getAttachments());
            for (Map.Entry<Direction, IPostAttachment<?>> entry : map.entrySet()) {
                IPostAttachment<?> attachment = entry.getValue();
                VoxelShape shape = getAttachmentShape(state, level, pos, be, attachment);

                boolean isHit = shape.toAabbs().stream()
                        .map(bb -> bb.inflate(0.002))
                        .anyMatch(bb -> bb.contains(localPos));

                if (isHit) {
                    return Optional.of(new AttachmentResult(be, attachment));
                }
            }
        }
        return Optional.empty();
    }


    public static boolean anyConnectionOnAxis(BlockState state, Axis axis) {
        for (BooleanProperty prop : PROPERTY_BY_AXIS.get(axis)) {
            if (state.hasProperty(prop) && state.getValue(prop)) {
                return true;
            }
        }
        return false;
    }

    public static boolean anyConnectionOnOtherAxis(BlockState state, Axis axis) {
        for (Axis ax : Axis.values()) {
            if (ax == axis) continue;
            for (BooleanProperty prop : PROPERTY_BY_AXIS.get(ax)) {
                if (state.hasProperty(prop) && state.getValue(prop)) {
                    return true;
                }
            }
        }
        return false;
    }
}