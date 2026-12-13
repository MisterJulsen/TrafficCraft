package de.mrjulsen.trafficcraft.block.entity;

import com.google.common.collect.ImmutableMap;
import de.mrjulsen.mcdragonlib.block.DLSyncedBlockEntity;
import de.mrjulsen.mcdragonlib.client.model.ICustomModelBlockEntity;
import de.mrjulsen.mcdragonlib.client.model.ModelContext;
import de.mrjulsen.mcdragonlib.util.NbtUtils;
import de.mrjulsen.trafficcraft.block.TrafficSignPostBlock;
import de.mrjulsen.trafficcraft.block.data.attachments.IAttachableBlockEntity;
import de.mrjulsen.trafficcraft.block.data.attachments.IPostAttachment;
import de.mrjulsen.trafficcraft.registry.ModBlockEntities;
import de.mrjulsen.trafficcraft.registry.builtin.PostAttachmentRegistry;
import de.mrjulsen.trafficcraft.util.Utils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PostBlockEntity extends DLSyncedBlockEntity implements ICustomModelBlockEntity, IAttachableBlockEntity {

    public record AttachmentModelData(IPostAttachment<?> attachment, Quaternionf rotation) {}

    public static final ModelContext.ModelProperty<AttachmentModelData[]> PROPERTY_ATTACHMENTS = new ModelContext.ModelProperty<>();
    private static final String NBT_ATTACHMENTS = "Attachments";

    private final Map<Direction, IPostAttachment<?>> attachments = new ConcurrentHashMap<>();


    public PostBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState blockState) {
        super(type, pos, blockState);
    }

    public PostBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POST.get(), pos, state);
    }

    @Override
    public Map<Direction, IPostAttachment<?>> getAttachments() {
        return attachments;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        NbtUtils.putMap(tag, NBT_ATTACHMENTS, attachments, Direction::getName, v -> v.getRegistryType().wrap(v));
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        Map<Direction, IPostAttachment<?>> data = Utils.getMapWithKey(tag, NBT_ATTACHMENTS, Direction::byName, (v, k) -> PostAttachmentRegistry.load(v, new PostAttachmentRegistry.Properties(this, k)).orElse(null));

        List<IPostAttachment<?>> oldAttachments = List.copyOf(this.attachments.values());
        this.attachments.clear();
        for (Map.Entry<Direction, IPostAttachment<?>> entry : data.entrySet()) {
            if (entry.getValue() != null) {
                this.attachments.put(entry.getKey(), entry.getValue());
            }
        }

        if (level != null) {
            this.attachments.values().forEach(x -> x.onLoad(level, worldPosition));
            oldAttachments.forEach(x -> x.onRemoved(level, worldPosition));
        }
    }

    @Override
    public void setLevel(Level level) {
        super.setLevel(level);
        this.attachments.values().forEach(x -> x.onLoad(level, worldPosition));
    }


    @Override
    public ModelContext getModelContext() {
        List<AttachmentModelData> attachmentsList = new ArrayList<>(this.attachments.size());

        Direction.Axis postAxis = Direction.Axis.Y;
        if (level.getBlockState(worldPosition).getBlock() instanceof TrafficSignPostBlock) {
            postAxis = level.getBlockState(worldPosition).getValue(TrafficSignPostBlock.AXIS);
        }

        for (Map.Entry<Direction, IPostAttachment<?>> entry : this.attachments.entrySet()) {
            attachmentsList.add(new AttachmentModelData(entry.getValue(), IAttachableBlockEntity.getAttachmentRotation(entry.getValue(), postAxis)));
        }
        return ModelContext.builder()
                .with(PROPERTY_ATTACHMENTS, attachmentsList.toArray(new AttachmentModelData[0]))
                .build();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        for (IPostAttachment<?> attachment : this.attachments.values()) {
            attachment.onRemoved(getLevel(), getBlockPos());
        }
    }

    @Override
    public boolean allowRotation(Direction.Axis rotAxis, IPostAttachment<?> attachment, float rotDeg) {
        if (rotAxis == attachment.getProperties().getDirection().getAxis()) { // The "Holy F***, no!" case
            return false;
        }

        BlockState state = getBlockState();
        if (state.getBlock() instanceof TrafficSignPostBlock) {
            Direction attDir = attachment.getProperties().getDirection();
            Direction.Axis ax = Direction.Axis.values()[3 ^ rotAxis.ordinal() ^ attDir.getAxis().ordinal()];
            if (TrafficSignPostBlock.anyConnectionOnAxis(state, ax)) {
                if (rotDeg < 0 && state.getOptionalValue(TrafficSignPostBlock.PROPERTY_BY_DIRECTION.get(attDir.getClockWise(rotAxis))).orElse(false)) {
                    return false;
                } else if (rotDeg > 0 && state.getOptionalValue(TrafficSignPostBlock.PROPERTY_BY_DIRECTION.get(attDir.getCounterClockWise(rotAxis))).orElse(false)) {
                    return false;
                }
            }
        }
        return true;
    }
}
