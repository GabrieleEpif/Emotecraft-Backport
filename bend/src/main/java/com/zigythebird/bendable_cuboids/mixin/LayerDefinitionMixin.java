// Adapted from Bendable Cuboids 2.0.1 for Yarn 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.mixin;

import com.zigythebird.bendable_cuboids.api.*;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.model.*;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.*;
import java.util.*;

@Mixin(TexturedModelData.class)
public abstract class LayerDefinitionMixin implements ILayerDefinition {
    @Shadow @Final private ModelData data;
    @Shadow @Final private TextureDimensions dimensions;

    @Override public ModelPart bakeRootWithBends(Map<String, Pair<Direction, Integer>> bends, Set<String> rigid) {
        TextureSize size = (TextureSize) dimensions;
        return ((IPartDefinition) data.getRoot()).bakeBendablePart(size.bc$width(), size.bc$height(), bends, rigid, "root");
    }
}
