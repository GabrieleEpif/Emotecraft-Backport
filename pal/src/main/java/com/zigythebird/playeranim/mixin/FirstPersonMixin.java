package com.zigythebird.playeranim.mixin;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.util.FirstPersonHands;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class FirstPersonMixin {
    @Unique private FirstPersonHands pal$slim, pal$wide;
    @Shadow private float equipProgressMainHand;
    @Shadow private float equipProgressOffHand;

    // PAL lowers both vanilla hands as the animated model enters the view.
    @Inject(method = "updateHeldItems", at = @At("TAIL"))
    private void pal$lowerHands(CallbackInfo ci) {
        if (!(MinecraftClient.getInstance().player instanceof IAnimatedAvatar animated)) return;
        var manager = animated.playerAnimLib$getAnimManager();
        if (manager.getFirstPersonMode() == FirstPersonMode.THIRD_PERSON_MODEL) {
            float scale = 1 - 0.6f * manager.getFirstPersonTransitionProgress();
            equipProgressMainHand *= scale;
            equipProgressOffHand *= scale;
        }
    }

    @Inject(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
            at = @At("HEAD"), cancellable = true)
    private void pal$hands(float delta, MatrixStack matrices, VertexConsumerProvider.Immediate consumers,
                           ClientPlayerEntity player, int light, CallbackInfo ci) {
        if (!(player instanceof IAnimatedAvatar animated)) return;
        var manager = animated.playerAnimLib$getAnimManager();
        if (!manager.isActive() || manager.getFirstPersonMode() != FirstPersonMode.THIRD_PERSON_MODEL) return;
        boolean slim = "slim".equals(player.getModel());
        var renderer = (HeldItemRenderer)(Object)this;
        if (slim && pal$slim == null) pal$slim = new FirstPersonHands(renderer, true);
        if (!slim && pal$wide == null) pal$wide = new FirstPersonHands(renderer, false);
        (slim ? pal$slim : pal$wide).draw(player, manager, delta, matrices, consumers, light);
        // Until the transition completes vanilla still draws its retreating hands.
        if (manager.getFirstPersonTransitionProgress() >= 1) {
            consumers.draw();
            ci.cancel();
        }
    }
}
