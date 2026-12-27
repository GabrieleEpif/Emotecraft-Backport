// Adapted from Bendable Cuboids 2.0.1 for Yarn 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.mixin;

import com.zigythebird.bendable_cuboids.api.IMutableModel;
import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranim.animation.AvatarAnimManager;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityModel.class)
public abstract class PlayerModelMixin implements IMutableModel {
    @Unique private java.lang.ref.WeakReference<AvatarAnimManager> bc$manager;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("RETURN"))
    private void bc$capture(LivingEntity player, float limb, float speed, float time, float yaw, float pitch, CallbackInfo ci) {
        var manager = player instanceof IAnimatedAvatar animated ? animated.playerAnimLib$getAnimManager() : null;
        if (manager == null || !manager.isActive()) bc$manager = null;
        else if (bc$getAnimation() != manager) bc$manager = new java.lang.ref.WeakReference<>(manager);
    }

    @Override public AvatarAnimManager bc$getAnimation() { return bc$manager == null ? null : bc$manager.get(); }
}
