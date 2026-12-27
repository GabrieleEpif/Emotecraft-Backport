// Adapted from Bendable Cuboids 2.0.1 by Vorian for Fabric 1.19.2, 2026-12-27.
package com.zigythebird.bendable_cuboids.impl.compatibility;

import com.zigythebird.bendable_cuboids.BendableCuboidsMod;
import com.zigythebird.bendable_cuboids.api.BendableCube;
import com.zigythebird.bendable_cuboids.api.BendableModelPart;
import com.zigythebird.bendable_cuboids.impl.BendUtil;
import com.zigythebird.bendable_cuboids.impl.BendableCuboid;
import com.zigythebird.playeranim.api.Joint;
import dev.tr7zw.skinlayers.api.*;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.client.model.ModelPart;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3f;
import net.minecraft.util.math.Vector4f;
import org.joml.Vector3f;
import java.util.EnumSet;
import java.util.function.Function;

/** One render-thread transformer, prepared once per part before its quads are emitted. */
public class SkinLayersCompat implements MeshTransformerProvider, MeshTransformer {
    protected final MeshTransformerProvider parent;
    private final Vector3f point = new Vector3f();
    protected MeshTransformer transformer;
    protected BendableCube original;
    private Function<Vector3f,Vector3f> bend;

    protected SkinLayersCompat(MeshTransformerProvider parent) {
        this.parent = parent;
    }

    private static boolean legacyBoxes;

    public static boolean needsLegacyBoxes() {
        return legacyBoxes;
    }

    public static void setupTransformer() {
        var skin = FabricLoader.getInstance().getModContainer("skinlayers3d").orElseThrow();
        try {
            setupTransformer(skin.getMetadata().getVersion().compareTo(Version.parse("1.12.0")) >= 0);
        } catch (VersionParsingException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public static void setupTransformer(boolean boxApi) {
        legacyBoxes = !boxApi;
        SkinLayersAPI.setupMeshTransformerProvider(new SkinLayersCompat(SkinLayersAPI.getMeshTransformerProvider()));
        if (boxApi) Boxes.install();
    }

    // Isolate newer API symbols so 1.7.4 can still transform the voxel layer.
    private static class Boxes {
        private static final EnumSet<Direction> FACES = EnumSet.allOf(Direction.class);
        static void install() {
            var previous = SkinLayersAPI.getBoxBuilder();
            SkinLayersAPI.setupBoxBuilder(box -> {
                if (box.height() != 12 || previous != BoxBuilder.DEFAULT) return previous.build(box);
                return new BendableCuboid(box.u(), box.v(), box.x(), box.y(), box.z(), box.width(),
                        box.height(), box.depth(), 0, 0, 0, box.mirror(), box.textureWidth(), box.textureHeight(),
                        FACES, box.width() == 8 ? Direction.DOWN : Direction.UP, -1);
            });
        }
    }

    @Override public MeshTransformer prepareTransformer(ModelPart part) {
        if (part == null) {
            // The older Mesh.render overload deliberately delegates with a null ModelPart.
            if (!legacyBoxes) BendableCuboidsMod.LOGGER.error("3dskinlayers passed a null part of the model, please report this to TR!");
            return parent.prepareTransformer(null);
        }
        original = ((Joint)(Object)part).pal$bend() != 0
                ? ((BendableModelPart)(Object)part).bc$getCuboid(0) : null;
        bend = original == null || original.getBend() == 0 ? null : BendUtil.getBend(original);
        transformer = parent.prepareTransformer(part);
        return this;
    }

    @Override public void transform(ModelPart.Cuboid cube) {
        if (!(cube instanceof BendableCube target)) return;
        if (original == null || original.getBend() == 0) {
            target.applyBend(0);
            if (transformer != null) transformer.transform(cube);
        } else {
            target.bc$copyState(original);
        }
    }

    @Override public void transform(Vec3f normal, Vector4f[] vertices) {
        if (bend == null || vertices.length != 4) return;
        for (var vertex : vertices) {
            bend.apply(point.set(vertex.getX()*16, vertex.getY()*16, vertex.getZ()*16));
            vertex.set(point.x/16, point.y/16, point.z/16, vertex.getW());
        }
        calculateNormal(vertices, point);
        normal.set(point.x, point.y, point.z);
    }

    public static Vector3f calculateNormal(Vector4f[] vertices) {
        return calculateNormal(vertices, new Vector3f());
    }

    // Same diagonals and NORTH fallback as BC 2.0.1. Reuse the render-thread scratch vector.
    private static Vector3f calculateNormal(Vector4f[] vertices, Vector3f point) {
        var a = vertices[0];
        var b = vertices[1];
        var c = vertices[2];
        var d = vertices[3];
        point.set(a.getX()-c.getX(), a.getY()-c.getY(), a.getZ()-c.getZ())
                .cross(b.getX()-d.getX(), b.getY()-d.getY(), b.getZ()-d.getZ());
        return point.normalize().isFinite() ? point : point.set(0, 0, -1);
    }
}
