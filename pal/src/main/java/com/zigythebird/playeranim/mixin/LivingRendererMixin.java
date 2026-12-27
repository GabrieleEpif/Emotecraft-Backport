package com.zigythebird.playeranim.mixin;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.util.RenderUtil;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingRendererMixin {
    @Unique private final PlayerAnimBone pal$root = new PlayerAnimBone("body");

    @Inject(method = "render(Lnet/minecraft/entity/LivingEntity;FFLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/entity/LivingEntityRenderer;scale(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/util/math/MatrixStack;F)V"))
    private void pal$body(LivingEntity player, float yaw, float delta, MatrixStack matrices, VertexConsumerProvider consumers, int light, CallbackInfo ci) {
        if (!(player instanceof IAnimatedAvatar animated)) return;
        var manager = animated.playerAnimLib$getAnimManager();
        if (!manager.isActive()) return;
        manager.setTickDelta(delta);
        manager.handleAnimations(delta, false, false);
        pal$root.setToInitialPose();
        PlayerAnimBone body = manager.get3DTransform(pal$root);
        if (!RenderUtil.finite(body)) return;
        matrices.scale(-1, -1, 1);
        matrices.translate(-body.getPosX()/16, body.getPosY()/16 + 0.75, body.getPosZ()/16);
        RenderUtil.rotateZYX(matrices, body.getRotZ(), -body.getRotY(), -body.getRotX());
        matrices.scale(body.getScaleX(), body.getScaleY(), body.getScaleZ());
        matrices.translate(0, -0.75, 0);
        matrices.scale(-1, -1, 1);
    }
}
