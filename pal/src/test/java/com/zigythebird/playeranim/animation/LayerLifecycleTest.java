package com.zigythebird.playeranim.animation;

import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.IAnimation;
import com.zigythebird.playeranimcore.animation.layered.modifier.AbstractFadeModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.AdjustmentModifier;
import com.zigythebird.playeranimcore.animation.layered.modifier.SpeedModifier;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import com.zigythebird.playeranimcore.bones.PlayerAnimBone;
import com.zigythebird.playeranimcore.enums.FadeType;
import com.zigythebird.playeranimcore.math.Vec3f;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class LayerLifecycleTest {
    private static AnimationData time(float t) { return new AnimationData(.125f,t,false); }

    private static class Layer implements IAnimation {
        boolean active = true;
        int ticks;
        float value;
        Layer(float value) { this.value = value; }
        public boolean isActive() { return active; }
        public void tick(AnimationData state) { ticks++; }
        public PlayerAnimBone get3DTransform(PlayerAnimBone bone) {
            bone.setPosX(value);
            return bone;
        }
    }

    @Test void lastTransientLayerRetiresEvenWhenRenderingStops() {
        var stack = new AvatarAnimManager(null);
        var once = new Layer(10) {
            public void tick(AnimationData state) { active=false; }
            public boolean canRemove() { return !active; }
        };
        var persistent = new Layer(2);
        persistent.active=false;
        stack.addAnimLayer(0,persistent);
        stack.addAnimLayer(2,once);
        assertFalse(stack.advanceTick(time(0)));
        assertEquals(1,stack.getLayers().size());
        assertSame(persistent,stack.getLayers().get(0).right());
        persistent.active=true;
        assertTrue(stack.advanceTick(time(0)));
        assertEquals(2,persistent.ticks);
    }

    @Test void activeLayersKeepPriorityAndIndependentPartialTicks() {
        var stack = new AvatarAnimManager(null);
        List<Float> calls = new ArrayList<>();
        class Listener extends Layer {
            Listener(int id) { super(id); }
            public void setupAnim(AnimationData state) {
                calls.add(value+state.getPartialTick());
                state.setPartialTick(.75f);
            }
        }
        var high = new Listener(3);
        stack.addAnimLayer(10,high);
        stack.addAnimLayer(1,new Listener(1));
        stack.addAnimLayer(10,new Listener(2));
        stack.tickAnimation(stack,time(.25f));
        assertEquals(List.of(1.25f,2.25f,3.25f),calls);
        assertEquals(3f,stack.get3DTransform(new PlayerAnimBone("head")).getPosX());
        assertTrue(stack.removeLayer(high));
        assertEquals(2f,stack.get3DTransform(new PlayerAnimBone("head")).getPosX());
    }

    @Test void incomingFadeUsesOutgoingLayerAndRetires() {
        var fade=AbstractFadeModifier.functionalFadeIn(4,(name,x)->x);
        fade.setTransitionAnimation(new Layer(2));
        fade.setAnim(new Layer(10));
        fade.tick(time(0));
        fade.setupAnim(time(.5f));
        assertEquals(5f,fade.get3DTransform(new PlayerAnimBone("body")).getPosX());
        assertFalse(fade.canRemove());
        for (int i=0;i<3;i++) fade.tick(time(0));
        assertTrue(fade.canRemove());
    }

    @Test void outgoingFadeReturnsToUnderlyingPose() {
        var fade=new AbstractFadeModifier(2) {
            protected float getEndTime(String bone) { return 4; }
            protected float getAlpha(String bone,float progress) { return progress; }
            protected FadeType getFadeType() { return FadeType.FADE_OUT; }
        };
        fade.setAnim(new Layer(10));
        for (int i=0;i<=4;i++) {
            var b=new PlayerAnimBone("body");
            b.setPosX(2);
            assertEquals(new float[]{10,10,10,6,2}[i], fade.get3DTransform(b).getPosX());
            fade.tick(time(0));
        }
    }

    @Test void firstPersonFollowsHighestActiveLayerAndRestores() {
        var stack=new AvatarAnimManager(null);
        var arms=new Layer(1) {
            public FirstPersonMode getFirstPersonMode() { return FirstPersonMode.THIRD_PERSON_MODEL; }
            public int getFirstPersonTransitionLength() { return 4; }
        };
        var vanilla=new Layer(0) {
            public FirstPersonMode getFirstPersonMode() { return FirstPersonMode.VANILLA; }
        };
        stack.addAnimLayer(2,arms);
        stack.tick(time(0));
        stack.tick(time(0));
        assertEquals(.5f,stack.getFirstPersonTransitionProgress());
        assertTrue(stack.isFirstPersonTransitioningToPAL());
        stack.addAnimLayer(3,vanilla);
        stack.tick(time(0));
        assertEquals(.25f,stack.getFirstPersonTransitionProgress());
        assertFalse(stack.isFirstPersonTransitioningToPAL());
        arms.active=vanilla.active=false;
        stack.tick(time(0));
        assertEquals(0f,stack.getFirstPersonTransitionProgress());
    }

    @Test void speedFeedsFractionAndTicksIntoNextModifier() {
        var speed=new SpeedModifier(2f);
        var target=new Layer(1);
        speed.setAnim(target);
        var frame=time(.75f);
        speed.setupAnim(frame);
        assertEquals(1,target.ticks);
        assertEquals(.5f,frame.getPartialTick());
        speed.tick(time(0));
        assertEquals(1,target.ticks);
        speed.setupAnim(time(.25f));
        assertEquals(2,target.ticks);
    }

    @Test void adjustmentBlendsTranslationScaleAndRotationWithoutChangingInput() {
        var vector=new Vec3f(2,-4,8);
        var delta=new AdjustmentModifier.PartModifier(vector,vector,vector);
        var mod=new AdjustmentModifier(name->Optional.of(delta)) {
            void apply(PlayerAnimBone b,float amount) { transformBone(b,delta,amount); }
        };
        var bone=new PlayerAnimBone("head");
        bone.updatePosition(1,2,3);
        bone.updateRotation(1,2,3);
        bone.updateScale(1,2,3);
        mod.apply(bone,.25f);
        assertArrayEquals(new float[]{1.5f,1,5},new float[]{bone.getPosX(),bone.getPosY(),bone.getPosZ()});
        assertArrayEquals(new float[]{1.5f,1,5},new float[]{bone.getRotX(),bone.getRotY(),bone.getRotZ()});
        assertArrayEquals(new float[]{1.5f,1,5},new float[]{bone.getScaleX(),bone.getScaleY(),bone.getScaleZ()});
        assertEquals(new Vec3f(2,-4,8),vector);
    }
}
