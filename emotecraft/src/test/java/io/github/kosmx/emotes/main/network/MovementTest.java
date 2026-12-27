package io.github.kosmx.emotes.main.network;
import net.minecraft.entity.EntityPose;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MovementTest {
    @Test void inclusiveThresholdAndVerticalInterpolation() {
        assertTrue(Movement.within(.04f,0,0,0,.04f,0));
        assertFalse(Movement.within(.031,0,0,.031,.04f,1));
        assertTrue(Movement.within(0,.15,0,0,.04f,.75f));
        assertFalse(Movement.within(0,.17,0,0,.04f,.75f));
        assertFalse(Movement.within(0,.15,0,0,.04f,0));
        assertTrue(Movement.within(0,-2,0,0,.04f,1));
    }

    @Test void invalidPoseIsOptionalAndForcedPlaybackSurvivesMotion() {
        for (EntityPose pose : EntityPose.values()) {
            boolean stops = java.util.EnumSet.of(EntityPose.CROUCHING, EntityPose.DYING, EntityPose.SWIMMING,
                    EntityPose.FALL_FLYING, EntityPose.SLEEPING).contains(pose);
            assertEquals(stops, Movement.shouldStop(pose, true, false, true));
            assertFalse(Movement.shouldStop(pose, false, false, true));
            assertTrue(Movement.shouldStop(pose, false, false, false));
            assertFalse(Movement.shouldStop(pose, true, true, false));
        }
    }

    @Test void compareToVanillaDistanceAfterLerp() {
        for (float weight : new float[]{0, .2f, .75f, 1})
            for (double y : new double[]{-58, 0, 64.125, 304})
                for (double d : new double[]{-80, -.16, 0, .04f, .16, 1.2}) {
                    double previous = y - d;
                    double interpolated = net.minecraft.util.math.MathHelper.lerp((double) weight, previous, y);
                    var current = new net.minecraft.util.math.Vec3d(.01, y, 0);
                    var last = new net.minecraft.util.math.Vec3d(0, interpolated, 0);
                    assertEquals(current.distanceTo(last) <= .04f, Movement.within(.01,y,previous,0,.04f,weight));
                }
    }
}
