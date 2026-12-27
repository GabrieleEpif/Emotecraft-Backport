// Adapted from Bendable Cuboids 2.0.1 for Yarn 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.mixin;

import com.zigythebird.bendable_cuboids.api.*;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.model.*;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.*;
import java.util.*;

@Mixin(ModelCuboidData.class)
public abstract class CubeDefinitionMixin implements ICubeDefinition {
    @Shadow public abstract ModelPart.Cuboid createCuboid(int width, int height);

    @Override public BendableCuboid bakeBendableCuboid(int width, int height, Direction direction, int pivot) {
        return ((BendSource) createCuboid(width, height)).bc$mesh(direction, pivot);
    }
}
