// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.impl;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3f;
import com.zigythebird.bendable_cuboids.api.BendableCube;
import net.minecraft.util.math.Direction;
import org.joml.*;

import java.lang.Math;
import java.util.function.Function;

public class BendUtil {
    static Vector3f step(Direction d) {
        return new Vector3f(d.getOffsetX(), d.getOffsetY(), d.getOffsetZ());
    }

    private static final Vector3f Z_AXIS = new Vector3f(0, 0, 1);

    public static Function<Vector3f, Vector3f> getBend(BendableCube cuboid) {
        return getBend(cuboid, cuboid.getBend());
    }

    public static Function<Vector3f, Vector3f> getBend(BendableCube cuboid, float bendValue) {
        return getBend(cuboid.getBendX(), cuboid.getBendY(), cuboid.getBendZ(),
                cuboid.getBasePlane(), cuboid.getOtherPlane(), cuboid.isBendInverted(), false, cuboid.bendHeight(),
                cuboid.getExtentZ(), bendValue);
    }

    /**
     * Applies the transformation to every position in posSupplier
     * @param bendValue bend value
     */
    public static Function<Vector3f, Vector3f> getBend(float bendX, float bendY, float bendZ, Plane basePlane, Plane otherPlane,
                                      boolean isBendInverted, boolean mirrorBend, float bendHeight,
                                                       float extentZ, float bendValue) {
        if (bendValue == 0) return Function.identity();
        if (mirrorBend) bendValue *= -1;
        final float finalBend = bendValue;
        Matrix4f transformMatrix = applyBendToMatrix(new Matrix4f(), bendX, bendY, bendZ, bendValue);

        float halfSize = bendHeight/2;
        float slope = extentZ == 0 ? 0 : (float) Math.tan(finalBend / 2) * 2 / extentZ;
        boolean isAboveNinetyDegrees = Math.abs(clampToRadian(finalBend)) > 1.5708;

        return (pos -> {
            // Plane that goes through the bottom vertices of the cube.
            float distFromBase = Math.abs(basePlane.distanceTo(pos));
            // Same as above, but for the top.
            float distFromOther = Math.abs(otherPlane.distanceTo(pos));
            float s = slope * pos.z;
            if (mirrorBend || !isBendInverted) {
                float temp = distFromBase;
                distFromBase = distFromOther;
                distFromOther = temp;
            }
            float v = halfSize - ((isBendInverted ? s < 0 : s >= 0) ? Math.min(Math.abs(s)/2, 1) : Math.abs(s));

            if (distFromBase < distFromOther) {
                if (!isAboveNinetyDegrees && distFromBase + distFromOther <= bendHeight && distFromBase > v)
                    pos.y = bendY + s;
                transformMatrix.transformPosition(pos);
            }
            else if (!isAboveNinetyDegrees && distFromBase + distFromOther <= bendHeight && distFromOther > v) {
                    pos.y = bendY - s;
            }
            return pos;
        });
    }

    public static Function<Vector3f, Vector3f> getBendLegacy(BendableCube cuboid, float bendValue) {
        return getBendLegacy(cuboid.getBendDirection(), cuboid.getBendX(), cuboid.getBendY(), cuboid.getBendZ(),
                cuboid.getBasePlane(), cuboid.getOtherPlane(), cuboid.isBendInverted(), false, cuboid.bendHeight(), bendValue);
    }

    /**
     * Bends in the old pre-1.21.6 way which is more stretchy, but works in more situations, like for GeckoLib armor.
     * @param bendValue bend value
     */
    public static Function<Vector3f, Vector3f> getBendLegacy(Direction bendDirection, float bendX, float bendY, float bendZ, Plane basePlane, Plane otherPlane,
                                      boolean isBendInverted, boolean mirrorBend, float bendHeight, float bendValue) {
        if (mirrorBend) bendValue *= -1;
        final float finalBend = bendValue;
        Matrix4f transformMatrix = applyBendToMatrix(new Matrix4f(), bendX, bendY, bendZ, bendValue);

        Vector3f directionUnit;

        directionUnit = BendUtil.step(bendDirection);
        directionUnit.cross(Z_AXIS);
        //parallel to the bend's axis and to the cube's bend direction
        Plane bendPlane = new Plane(directionUnit, new Vector3f(bendX, bendY, bendZ));
        float halfSize = bendHeight/2;

        return (pos -> {
            float distFromBend = isBendInverted ? -bendPlane.distanceTo(pos) : bendPlane.distanceTo(pos);
            float distFromBase = basePlane.distanceTo(pos);
            float distFromOther = otherPlane.distanceTo(pos);
            Vector3f x = BendUtil.step(bendDirection);
            if (mirrorBend) {
                float temp = distFromBase;
                distFromBase = distFromOther;
                distFromOther = temp;
                distFromBend *= -1;
            }
            double s = Math.tan(finalBend/2)*distFromBend;
            boolean isInBendArea = Math.abs(distFromBase) + Math.abs(distFromOther) <= Math.abs(bendHeight);
            if (Math.abs(distFromBase) < Math.abs(distFromOther)) {
                if (isInBendArea) {
                    x.mul((float) (-distFromBase / halfSize * s));
                    pos.add(x);
                }
                transformMatrix.transformPosition(pos);
            }
            else if (isInBendArea) {
                x.mul((float) (-distFromOther/halfSize*s));
                pos.add(x);
            }
            return pos;
        });
    }

    public static Matrix4f applyBendToMatrix(Matrix4f transformMatrix, float bendX, float bendY, float bendZ, float bendValue) {
        transformMatrix.translate(bendX, bendY, bendZ);
        transformMatrix.rotateX(bendValue);
        transformMatrix.translate(-bendX, -bendY, -bendZ);

        return transformMatrix;
    }

    public static MatrixStack applyBendToMatrix(MatrixStack transformMatrix, float bendX, float bendY, float bendZ, float bendValue) {
        transformMatrix.translate(bendX, bendY, bendZ);
        transformMatrix.multiply(Vec3f.POSITIVE_X.getRadialQuaternion(bendValue));
        transformMatrix.translate(-bendX, -bendY, -bendZ);

        return transformMatrix;
    }

    public static float clampToRadian(float f) {
        final double a = Math.PI*2;
        double b = (f + Math.PI)%a;
        if (b < 0) {
            b += a;
        }
        return ((float) (b - Math.PI));
    }

}
