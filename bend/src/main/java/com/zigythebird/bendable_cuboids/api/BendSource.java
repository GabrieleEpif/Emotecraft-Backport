package com.zigythebird.bendable_cuboids.api;

import com.zigythebird.bendable_cuboids.impl.BendableCuboid;

public interface BendSource {
    BendableCuboid bc$mesh(boolean torso, int pivot);
    BendableCuboid bc$mesh(net.minecraft.util.math.Direction direction, int pivot);
}
