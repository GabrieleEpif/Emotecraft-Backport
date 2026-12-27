// Adapted from Bendable Cuboids 2.0.1 for Yarn 1.19.2 by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.mixin;

import com.zigythebird.bendable_cuboids.api.*;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.client.model.*;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.*;
import java.util.*;

@Mixin(ModelPartData.class)
public abstract class PartDefinitionMixin implements IPartDefinition {
    @Shadow @Final private Map<String, ModelPartData> children;
    @Shadow @Final private List<ModelCuboidData> cuboidData;
    @Shadow @Final private ModelTransform rotationData;
    @Shadow public abstract ModelPart createPart(int width, int height);

    @Override public ModelPart bakeBendablePart(int width, int height, Map<String, Pair<Direction, Integer>> bends,
                                                 Set<String> rigid, String name) {
        if (rigid.contains(name)) {
            ModelPart result = createPart(width, height);
            result.traverse().forEach(part ->
                    ((com.zigythebird.bendable_cuboids.impl.RigidPart)(Object)part).bc$disableBending());
            return result;
        }
        var hinge = bends.getOrDefault(name, Pair.of(Direction.UP, -1));
        Map<String, ModelPart> parts = new LinkedHashMap<>();
        children.forEach((key, child) -> parts.put(key,
                ((IPartDefinition)child).bakeBendablePart(width, height, bends, rigid, key)));
        var cubes = new ArrayList<ModelPart.Cuboid>(cuboidData.size());
        for (var cube : cuboidData)
            cubes.add(((ICubeDefinition)(Object)cube).bakeBendableCuboid(width, height, hinge.left(), hinge.right()));
        ModelPart result = new ModelPart(cubes, parts);
        result.setDefaultTransform(rotationData);
        result.setTransform(rotationData);
        return result;
    }
}
