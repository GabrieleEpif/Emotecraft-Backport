package com.zigythebird.bendable_cuboids.mixin;

import com.zigythebird.bendable_cuboids.api.BendSource;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.Direction;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.EnumSet;

/** Store the UV origin before vanilla discards it. Build geometry only on the first nonzero bend. */
@Mixin(ModelPart.Cuboid.class)
public abstract class CuboidMixin implements BendSource {
    @Shadow @Final public float minX, minY, minZ, maxX, maxY, maxZ;
    @Unique private int bc$u, bc$v;
    @Unique private float bc$dx, bc$dy, bc$dz, bc$width, bc$height;
    @Unique private boolean bc$mirror;
    @Unique private BendableCuboid bc$mesh;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void bc$capture(int u, int v, float x, float y, float z, float w, float h, float d,
                            float dx, float dy, float dz, boolean mirror, float width, float height, CallbackInfo ci) {
        bc$u = u;
        bc$v = v;
        bc$dx = dx;
        bc$dy = dy;
        bc$dz = dz;
        bc$mirror = mirror;
        bc$width = width;
        bc$height = height;
    }

    @Override
    public BendableCuboid bc$mesh(boolean torso, int pivot) {
        return bc$mesh(torso ? Direction.DOWN : Direction.UP, pivot);
    }

    @Override public BendableCuboid bc$mesh(Direction direction, int pivot) {
        if (bc$mesh == null || bc$mesh.getBendDirection() != direction || bc$mesh.getBendPivot() != pivot) {
            bc$mesh = new BendableCuboid(bc$u, bc$v, minX, minY, minZ, maxX-minX, maxY-minY, maxZ-minZ,
                    bc$dx, bc$dy, bc$dz, bc$mirror, bc$width, bc$height, EnumSet.allOf(Direction.class), direction, pivot);
        }
        return bc$mesh;
    }
}
