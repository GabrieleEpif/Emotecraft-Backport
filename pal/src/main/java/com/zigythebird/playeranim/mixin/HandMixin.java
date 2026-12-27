package com.zigythebird.playeranim.mixin;

import com.zigythebird.playeranim.api.Joint;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.Vec3f;
import org.spongepowered.asm.mixin.*;
import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class HandMixin {
    @Shadow @Final private ModelPart cloak;
    @Unique private final PlayerAnimBone pal$cape = new PlayerAnimBone("cape");
    @Unique private final PlayerAnimBone pal$torso = new PlayerAnimBone("torso");
    @Unique private boolean pal$changed;
    @Unique private boolean pal$animatedGrip;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void pal$resetCape(LivingEntity player, float limb, float speed, float time, float yaw, float pitch, CallbackInfo ci) {
        pal$animatedGrip = false;
        if (!pal$changed) return;
        cloak.resetTransform();
        cloak.xScale = cloak.yScale = cloak.zScale = 1;
        if ((Object) cloak instanceof Joint joint) joint.pal$pose(0, false);
        pal$changed = false;
    }

    // In 1.19.2 vanilla cape motion is outside the part, on the feature's matrix stack.
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void pal$capePose(LivingEntity player, float limb, float speed, float time, float yaw, float pitch, CallbackInfo ci) {
        if (!(player instanceof IAnimatedAvatar animated)) return;
        var manager = animated.playerAnimLib$getAnimManager();
        if (!manager.isActive()) return;
        pal$animatedGrip = true;
        pal$cape.setToInitialPose();
        var bone = manager.get3DTransform(pal$cape);
        if (!RenderUtil.finite(bone)) return;
        cloak.pivotX -= bone.getPosX();
        cloak.pivotY -= bone.getPosY();
        cloak.pivotZ -= bone.getPosZ();
        cloak.pitch -= bone.getRotX();
        cloak.yaw -= bone.getRotY();
        cloak.roll += bone.getRotZ();
        cloak.xScale = bone.getScaleX();
        cloak.yScale = bone.getScaleY();
        cloak.zScale = bone.getScaleZ();
        if ((Object) cloak instanceof Joint joint) {
            float bend = bone.getBend();
            if (Math.abs(bend) > .0001f) {
                pal$torso.setToInitialPose();
                float torso = manager.get3DTransform(pal$torso).getBend();
                if (Float.isFinite(torso) && torso < 0) bend += torso;
            }
            // Upstream BC puts the cape hinge six model pixels from the top.
            joint.pal$pose(bend, false, 6);
        }
        pal$changed = true;
    }

    // PAL 1.1.13 PlayerModelMixin moves the grip instead of scaling the item
    // with the arm. Keep vanilla's slim-arm offset and the independent item bone.
    @WrapWithCondition(method = "setArmAngle", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/model/ModelPart;rotate(Lnet/minecraft/client/util/math/MatrixStack;)V"),
            require = 2)
    private boolean pal$grip(ModelPart arm, MatrixStack matrices) {
        if (!pal$animatedGrip || (arm.xScale == 1 && arm.yScale == 1 && arm.zScale == 1)) return true;
        matrices.translate(arm.pivotX/16f, arm.pivotY/16f, arm.pivotZ/16f);
        RenderUtil.rotateZYX(matrices, arm.roll, arm.yaw, arm.pitch);
        matrices.translate(0, (arm.yScale - 1) * 0.609375, (arm.zScale - 1) * 0.0625);
        return false;
    }

    @Inject(method = "setArmAngle", at = @At("RETURN"))
    private void pal$elbow(Arm arm, MatrixStack matrices, CallbackInfo ci) {
        PlayerEntityModel<?> model = (PlayerEntityModel<?>) (Object) this;
        ModelPart part = arm == Arm.LEFT ? model.leftArm : model.rightArm;
        if ((Object) part instanceof Joint joint && joint.pal$bend() != 0) {
            matrices.translate(0, .25, 0);
            matrices.multiply(Vec3f.POSITIVE_X.getRadialQuaternion(joint.pal$bend()));
            matrices.translate(0, -.25, 0);
        }
    }
}
