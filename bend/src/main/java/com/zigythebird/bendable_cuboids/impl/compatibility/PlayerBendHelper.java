// Modified for Fabric 1.19.2 by Vorian, 2026-12-26.
package com.zigythebird.bendable_cuboids.impl.compatibility;

import net.minecraft.client.util.math.MatrixStack;
import com.zigythebird.bendable_cuboids.api.BendableCube;
import com.zigythebird.bendable_cuboids.api.BendableModelPart;
import com.zigythebird.bendable_cuboids.impl.BendUtil;
import net.minecraft.client.model.ModelPart;

public class PlayerBendHelper {
    public static void resetBend(ModelPart modelPart) {
        PlayerBendHelper.bend(modelPart, 0);
    }

    public static void bend(ModelPart modelPart, float rotation) {
        BendableCube cube = ((BendableModelPart) (Object) modelPart).bc$getCuboid(0);
        if (cube == null) return;
        cube.applyBend(rotation);
    }

    public static void applyTorsoBendToMatrix(MatrixStack poseStack, float bend) {
        BendUtil.applyBendToMatrix(poseStack, 0, 0.375F, 0, bend);
    }
}
