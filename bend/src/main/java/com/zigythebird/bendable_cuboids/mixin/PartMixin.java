// Modified for the unofficial backport by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.mixin;

import com.zigythebird.bendable_cuboids.api.BendSource;
import com.zigythebird.bendable_cuboids.api.SodiumHelper;
import com.zigythebird.bendable_cuboids.api.BendableModelPart;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import com.zigythebird.playeranim.api.Joint;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import java.util.List;

@Mixin(ModelPart.class)
public abstract class PartMixin implements Joint, BendableModelPart, SodiumHelper, com.zigythebird.bendable_cuboids.impl.RigidPart {
    @Unique private boolean bc$rigid;
    @Override public void bc$disableBending() { bc$rigid = true; }
    @Shadow @Final private List<ModelPart.Cuboid> cuboids;
    @Shadow @Final private java.util.Map<String, ModelPart> children;
    @Unique private boolean bc$customRendering;

    @Override public void bc$useSodiumRendering(boolean use) {
        bc$customRendering = !use;
        for (var cube : cuboids) if (cube instanceof SodiumHelper helper) helper.bc$useSodiumRendering(use);
        if (bc$handles != null) {
            for (var mesh : bc$handles) if (mesh != null) mesh.bc$useSodiumRendering(use);
        }
        for (var child : children.values()) ((SodiumHelper)(Object)child).bc$useSodiumRendering(use);
    }

    @Unique private float bc$bend;
    @Unique private boolean bc$torso;
    @Unique private int bc$pivot = -1;

    // Only integrations requesting a handle pay for tracking per-cuboid overrides.
    @Unique private BendableCuboid[] bc$handles;

    @Override
    public com.zigythebird.bendable_cuboids.api.BendableCube bc$getCuboid(int index) {
        if (bc$rigid || index < 0 || index >= cuboids.size()) return null;
        if (cuboids.get(index) instanceof BendableCuboid baked) return baked;
        if (bc$handles == null) bc$handles = new BendableCuboid[cuboids.size()];
        if (bc$handles[index] == null) {
            var mesh = ((BendSource) cuboids.get(index)).bc$mesh(bc$torso, bc$pivot);
            mesh.bc$useSodiumRendering(!bc$customRendering);
            mesh.applyBend(bc$bend);
            bc$handles[index] = mesh;
        }
        return bc$handles[index];
    }

    @Override
    public void pal$pose(float bend, boolean torso, int pivot) {
        if (bc$rigid) return;
        bc$bend = Float.isFinite(bend) && Math.abs(bend) >= 0.0001f ? bend : 0;
        if (!cuboids.isEmpty() && cuboids.get(0) instanceof BendableCuboid)
            for (var cube : cuboids) if (cube instanceof BendableCuboid baked) baked.applyBend(bc$bend);
        if (bc$handles != null) {
            // Changing the hinge rebuilds the mesh. Callers must reacquire it.
            if (bc$torso != torso || bc$pivot != pivot) bc$handles = null;
            else for (var mesh : bc$handles) if (mesh != null) mesh.applyBend(bc$bend);
        }
        bc$torso = torso;
        bc$pivot = pivot;
    }

    @Override public float pal$bend() { return bc$bend; }

    @Inject(method = "copyTransform", at = @At("RETURN"))
    private void bc$copy(ModelPart source, CallbackInfo ci) {
        PartMixin other = (PartMixin)(Object) source;
        pal$pose(other.bc$bend, other.bc$torso, other.bc$pivot);
    }

    @Inject(method = "renderCuboids", at = @At("HEAD"), cancellable = true)
    private void bc$draw(MatrixStack.Entry entry, VertexConsumer consumer, int light, int overlay,
                         float r, float g, float b, float a, CallbackInfo ci) {
        if (bc$bend == 0 && bc$handles == null) return;
        for (int i = 0; i < cuboids.size(); i++) {
            ModelPart.Cuboid mesh = bc$handles == null ? null : bc$handles[i];
            if (mesh == null) {
                mesh = cuboids.get(i);
                if (bc$bend != 0 && !(mesh instanceof BendableCuboid)) {
                    var animated = ((BendSource) mesh).bc$mesh(bc$torso, bc$pivot);
                    animated.applyBend(bc$bend);
                    mesh = animated;
                }
            }
            mesh.renderCuboid(entry, consumer, light, overlay, r, g, b, a);
        }
        ci.cancel();
    }
}
