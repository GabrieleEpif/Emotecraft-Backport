// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
package com.zigythebird.bendable_cuboids.impl;

import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.MathHelper;
import org.joml.Vector3f;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

/*
 * A replica of {@link ModelPart.Quad}
 * with IVertex and render()
 */
public class Quad {
    public final RepositionableVertex[] vertices;

    public Quad(RememberingPos[] vertices, float u1, float v1, float u2, float v2, boolean flip) {
        this.vertices = new RepositionableVertex[4];
        this.vertices[0] = new RepositionableVertex(u2, v1, vertices[0]);
        this.vertices[1] = new RepositionableVertex(u1, v1, vertices[1]);
        this.vertices[2] = new RepositionableVertex(u1, v2, vertices[2]);
        this.vertices[3] = new RepositionableVertex(u2, v2, vertices[3]);
        if (flip){
            int i = vertices.length;

            for(int j = 0; j < i / 2; ++j) {
                RepositionableVertex vertex = this.vertices[j];
                this.vertices[j] = this.vertices[i - 1 - j];
                this.vertices[i - 1 - j] = vertex;
            }
        }
    }

    private final Vector3f normal = new Vector3f();
    private final Vector3f diagonal = new Vector3f();

    private final net.minecraft.util.math.Vec3f transformed = new net.minecraft.util.math.Vec3f();

    void updateNormal() {
        normal.set(vertices[0].getPos()).sub(vertices[2].getPos());
        diagonal.set(vertices[1].getPos()).sub(vertices[3].getPos());
        normal.cross(diagonal);
        if (!normal.isFinite() || normal.lengthSquared() < 1e-14f) normal.set(0, 0, -1);
        else normal.normalize();
    }

    public void render(MatrixStack.Entry matrices, VertexConsumer consumer, int light, int overlay, float r, float g, float b, float a) {
        transformed.set(normal.x, normal.y, normal.z);
        transformed.transform(matrices.getNormalMatrix());
        for (var vertex : vertices) {
            var p = vertex.pos.projected;
            consumer.vertex(p.getX(), p.getY(), p.getZ(), r, g, b, a, vertex.u, vertex.v, overlay, light,
                    transformed.getX(), transformed.getY(), transformed.getZ());
        }
    }

    // edge[2] can be calculated from edge 0, 1, 3...
    public static void createAndAddQuads(List<Quad> quads, Map<Vector3f, RememberingPos> positions, Vector3f[] edges, float u1, float v1, float u2, float v2, float textureWidth, float textureHeight, boolean mirror) {
        if (!(textureWidth > 0) || !(textureHeight > 0) ||
                !Float.isFinite(textureWidth) || !Float.isFinite(textureHeight) ||
                !Float.isFinite(u2-u1) || !Float.isFinite(v2-v1)) {
            throw new IllegalArgumentException("Invalid cuboid texture coordinates");
        }
        boolean positiveDirection = v2 > v1;
        float totalTexHeight = MathHelper.abs(v2 - v1);

        Vector3f origin = edges[0];
        Vector3f vecV = new Vector3f(edges[2]).sub(origin);
        float vFracScale = (v1 == v2) ? 0 : 1.0f / (v2 - v1);
        Vector3f vecU = new Vector3f(edges[1]).sub(origin);
        float uFracScale = (u1 == u2) ? 0 : 1.0f / (u2 - u1);

        Vector3f vPos = new Vector3f(origin);
        Vector3f nextVPos = new Vector3f(edges[1]);
        Vector3f vStep = new Vector3f();

        float[] quadHeights = null;
        int segmentHeight = 0;
        if (totalTexHeight > 0 && totalTexHeight % 3.0f == 0) {
            segmentHeight = (int) (totalTexHeight / 3.0f);
            if (segmentHeight > 0) {
                quadHeights = new float[2 + segmentHeight];
                quadHeights[0] = segmentHeight;
                Arrays.fill(quadHeights, 1, 1 + segmentHeight, 1.0f);
                quadHeights[1 + segmentHeight] = segmentHeight;
            }
        }

        int layerIndex = 0;

        for (float localV = v1; positiveDirection ? localV < v2 : localV > v2; ) {
            float dv;
            boolean isMiddleSegment = false;
            if (quadHeights != null) {
                if (layerIndex >= quadHeights.length) {
                    break;
                }
                dv = positiveDirection ? quadHeights[layerIndex] : -quadHeights[layerIndex];
                if (layerIndex > 0 && layerIndex <= segmentHeight) {
                    isMiddleSegment = true;
                }
                layerIndex++;
            } else {
                dv = positiveDirection ? 1 : -1;
            }

            float localV2 = localV + dv;
            if (quadHeights == null) {
                if (positiveDirection) {
                    if (localV2 > v2) {
                        localV2 = v2;
                    }
                } else {
                    if (localV2 < v2) {
                        localV2 = v2;
                    }
                }
            }

            float actual_dv = localV2 - localV;
            if (actual_dv == 0) break;
            vStep.set(vecV).mul(actual_dv * vFracScale);

            if (isMiddleSegment && MathHelper.abs(u2 - u1) > 1.0f) {
                boolean uPositive = u2 > u1;
                float du = uPositive ? 1.0f : -1.0f;

                Vector3f uScanPosBottom = new Vector3f(vPos);
                Vector3f uScanPosTop = new Vector3f(vPos).add(vStep);

                // Fractional custom model widths need a partial final strip.
                for (float localU = u2; localU != u1;) {
                    float localU2 = uPositive ? Math.max(u1, localU - du) : Math.min(u1, localU - du);
                    if (localU == localU2) break;

                    float actual_du = localU2 - localU;
                    Vector3f uStep = new Vector3f(vecU).mul(actual_du * uFracScale);

                    RememberingPos bottomLeft = getOrCreate(positions, uScanPosBottom);
                    RememberingPos topLeft = getOrCreate(positions, uScanPosTop);

                    uScanPosBottom.sub(uStep);
                    uScanPosTop.sub(uStep);

                    RememberingPos bottomRight = getOrCreate(positions, uScanPosBottom);
                    RememberingPos topRight = getOrCreate(positions, uScanPosTop);

                    quads.add(new Quad(new RememberingPos[]{bottomLeft, bottomRight, topRight, topLeft}, localU2 / textureWidth, localV / textureHeight, localU / textureWidth, localV2 / textureHeight, mirror));
                    localU = localU2;
                }

                vPos.add(vStep);
                nextVPos.add(vStep);
            } else {
                RememberingPos rp3 = getOrCreate(positions, vPos);
                RememberingPos rp0 = getOrCreate(positions, nextVPos);
                vPos.add(vStep);
                nextVPos.add(vStep);
                RememberingPos rp2 = getOrCreate(positions, vPos);
                RememberingPos rp1 = getOrCreate(positions, nextVPos);
                quads.add(new Quad(new RememberingPos[]{rp3, rp0, rp1, rp2}, u1 / textureWidth, localV / textureHeight, u2 / textureWidth, localV2 / textureHeight, mirror));
            }

            localV = localV2;
        }
    }

    public static RememberingPos getOrCreate(Map<Vector3f, RememberingPos> positions, Vector3f pos) {
        return positions.computeIfAbsent(new Vector3f(pos), RememberingPos::new);
    }
}
