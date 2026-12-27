package com.zigythebird.playeranimcore.loading;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.keyframe.Keyframe;
import com.zigythebird.playeranimcore.animation.keyframe.KeyframeStack;

import java.util.List;

/** Shared validation for decoded files and network data, outside the render loop. */
public final class AnimationLimits {
    private static final int MAX_TICKS = 24 * 60 * 60 * 20;
    private static final int MAX_BONES = 1024;
    private static final int MAX_FRAMES = 131072;

    private AnimationLimits() {}

    public static Animation check(Animation animation) {
        // PAL uses MAX_VALUE for a static pose with no explicit duration.
        float length = animation.length();
        if (length != Float.MAX_VALUE) checkTime(length);
        float start = animation.loopType().restartFromTick(null, animation);
        if (!Float.isFinite(start) || start < 0 || start > length)
            throw new IllegalArgumentException("Invalid return tick");
        var parents = animation.parents();
        if (parents.size() > MAX_BONES || animation.bones().size() > MAX_BONES ||
                animation.boneAnimations().size() > MAX_BONES)
            throw new IllegalArgumentException("Too many animation bones");
        // Validate after expanding parent relationships shared between animations.
        for (String id : parents.keySet()) {
            String node = id;
            for (int depth = 0; parents.containsKey(node); depth++) {
                node = parents.get(node);
                if (id == null || node == null || id.equals(node) || depth >= 64)
                    throw new IllegalArgumentException("Invalid bone hierarchy at " + id);
            }
        }
        for (var pivot : animation.bones().values()) {
            if (!(Float.isFinite(pivot.x()) && Float.isFinite(pivot.y()) && Float.isFinite(pivot.z())))
                throw new IllegalArgumentException("Non-finite pivot");
        }
        var events = animation.keyFrames();
        int count = events.sounds().length + events.particles().length + events.customInstructions().length;
        for (var bone : animation.boneAnimations().values()) {
            count += checkStack(bone.positionKeyFrames()) + checkStack(bone.rotationKeyFrames())
                    + checkStack(bone.scaleKeyFrames()) + checkFrames(bone.bendKeyFrames());
            if (count > MAX_FRAMES) break;
        }
        if (count > MAX_FRAMES) throw new IllegalArgumentException("Too many keyframes");
        return animation;
    }

    private static int checkStack(KeyframeStack stack) {
        return checkFrames(stack.xKeyframes()) + checkFrames(stack.yKeyframes()) + checkFrames(stack.zKeyframes());
    }

    private static int checkFrames(List<Keyframe> frames) {
        for (var frame : frames) checkTime(frame.length());
        return frames.size();
    }

    private static void checkTime(float tick) {
        if (!Float.isFinite(tick) || tick < 0 || tick > MAX_TICKS)
            throw new IllegalArgumentException("Invalid time in ticks: " + tick);
    }
}
