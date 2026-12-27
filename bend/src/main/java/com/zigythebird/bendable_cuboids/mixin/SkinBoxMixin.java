// 1.19.2 adapter by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.zigythebird.bendable_cuboids.api.BendSource;
import com.zigythebird.bendable_cuboids.impl.compatibility.SkinLayersCompat;
import net.minecraft.client.model.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import java.util.ArrayList;
import java.util.List;

/** Older 3D Skin Layers lacks BoxBuilder. Adapt its full-height base boxes at mesh creation. */
@Pseudo
@Mixin(targets = "dev.tr7zw.skinlayers.render.CustomizableCubeListBuilder", remap = false)
public abstract class SkinBoxMixin {
    @ModifyReturnValue(method = "getVanillaCubes", at = @At("RETURN"), remap = false)
    private List<ModelPart.Cuboid> bc$upgradeBoxes(List<ModelPart.Cuboid> boxes) {
        if (!SkinLayersCompat.needsLegacyBoxes()) return boxes;
        List<ModelPart.Cuboid> result = boxes;
        for (int i = 0; i < boxes.size(); ++i) {
            var cube = boxes.get(i);
            if (cube.getClass() != ModelPart.Cuboid.class || cube.maxY - cube.minY != 12) continue;
            if (result == boxes) result = new ArrayList<>(boxes);
            result.set(i, ((BendSource) cube).bc$mesh(cube.maxX - cube.minX == 8, -1));
        }
        return result;
    }
}
