package de.mrjulsen.trafficcraft.block.data.attachments;

import com.mojang.math.Axis;
import de.mrjulsen.mcdragonlib.DragonLib;
import de.mrjulsen.mcdragonlib.block.DLSyncedBlockEntity;
import de.mrjulsen.mcdragonlib.client.ber.BERGraphics;
import de.mrjulsen.mcdragonlib.client.model.ModelContext;
import de.mrjulsen.mcdragonlib.client.model.mesh.BasicMesh;
import de.mrjulsen.mcdragonlib.client.model.mesh.Mesh;
import de.mrjulsen.mcdragonlib.client.util.RenderUtils;
import de.mrjulsen.mcdragonlib.util.DLColor;
import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.block.entity.PostBlockEntity;
import de.mrjulsen.trafficcraft.data.NamedTextureKey;
import de.mrjulsen.trafficcraft.data.texture.Registries;
import de.mrjulsen.trafficcraft.data.texture.ResourceId;
import de.mrjulsen.trafficcraft.data.texture.ResourceKey;
import de.mrjulsen.trafficcraft.data.texture.TextureDefinition;
import de.mrjulsen.trafficcraft.data.texture.client.TextureCache;
import de.mrjulsen.trafficcraft.data.texture.client.spec.DefinedSpec;
import de.mrjulsen.trafficcraft.data.texture.client.spec.MaskedSpec;
import de.mrjulsen.trafficcraft.data.texture.client.spec.PlainSpec;
import de.mrjulsen.trafficcraft.item.CreativePatternCatalogueItem;
import de.mrjulsen.trafficcraft.item.PatternCatalogueItem;
import de.mrjulsen.trafficcraft.registry.ModRegistries;
import de.mrjulsen.trafficcraft.registry.builtin.PostAttachmentRegistry;
import de.mrjulsen.trafficcraft.util.Utils;
import de.mrjulsen.trafficcraft.z.DatapackRegistries;
import de.mrjulsen.trafficcraft.z.TrafficSignDefinition;
import de.mrjulsen.trafficcraft.z.TrafficSignShapeDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Vector3f;

import java.util.Optional;

public class TrafficSignPostAttachment extends AbstractPostAttachment<TrafficSignPostAttachment> {

    private static final String NBT_TEXTURE = "SignTexture";

    private static final VoxelShape SHAPE = Block.box(0, 0, 6, 16, 16, 7);

    private volatile ResourceId textureKey;
    private volatile TextureCache.TextureInstance texture;
    private TextureCache.TextureInstance backTexture;

    public TrafficSignPostAttachment(PostAttachmentRegistry.PostAttachmentContext<?> context) {
        super(context);
    }

    @Override
    public PostAttachmentRegistry.PostAttachmentRegistryObject<TrafficSignPostAttachment> getRegistryType() {
        return ModRegistries.TRAFFIC_SIGN_POST_ATTACHMENT;
    }

    @Override
    public Mesh getModel(BlockState state, RandomSource random, ModelContext context) {
        return getMetadata().flatMap(TrafficSignDefinition::shapeId).map(m -> {
            Registry<TrafficSignShapeDefinition> shapeRegistry = Minecraft.getInstance().level.registryAccess().registryOrThrow(DatapackRegistries.TRAFFIC_SIGN_SHAPES);
            TrafficSignShapeDefinition def = shapeRegistry.get(m);
            return def == null ? null : BasicMesh.fromLocation(def.modelId(), random);
            //return new BasicMesh();
        }).orElseGet(BasicMesh::new);
    }

    private Optional<TrafficSignDefinition> getMetadata() {
        ResourceId key = textureKey;
        if (key == null) {
            return Optional.empty();
        }
        return TextureDefinition.meta(DragonLib.getCurrentServer().get().overworld().getLevel(), new ResourceKey<>(Registries.TRAFFIC_SIGN, key));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos) {
        return getMetadata().flatMap(TrafficSignDefinition::shapeId).map(m -> {
            Registry<TrafficSignShapeDefinition> shapeRegistry = DragonLib.getCurrentServer().get().overworld().getLevel().registryAccess().registryOrThrow(DatapackRegistries.TRAFFIC_SIGN_SHAPES);
            TrafficSignShapeDefinition def = shapeRegistry.get(m);
            return def == null ? null : def.voxelShape().map(x -> x.toVoxelShape(6.5d, 7)).orElse(null);
        }).orElse(SHAPE);
    }

    @Override
    public void renderAdditional(BERGraphics<?> graphics, float partialTick) {
        TextureCache.TextureInstance tex = getClientTexture();

        if (tex == null || tex.state() != TextureCache.State.READY) {
            return;
        }

        double p = 1 / 16f;
        double z = 1.5d * p;//this.voxelShape == TrafficSignShape.MISC ? p : 1.5d * p;
        graphics.poseStack().pushPose();
        graphics.poseStack().scale(16, 16, 16);
        graphics.poseStack().translate(0.5f, 0.5f, 0.5f);
        graphics.poseStack().translate(-0.5d, -0.5d, z + 0.002d);
        RenderUtils.renderTexture(tex.location(), graphics, new Vector3f(0), 1, 1, 0, 0, 1, 1, getDirection(), DLColor.WHITE, graphics.packedLight(), true);
        graphics.poseStack().popPose();

        if (getMetadata().map(TrafficSignDefinition::drawBackground).orElse(false)) {
            if (backTexture == null || backTexture.isClosed()) {
                backTexture = TextureCache.INSTANCE.acquire(new MaskedSpec(new DefinedSpec(new ResourceKey<>(Registries.TRAFFIC_SIGN, textureKey)), new PlainSpec(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "block/sign/blank"))));
            }
            double bz = 9.0d * p - 0.5d;
            graphics.poseStack().pushPose();
            graphics.poseStack().scale(16, 16, 16);
            graphics.poseStack().translate(0.5f, 0.5f, 0.5f);
            graphics.poseStack().mulPose(Axis.YP.rotationDegrees(180));
            graphics.poseStack().translate(-0.5d, -0.5d, -(p * 2) + bz - 0.002d);
            RenderUtils.renderTexture(backTexture.location(), graphics, new Vector3f(0), 1, 1, 0, 0, 1, 1, getDirection().getOpposite(), DLColor.WHITE, graphics.packedLight(), true);
            graphics.poseStack().popPose();
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack stack = player.getInventory().getSelected();
        Item item = stack.getItem();

        if (item instanceof PatternCatalogueItem) {
            NamedTextureKey pattern = item instanceof CreativePatternCatalogueItem && CreativePatternCatalogueItem.shouldUseCustomPattern(stack)
                    ? CreativePatternCatalogueItem.getCustomImage(stack)
                    : PatternCatalogueItem.getSelectedPattern(stack);

            if (pattern != null) {
                if (level.isClientSide()) {
                    level.playSound(player, pos, SoundEvents.SLIME_BLOCK_PLACE, SoundSource.BLOCKS, 0.3F, 1.5f);
                } else {
                    setTextureKey(pattern.textureKey());
                }
                return InteractionResult.SUCCESS;
            }
        }

        return super.use(state, level, pos, player, hand, hit);
    }

    @Override
    public void onLoad(Level level, BlockPos pos) {
        if (level.isClientSide()) {
            getClientTexture();
        }
    }

    @Override
    public void onRemoved(Level level, BlockPos pos) {
        if (level != null && level.isClientSide()) {
            releaseTextures();
        }
    }

    public ResourceId getTextureKey() {
        return textureKey;
    }

    public TextureCache.TextureInstance getClientTexture() {
        if (textureKey == null) {
            return null;
        }
        if (texture == null || texture.isClosed()) {
            texture = TextureCache.INSTANCE.acquire(new DefinedSpec(new ResourceKey<>(Registries.TRAFFIC_SIGN, textureKey)), tex -> {
                releaseBackTexture();
                updateModel();
            });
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

    public void setTextureKey(ResourceId key) {
        this.textureKey = key;
        Utils.doIfType(getBlockEntity(), PostBlockEntity.class, DLSyncedBlockEntity::notifyUpdate);
    }

    @Override
    protected CompoundTag saveAdditional() {
        CompoundTag nbt = super.saveAdditional();
        if (textureKey != null) {
            nbt.put(NBT_TEXTURE, textureKey.toNbt());
        }
        return nbt;
    }

    @Override
    protected void loadAdditional(CompoundTag nbt) {
        this.textureKey = ResourceId.fromNbt(nbt.getCompound(NBT_TEXTURE)).orElse(null);
        super.loadAdditional(nbt);
    }
}
