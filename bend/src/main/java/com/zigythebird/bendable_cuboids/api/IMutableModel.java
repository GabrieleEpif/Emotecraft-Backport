// Adapted from Bendable Cuboids 2.0.1 for Yarn 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.api;

import com.zigythebird.playeranim.animation.AvatarAnimManager;
import org.jetbrains.annotations.ApiStatus;
import org.jetbrains.annotations.Nullable;

@ApiStatus.Internal
public interface IMutableModel {
    @Nullable
    AvatarAnimManager bc$getAnimation();
}
