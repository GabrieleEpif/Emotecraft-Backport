// Adapted for Fabric 1.19.2 by Vorian, 2026-12-22. PAL 1.1.13 (MIT).
package com.zigythebird.playeranim.animation.layered.modifier;

import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranimcore.animation.layered.modifier.MirrorModifier;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Arm;
import org.jetbrains.annotations.NotNull;

/**
 * PAL 1.1.13 bypasses the transform for the local left-handed player.
 * Preserve the executable upstream condition, even though its Javadoc suggests the opposite.
 */
public class MirrorIfLeftHandModifier extends MirrorModifier {
    @Override
    public PlayerAnimBone get3DTransform(@NotNull PlayerAnimBone bone) {
        if (getController() instanceof PlayerAnimationController controller) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (controller.getAvatar() == client.player && client.options.getMainArm().getValue() == Arm.LEFT) {
                return bone;
            }
        }
        return super.get3DTransform(bone);
    }
}
