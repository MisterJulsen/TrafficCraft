package de.mrjulsen.trafficcraft.block.data.attachments;

import com.mojang.math.Axis;
import de.mrjulsen.mcdragonlib.block.DLSyncedBlockEntity;
import de.mrjulsen.mcdragonlib.client.ber.BERGraphics;
import de.mrjulsen.mcdragonlib.client.model.ModelContext;
import de.mrjulsen.mcdragonlib.client.model.mesh.BasicMesh;
import de.mrjulsen.mcdragonlib.client.model.mesh.Mesh;
import de.mrjulsen.mcdragonlib.client.util.RenderUtils;
import de.mrjulsen.mcdragonlib.util.DLColor;
import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.mcdragonlib.util.math.Point;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.block.TrafficSignPostBlock;
import de.mrjulsen.trafficcraft.block.data.TrafficSignShape;
import de.mrjulsen.trafficcraft.block.entity.PostBlockEntity;
import de.mrjulsen.trafficcraft.data.NamedTextureKey;
import de.mrjulsen.trafficcraft.data.texture.TextureAssets;
import de.mrjulsen.trafficcraft.data.texture.TextureId;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;
import de.mrjulsen.trafficcraft.data.texture.client.TextureCache;
import de.mrjulsen.trafficcraft.data.texture.client.spec.*;
import de.mrjulsen.trafficcraft.item.CreativePatternCatalogueItem;
import de.mrjulsen.trafficcraft.item.HammerItem;
import de.mrjulsen.trafficcraft.item.PatternCatalogueItem;
import de.mrjulsen.trafficcraft.item.WrenchItem;
import de.mrjulsen.trafficcraft.registry.ModRegistries;
import de.mrjulsen.trafficcraft.registry.builtin.PostAttachmentRegistry;
import de.mrjulsen.trafficcraft.util.RelativeDirection;
import de.mrjulsen.trafficcraft.util.Utils;
import de.mrjulsen.trafficcraft.registry.ModDatapackRegistries;
import de.mrjulsen.trafficcraft.z.TrafficSignMeta;
import de.mrjulsen.trafficcraft.z.TrafficSignShapeDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import java.util.*;

public class TrafficSignPostAttachment extends AbstractPostAttachment<TrafficSignPostAttachment> {

    private static final String NBT_TEXTURE = "SignTexture";

    private static final VoxelShape DEFAULT_SHAPE = Block.box(0, 0, 6, 16, 16, 7);
    private static final ResourceLocation BACKGROUND_TEXTURE = DLUtils.resourceLocation(TrafficCraft.MOD_ID, "block/sign/blank");

    private TextureId textureId;

    private TextureAssets.Handle<TrafficSignMeta> sign;
    private volatile VoxelShape shape;
    private boolean removed;

    // Client only
    private TextureCache.Handle texture;
    private TextureCache.Handle backTexture;

    public TrafficSignPostAttachment(PostAttachmentRegistry.Properties context) {
        super(context.soundType(SoundType.LANTERN));
    }

    @Override
    public PostAttachmentRegistry.PostAttachmentRegistryObject<TrafficSignPostAttachment> getRegistryType() {
        return ModRegistries.TRAFFIC_SIGN_POST_ATTACHMENT;
    }

    public TextureId getTextureId() {
        return textureId;
    }

    public void setTextureId(TextureId id) {
        if (!Objects.equals(textureId, id)) {
            releaseSign();
            textureId = id;
            acquireSign();
        }
        Utils.doIfType(getBlockEntity(), PostBlockEntity.class, DLSyncedBlockEntity::notifyUpdate);
    }

    public Optional<TrafficSignMeta> getMeta() {
        TextureAssets.Handle<TrafficSignMeta> sign = this.sign;
        return sign == null ? Optional.empty() : sign.meta();
    }

    private Optional<TrafficSignShapeDefinition> getShapeDefinition() {
        Level level = getBlockEntity().getLevel();
        if (level == null) {
            return Optional.empty();
        }
        Optional<ResourceLocation> shapeId = getMeta().flatMap(TrafficSignMeta::shapeId);
        return shapeId.flatMap(id -> level.registryAccess().registry(ModDatapackRegistries.TRAFFIC_SIGN_SHAPES).flatMap(registry -> registry.getOptional(id)));
    }

    @Override
    public Mesh getModel(BlockState state, RandomSource random, ModelContext context) {
        return getShapeDefinition()
                .<Mesh>map(def -> BasicMesh.fromLocation(def.modelId(), random))
                .orElseGet(() -> BasicMesh.fromLocation(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "block/sign/square"), random));
    }

    @Override
    public AttachmentArea requiredSpace() {
        return new AttachmentArea(1, 16, 16);
    }

    @Override
    public boolean requirePostPart(BlockGetter level, BlockPos pos, BlockState state, Direction.Axis rotationAxis, Direction direction) {
        return getShapeDefinition().map(m -> {
            Map<Direction.Axis, List<RelativeDirection>> directions = m.postParts();
            if (!directions.containsKey(rotationAxis)) {
                return false;
            }
            return RelativeDirection.toDirections(getProperties().getDirection(), directions.get(rotationAxis)).contains(direction);
        }).orElse(super.requirePostPart(level, pos, state, rotationAxis, direction));
    }



    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos) {
        VoxelShape shape = this.shape;
        if (shape == null) {
            TextureAssets.Handle<TrafficSignMeta> sign = this.sign;
            if (sign == null || !sign.isLoaded()) {
                return DEFAULT_SHAPE;
            }
            shape = getShapeDefinition()
                    .flatMap(TrafficSignShapeDefinition::voxelShape)
                    .map(def -> def.toVoxelShape(6, 7))
                    .orElse(DEFAULT_SHAPE);
            this.shape = shape;
        }
        return shape;
    }

    @Override
    public void renderAdditional(BERGraphics<?> graphics, float partialTick) {
        TextureCache.Handle tex = getClientTexture();

        if (tex == null || tex.state() != TextureCache.State.READY) {
            return;
        }

        double px = 1 / 16f;
        double rad = Math.toRadians(Math.abs(getRotation()));
        double z = getMeta().map(TrafficSignMeta::isNoShape).orElse(true) ? px * (Math.cos(rad) + Math.sin(rad)) : 2 * px;
        graphics.poseStack().pushPose();
        graphics.poseStack().scale(16, 16, 16);
        graphics.poseStack().translate(0.5f, 0.5f, 0.5f);
        graphics.poseStack().translate(-0.5d, -0.5d, z + 0.002d);
        RenderUtils.renderTexture(tex.location(), graphics, new Vector3f(0), 1, 1, 0, 0, 1, 1, properties.getDirection(), DLColor.WHITE, graphics.packedLight(), true);
        graphics.poseStack().popPose();

        if (getMeta().map(TrafficSignMeta::drawBackground).orElse(false)) {
            if (backTexture == null || backTexture.isClosed()) {
                backTexture = TextureCache.INSTANCE.acquire(new DefinedSpec(new TextureRef<>(ModRegistries.TRAFFIC_SIGN, textureId))
                        .then(s -> new MaskedSpec(s, new PlainSpec(BACKGROUND_TEXTURE)))
                        .then(MirroredSpec::new));
            }
            double bz = getMeta().map(TrafficSignMeta::isNoShape).orElse(true) ? px * (Math.cos(rad) + Math.sin(rad)) : 2 * px;
            graphics.poseStack().pushPose();
            graphics.poseStack().scale(16, 16, 16);
            graphics.poseStack().translate(0.5f, 0.5f, 0.5f);
            graphics.poseStack().mulPose(Axis.YP.rotationDegrees(180));
            graphics.poseStack().translate(-0.5d, -0.5d, -z - 0.002d);
            RenderUtils.renderTexture(backTexture.location(), graphics, new Vector3f(0), 1, 1, 0, 0, 1, 1, getProperties().getDirection().getOpposite(), DLColor.WHITE, graphics.packedLight(), true);
            graphics.poseStack().popPose();
        }




    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getItemInHand(hand);

        if (stack.getItem() instanceof PatternCatalogueItem item) {
            NamedTextureKey pattern = item instanceof CreativePatternCatalogueItem && CreativePatternCatalogueItem.shouldUseCustomPattern(stack)
                    ? CreativePatternCatalogueItem.getCustomImage(stack)
                    : PatternCatalogueItem.getSelectedPattern(stack);

            if (pattern != null) {
                if (level.isClientSide()) {
                    level.playSound(player, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.3F, 1.5f);
                } else {
                    setTextureId(pattern.textureKey());
                }

                if (state.getBlock() instanceof TrafficSignPostBlock block) {
                    block.updateBlockState(level, state, pos);
                }
                return InteractionResult.SUCCESS;
            }
        }

        return super.use(state, level, pos, player, hand, hit);
    }

    @Override
    public void onLoad(Level level, BlockPos pos) {
        acquireSign();
        if (level.isClientSide()) {
            getClientTexture();
        }
    }

    @Override
    public void onRemoved(Level level, BlockPos pos) {
        removed = true;
        releaseSign();
        if (level != null && level.isClientSide()) {
            releaseTextures();
        }
    }

    private void acquireSign() {
        Level level = getBlockEntity().getLevel();
        if (sign != null || removed || textureId == null || level == null) {
            return;
        }
        sign = TextureAssets.of(level).acquire(new TextureRef<>(ModRegistries.TRAFFIC_SIGN, textureId), handle -> {
            shape = null;
            if (level.isClientSide()) {
                updateModel();
            }
        });
    }

    private void releaseSign() {
        if (sign != null) {
            sign.close();
            sign = null;
        }
        shape = null;
    }

    public TextureCache.Handle getClientTexture() {
        if (textureId == null) {
            return null;
        }
        if (texture == null || texture.isClosed()) {
            texture = TextureCache.INSTANCE.acquire(new DefinedSpec(new TextureRef<>(ModRegistries.TRAFFIC_SIGN, textureId)), handle -> releaseBackTexture());
        }
        return texture;
    }

    private void releaseBackTexture() {
        if (backTexture != null) {
            backTexture.close();
            backTexture = null;
        }
    }

    private void releaseTextures() {
        releaseBackTexture();
        if (texture != null) {
            texture.close();
            texture = null;
        }
    }

    @Override
    protected CompoundTag saveAdditional() {
        CompoundTag nbt = super.saveAdditional();
        if (textureId != null) {
            nbt.put(NBT_TEXTURE, textureId.toNbt());
        }
        return nbt;
    }

    @Override
    protected void loadAdditional(CompoundTag nbt) {
        TextureId id = TextureId.fromNbt(nbt.getCompound(NBT_TEXTURE)).orElse(null);
        if (!Objects.equals(textureId, id)) {
            boolean inUse = sign != null;
            releaseSign();
            textureId = id;
            if (inUse) {
                acquireSign();
            }
        }
        super.loadAdditional(nbt);
    }
}
