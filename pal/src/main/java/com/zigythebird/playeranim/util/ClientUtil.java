// Adapted for Fabric 1.19.2 by Vorian, 2026-12-26.
package com.zigythebird.playeranim.util;

import com.zigythebird.playeranim.accessors.IAnimatedAvatar;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.LivingEntity;
import net.minecraft.world.World;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

/** Client-only queries, including the fully transitioned model pass from PAL 1.1.13. */
public final class ClientUtil {
    private ClientUtil() {}

    public static @Nullable ClientPlayerEntity getClientPlayer() {
        return MinecraftClient.getInstance().player;
    }

    public static @Nullable World getLevel() {
        return MinecraftClient.getInstance().world;
    }

    @ApiStatus.Internal
    public static boolean shouldBeFirstPersonPass() {
        return shouldBeFirstPersonPass(MinecraftClient.getInstance().gameRenderer.getCamera());
    }

    @ApiStatus.Internal
    public static boolean shouldBeFirstPersonPass(Camera camera) {
        var entity = camera.getFocusedEntity();
        if (camera.isThirdPerson() || !(entity instanceof IAnimatedAvatar animated)
                || (entity instanceof LivingEntity living && living.isSleeping())) return false;
        var manager = animated.playerAnimLib$getAnimManager();
        return manager.isActive() && manager.getFirstPersonMode() == FirstPersonMode.THIRD_PERSON_MODEL
                && manager.getFirstPersonTransitionProgress() == 1;
    }
}
