package de.mrjulsen.trafficcraft.client.ber;

import com.mojang.math.Axis;
import de.mrjulsen.mcdragonlib.DragonLib;
import de.mrjulsen.mcdragonlib.client.ber.BERGraphics;
import de.mrjulsen.mcdragonlib.client.ber.SafeBlockEntityRenderer;
import de.mrjulsen.mcdragonlib.client.util.RenderUtils;
import de.mrjulsen.mcdragonlib.util.DLColor;
import de.mrjulsen.mcdragonlib.util.math.Point;
import de.mrjulsen.trafficcraft.block.TrafficSignPostBlock;
import de.mrjulsen.trafficcraft.block.data.attachments.IAttachableBlockEntity;
import de.mrjulsen.trafficcraft.block.data.attachments.IPostAttachment;
import de.mrjulsen.trafficcraft.block.entity.PostBlockEntity;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.joml.Vector3f;

import java.util.Map;

public class PostBlockEntityRenderer extends SafeBlockEntityRenderer<PostBlockEntity> {

    public PostBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(BERGraphics<PostBlockEntity> graphics, float partialTick) {
        if (graphics.blockEntity() == null || graphics.blockEntity().isRemoved()) {
            return;
        }

        if (!(graphics.blockEntity().getBlockState().getBlock() instanceof TrafficSignPostBlock)) {
            return;
        }

        for (Map.Entry<Direction, IPostAttachment<?>> attachment : graphics.blockEntity().getAttachments().entrySet()) {

            /*
            graphics.poseStack().pushPose();
            graphics.poseStack().translate(0.5f, 0.5f, 0.5f);
            double yawA = attachment.getValue().getProperties().getDirection().toYRot();
            float yaw = (float)(yawA - attachment.getValue().getRotation());
            Vector3f dir = new Vector3f(0, 0, 1).rotateY((float)Math.toRadians(-yaw)).normalize();
            IPostAttachment.AttachmentArea pA = attachment.getValue().requiredSpace();
            double a = Math.toDegrees(Math.atan(pA.width() / 2 / pA.offset()));
            Vector3f dirA = new Vector3f(0, 0, 1).rotateY((float)Math.toRadians(-(yaw + a))).normalize();
            Vector3f dirB = new Vector3f(0, 0, 1).rotateY((float)Math.toRadians(-(yaw - a))).normalize();
            RenderUtils.drawDebugLine(graphics, new Vector3f(0.0f), dir, DLColor.GREEN);
            RenderUtils.drawDebugLine(graphics, new Vector3f(0.0f), dirA, DLColor.BLUE);
            RenderUtils.drawDebugLine(graphics, new Vector3f(0.0f), dirB, DLColor.BLUE);
            graphics.poseStack().popPose();
             */

            graphics.poseStack().pushPose();
            graphics.poseStack().translate(0.5f, 0.5, 0.5f);
            graphics.poseStack().mulPose(IAttachableBlockEntity.getAttachmentRotation(attachment.getValue(), graphics.blockEntity().getBlockState().getValue(TrafficSignPostBlock.AXIS)));
            graphics.poseStack().mulPose(Axis.YP.rotationDegrees(180));
            graphics.poseStack().translate(-0.5f, 0.5f, -0.5f);
            graphics.poseStack().scale(DragonLib.BLOCK_PIXEL, -DragonLib.BLOCK_PIXEL, DragonLib.BLOCK_PIXEL);
            graphics.poseStack().pushPose();
            attachment.getValue().renderAdditional(graphics, partialTick);
            graphics.poseStack().popPose();
            graphics.poseStack().popPose();
        }
    }

    @Override
    public int getViewDistance() {
        return super.getViewDistance() * 2;
    }
}
