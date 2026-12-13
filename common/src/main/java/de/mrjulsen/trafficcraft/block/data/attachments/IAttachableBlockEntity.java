package de.mrjulsen.trafficcraft.block.data.attachments;

import de.mrjulsen.mcdragonlib.util.math.MathUtils;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.Map;
import java.util.Optional;

public interface IAttachableBlockEntity {

    Map<Direction, IPostAttachment<?>> getAttachments();

    default Optional<IPostAttachment<?>> getAttachment(Direction direction) {
        if (!getAttachments().containsKey(direction)) {
            return Optional.empty();
        }
        return Optional.ofNullable(getAttachments().get(direction));
    }

    static Quaternionf getAttachmentRotation(IPostAttachment<?> attachment, Direction.Axis postAxis) {
        Direction realDirection = attachment.getProperties().getDirection().getAxis() == Direction.Axis.Z ? attachment.getProperties().getDirection().getOpposite() : attachment.getProperties().getDirection();

        Quaternionf extraRot = new Quaternionf();
        if (attachment.getProperties().getDirection().getAxis() != postAxis) {
            switch (postAxis) {
                case X, Z -> extraRot.rotateX((float) Math.toRadians(attachment.getRotation()));
                default -> extraRot.rotateY((float) Math.toRadians(attachment.getRotation()));
            }
        }

        Quaternionf yRot = new Quaternionf();
        yRot.rotateY((float) Math.toRadians(realDirection.toYRot()));
        yRot.mul(extraRot);
        return yRot;
    }


    default boolean checkRotation(Direction.Axis axis, IPostAttachment<?> attachment, float rot) {
        if (!allowRotation(axis, attachment, rot)) {
            return true;
        }

        for (IPostAttachment<?> att : getAttachments().values()) {
            if (att == attachment) continue;
            if (checkOverlap(axis, att, att.getRotation(), attachment, rot)) {
                return true;
            }
        }
        return false;
    }

    /*
    default boolean checkOverlap(IPostAttachment<?> attachmentA, float rotA, IPostAttachment<?> attachmentB, float rotB) {
        double yawA = -attachmentA.getProperties().getDirection().toYRot() + rotA;
        double yawB = -attachmentB.getProperties().getDirection().toYRot() + rotB;

        IPostAttachment.AttachmentArea pA = attachmentA.requiredSpace();
        double a = Math.toDegrees(Math.atan(pA.width() / 2D / pA.offset()));

        IPostAttachment.AttachmentArea pB = attachmentB.requiredSpace();
        double b = Math.toDegrees(Math.atan(pB.width() / 2D / pB.offset()));

        double delta = ((yawA - yawB + 180 + 360) % 360) - 180;
        return Math.abs(delta) < a + b;
    }

     */
    default boolean checkOverlap(Direction.Axis axis, IPostAttachment<?> attachmentA, float rotA, IPostAttachment<?> attachmentB, float rotB) {
        Vec3 facingA = attachmentA.getFacingVector(axis, rotA);
        Vec3 facingB = attachmentB.getFacingVector(axis, rotB);
        double delta = Math.toDegrees(Math.acos(MathUtils.clamp(facingA.dot(facingB), -1, 1)));
        return delta < attachmentA.requiredSpace().halfAngle(axis) + attachmentB.requiredSpace().halfAngle(axis);
    }

    default boolean allowRotation(Direction.Axis rotAxis, IPostAttachment<?> attachment, float rotDeg) {
        return true;
    }

}
