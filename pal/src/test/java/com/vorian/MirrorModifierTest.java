package com.vorian;

import com.zigythebird.playeranim.animation.layered.modifier.MirrorIfLeftHandModifier;
import com.zigythebird.playeranimcore.animation.layered.AnimationContainer;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MirrorModifierTest {
    @Test
    void customHostMirrorsInputAndOutputWithoutLocalClient() {
        var modifier = new MirrorIfLeftHandModifier();
        modifier.setAnim(new AnimationContainer<IAnimation>() {
            @Override
            public PlayerAnimBone get3DTransform(PlayerAnimBone bone) {
                assertEquals("left_arm", bone.getName());
                assertEquals(-2f, bone.positionX);
                bone.bend = .5f;
                bone.rotY = 1f;
                return bone;
            }
        });
        var arm = new PlayerAnimBone("right_arm");
        arm.positionX = 2;
        assertSame(arm, modifier.get3DTransform(arm));
        assertEquals(2f, arm.positionX);
        assertEquals(-.5f, arm.bend);
        assertEquals(-1f, arm.rotY);
    }
}
