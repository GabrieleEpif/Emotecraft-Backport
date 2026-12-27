// Adapted from Bendable Cuboids 2.0.1 for Yarn 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.api;

import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import net.minecraft.util.math.Direction;

public interface ICubeDefinition {
    BendableCuboid bakeBendableCuboid(int texWidth, int texHeight, Direction direction, int pivot);
}
