// Modified for the unofficial backport by Vorian, 2026-12-22.
package com.zigythebird.playeranim.mixin;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.animation.AvatarAnimManager;
import com.zigythebird.playeranim.api.Joint;
import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = BipedEntityModel.class, priority = 2001)
public abstract class BipedMixin {
    @Shadow @Final public ModelPart head, hat, body, rightArm, leftArm, rightLeg, leftLeg;
    @Unique private ModelPart[] pal$parts;
    @Unique private PlayerAnimBone[] pal$bones;
    @Unique private boolean pal$posed;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void pal$reset(LivingEntity player, float limb, float speed, float time, float yaw, float pitch, CallbackInfo ci) {
        if (!pal$posed) return;
        for (ModelPart part : pal$parts) {
            part.resetTransform();
            part.xScale = part.yScale = part.zScale = 1;
            if ((Object) part instanceof Joint joint) joint.pal$pose(0, false);
        }
        pal$posed = false;
    }

    // PlayerEntityModel copies the base parts to the second skin layer immediately afterwards.
    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void pal$pose(LivingEntity player, float limb, float speed, float time, float yaw, float pitch, CallbackInfo ci) {
        if (!(player instanceof IAnimatedAvatar animated)) return;
        AvatarAnimManager manager = animated.playerAnimLib$getAnimManager();
        if (!manager.isActive()) return;
        if (pal$parts == null) {
            pal$parts = new ModelPart[]{body, head, rightArm, leftArm, rightLeg, leftLeg};
            pal$bones = new PlayerAnimBone[]{new PlayerAnimBone("torso"), new PlayerAnimBone("head"),
                    new PlayerAnimBone("right_arm"), new PlayerAnimBone("left_arm"),
                    new PlayerAnimBone("right_leg"), new PlayerAnimBone("left_leg")};
        }
        for (int i = 0; i < pal$parts.length; i++) {
            ModelPart part = pal$parts[i];
            PlayerAnimBone bone = manager.get3DTransform(RenderUtil.copyVanillaPart(part, pal$bones[i]));
            if (!RenderUtil.finite(bone)) {
                if ((Object) part instanceof Joint joint) joint.pal$pose(0, false);
                continue;
            }
            RenderUtil.translatePartToBone(part, bone, part.getDefaultTransform());
            if ((Object) part instanceof Joint joint) {
                joint.pal$pose(i == 1 ? 0 : bone.getBend(), i == 0);
            }
        }
        hat.copyTransform(head);
        pal$posed = true;
    }
}
