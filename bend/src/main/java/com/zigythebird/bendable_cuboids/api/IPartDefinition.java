// Adapted from Bendable Cuboids 2.0.1 for Yarn 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.api;

import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.Direction;

import java.util.Map;
import java.util.Set;

public interface IPartDefinition {
    ModelPart bakeBendablePart(int texWidth, int texHeight, Map<String, Pair<Direction, Integer>> cuboidDataMap, Set<String> noBends, String name);
}
