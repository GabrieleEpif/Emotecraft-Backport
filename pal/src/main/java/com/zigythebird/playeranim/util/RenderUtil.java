// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
package com.zigythebird.playeranim.util;

import net.minecraft.client.util.math.MatrixStack;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelTransform;

/**
 * Helper class for various methods and functions useful while rendering
 */
public final class RenderUtil {
    public static boolean finite(PlayerAnimBone bone) {
        return Float.isFinite(bone.getPosX()) && Float.isFinite(bone.getPosY()) && Float.isFinite(bone.getPosZ())
                && Float.isFinite(bone.getRotX()) && Float.isFinite(bone.getRotY()) && Float.isFinite(bone.getRotZ())
                && Float.isFinite(bone.getScaleX()) && Float.isFinite(bone.getScaleY()) && Float.isFinite(bone.getScaleZ())
                && Float.isFinite(bone.getBend());
    }

	public static void rotateMatrixAroundBone(MatrixStack poseStack, PlayerAnimBone bone) {
		rotateZYX(poseStack, bone.getRotZ(), bone.getRotY(), bone.getRotX());
	}

	/**
	 * Here we do nothing with rotation because it is unnecessary.
	 */
	public static void translatePartToCape(ModelPart part, PlayerAnimBone bone, ModelTransform initialPose) {
		part.pivotX = bone.getPosX() + initialPose.pivotX;
		part.pivotY = -(bone.getPosY() + initialPose.pivotY);
		part.pivotZ = bone.getPosZ() + initialPose.pivotZ;

		part.pitch = bone.getRotX();
		part.yaw = bone.getRotY();
		part.roll = bone.getRotZ();

		part.xScale = bone.getScaleX();
		part.yScale = bone.getScaleY();
		part.zScale = bone.getScaleZ();
	}

    /**
     * Initial pose only applied to yRot and position because that's all that's needed for vanilla parts.
     */
    public static void translatePartToBone(ModelPart part, PlayerAnimBone bone, ModelTransform initialPose) {
        part.pivotX = bone.getPosX() + initialPose.pivotX;
        part.pivotY = -bone.getPosY() + initialPose.pivotY;
        part.pivotZ = bone.getPosZ() + initialPose.pivotZ;

        part.pitch = bone.getRotX();
        part.yaw = bone.getRotY() + initialPose.yaw;
        part.roll = bone.getRotZ();

        part.xScale = bone.getScaleX();
        part.yScale = bone.getScaleY();
        part.zScale = bone.getScaleZ();
    }

	public static void translateMatrixToBone(MatrixStack poseStack, PlayerAnimBone bone) {
		poseStack.translate(bone.getPosX() / 16, bone.getPosY() / 16, bone.getPosZ() / 16);
		RenderUtil.rotateMatrixAroundBone(poseStack, bone);
		poseStack.scale(bone.getScaleX(), bone.getScaleY(), bone.getScaleZ());
	}

	public static PlayerAnimBone copyVanillaPart(ModelPart part, PlayerAnimBone bone) {
		ModelTransform initialPose = part.getDefaultTransform();

		bone.setPosX(part.pivotX - initialPose.pivotX);
		bone.setPosY(-(part.pivotY - initialPose.pivotY));
		bone.setPosZ(part.pivotZ - initialPose.pivotZ);

		bone.setRotX(part.pitch);
		bone.setRotY(part.yaw);
		bone.setRotZ(part.roll);

		bone.setScaleX(part.xScale);
		bone.setScaleY(part.yScale);
		bone.setScaleZ(part.zScale);

		bone.setBend(0);

        return bone;
    }

	public static void rotateZYX(MatrixStack matrices, float z, float y, float x) {
        if (z != 0) matrices.multiply(net.minecraft.util.math.Vec3f.POSITIVE_Z.getRadialQuaternion(z));
        if (y != 0) matrices.multiply(net.minecraft.util.math.Vec3f.POSITIVE_Y.getRadialQuaternion(y));
        if (x != 0) matrices.multiply(net.minecraft.util.math.Vec3f.POSITIVE_X.getRadialQuaternion(x));
    }
}
