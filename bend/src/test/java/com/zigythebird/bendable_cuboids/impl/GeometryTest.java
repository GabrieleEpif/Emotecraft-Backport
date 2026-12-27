package com.zigythebird.bendable_cuboids.impl;

import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Direction;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

final class GeometryTest {
    @Test void partialTextureStripsTerminateAtEitherEdge() {
        for (boolean mirror : List.of(true, false)) {
            var quads = new ArrayList<Quad>();
            Vector3f[] plane = {new Vector3f(), new Vector3f(3.5f, 0, 0), new Vector3f(0, 12, 0)};
            Quad.createAndAddQuads(quads, new HashMap<>(), plane,
                    mirror ? 4.5f : 1, 0, mirror ? 1 : 4.5f, 12, 64, 64, mirror);
            assertEquals(18, quads.size());
            for (var quad : quads) for (var vertex : quad.vertices) {
                assertTrue(vertex.u >= 1f/64 && vertex.u <= 4.5f/64);
                assertTrue(vertex.v >= 0 && vertex.v <= 12f/64);
                assertTrue(vertex.pos.originPos.x >= 0 && vertex.pos.originPos.x <= 3.50001f);
            }
        }
    }

    @Test void rejectsNonFiniteTextureCoordinates() {
        assertThrows(IllegalArgumentException.class, () -> Quad.createAndAddQuads(new ArrayList<>(),
                new HashMap<>(), new Vector3f[3], 0, 0, 4, Float.POSITIVE_INFINITY, 64, 64, false));
    }

    @Test void actualVertexStreamChangesAndResetsWithoutLosingUvs() {
        for (int width : new int[]{3, 4}) for (boolean mirror : List.of(true, false)) {
            var mesh = new BendableCuboid(40, 16, -2, -2, -2, width, 12, 4, 0, 0, 0,
                    mirror, 64, 64, EnumSet.allOf(Direction.class), Direction.UP, -1);
            mesh.bc$useSodiumRendering(false);
            var original = draw(mesh);
            mesh.applyBend(-1.3f);
            var elbow = draw(mesh);
            assertNotEquals(original, elbow);
            assertEquals(original.size(), elbow.size());
            for (int i=0; i<original.size(); i++) {
                assertEquals(original.get(i).u, elbow.get(i).u);
                assertEquals(original.get(i).v, elbow.get(i).v);
            }
            mesh.applyBend(-1.3f);
            assertEquals(elbow, draw(mesh));
            mesh.applyBend(Float.NaN);
            assertEquals(original, draw(mesh));
        }
    }

    private record Sample(float x, float y, float z, float u, float v) {}

    private List<Sample> draw(BendableCuboid mesh) {
        var samples = new ArrayList<Sample>();
        var vertices = (VertexConsumer) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    assertEquals(14, args.length);
                    for (Object value : args) if (value instanceof Float f) assertTrue(Float.isFinite(f));
                    samples.add(new Sample((float)args[0], (float)args[1], (float)args[2], (float)args[7], (float)args[8]));
                    return null;
                });
        mesh.renderCuboid(new MatrixStack().peek(), vertices, 0, 0, 1, 1, 1, 1);
        assertFalse(samples.isEmpty());
        return samples;
    }
}
