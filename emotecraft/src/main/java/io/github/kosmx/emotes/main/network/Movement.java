package io.github.kosmx.emotes.main.network;

import net.minecraft.entity.EntityPose;

/** The same distance rule applies before user input and while playing. */
final class Movement {
    static boolean within(double dx, double y, double previousY, double dz, float limit, float yRatio) {
        // Match the order of lerp and distanceTo in EmoteHolder.canRunEmote.
        double vertical = y - (previousY + yRatio * (y - previousY));
        return !(Math.sqrt(dx*dx + vertical*vertical + dz*dz) > limit);
    }

    static boolean shouldStop(EntityPose pose, boolean checkPose, boolean forced, boolean withinLimit) {
        if (forced) return false;
        if (!withinLimit) return true;
        return checkPose && switch (pose) {
            case CROUCHING, DYING, SWIMMING, FALL_FLYING, SLEEPING -> true;
            default -> false;
        };
    }
}
