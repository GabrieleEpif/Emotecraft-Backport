// Modified for the unofficial backport by Vorian, 2026-12-22.
package com.zigythebird.playeranim.api;

/** Implemented by the optional bend renderer on ModelPart. Angles in radians. */
public interface Joint {
    default void pal$pose(float bend, boolean torso) {
        pal$pose(bend, torso, -1);
    }
    void pal$pose(float bend, boolean torso, int pivot);
    float pal$bend();
}
