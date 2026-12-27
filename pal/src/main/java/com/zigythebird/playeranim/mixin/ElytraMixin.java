// Adapted from PAL ElytraLayerMixin by Vorian, 2026-12-22.
package com.zigythebird.playeranim.mixin;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ElytraFeatureRenderer.class)
public abstract class ElytraMixin {
    @Unique private final PlayerAnimBone pal$wings = new PlayerAnimBone("elytra");
    @Unique private final PlayerAnimBone pal$cape = new PlayerAnimBone("cape");

    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(DDD)V", shift = At.Shift.BEFORE))
    private void pal$wings(MatrixStack stack, VertexConsumerProvider consumers, int light, LivingEntity entity,
                           float limb, float speed, float delta, float age, float yaw, float pitch, CallbackInfo ci) {
        if (!(entity instanceof IAnimatedAvatar animated)) return;
        var manager = animated.playerAnimLib$getAnimManager();
        if (!manager.isActive()) return;
        pal$wings.setToInitialPose();
        pal$cape.setToInitialPose();
        var bone = manager.get3DTransform(pal$wings).applyOtherBone(manager.get3DTransform(pal$cape));
        if (!RenderUtil.finite(bone)) return;
        bone.setPosY(-bone.getPosY());
        if (((ElytraFeatureRenderer<?, ?>)(Object)this).getContextModel() instanceof BipedEntityModel<?> biped)
            biped.body.rotate(stack);
        // The vanilla 1.19.2 layer supplies its own +2 pixel offset immediately after this hook.
        stack.translate(0, 0, .125);
        RenderUtil.translateMatrixToBone(stack, bone);
        stack.translate(0, 0, -.125);
    }
}
