// Adapted from PAL 1.1.13 CapeLayerMixin by Vorian, 2026-12-22.
package com.zigythebird.playeranim.mixin;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.CapeFeatureRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CapeFeatureRenderer.class)
public abstract class CapeMixin {
    // Vanilla 1.19.2 applies the cape offset and flutter to this stack, before drawing the part.
    @Inject(method = "render(Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;ILnet/minecraft/client/network/AbstractClientPlayerEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;push()V", shift = At.Shift.AFTER))
    private void pal$attach(MatrixStack stack, VertexConsumerProvider consumers, int light,
                            AbstractClientPlayerEntity player, float limb, float speed, float delta, float age,
                            float yaw, float pitch, CallbackInfo ci) {
        if (player instanceof IAnimatedAvatar animated && animated.playerAnimLib$getAnimManager().isActive()) {
            PlayerEntityModel<?> model = ((CapeFeatureRenderer)(Object)this).getContextModel();
            model.body.rotate(stack);
        }
    }
}
