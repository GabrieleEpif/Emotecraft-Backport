// 2.2.7 compatibility variant, 2026-12-29.
package io.github.kosmx.emotes.compat;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import com.zigythebird.playeranimcore.animation.keyframe.BoneAnimation;
import com.zigythebird.playeranimcore.animation.keyframe.Keyframe;
import com.zigythebird.playeranimcore.animation.keyframe.KeyframeStack;
import com.zigythebird.playeranimcore.easing.EasingType;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import io.github.kosmx.emotes.common.CommonData;
import org.redlance.mocha.parser.ast.Expression;
import org.redlance.mocha.parser.ast.FloatExpression;

import java.io.IOException;
import java.util.*;

/** Wire-only versions for the three stock clips rejected by Player Animator 1.0.2. */
public final class ClassicBuiltins {
    private ClassicBuiltins() {}

    private record Variant(Animation source, Map<String, BoneAnimation> bones) {}
    private static final Map<UUID, Variant> VARIANTS = load();

    public static Animation forV2(Animation animation) {
        // A server forwarding v5 to v2 has no local "built-in" flag. UUID alone is
        // insufficient: a user clip with the same ID must keep its own movements.
        Variant variant = VARIANTS.get(animation.uuid());
        if (variant == null || animation.length() != variant.source.length()
                || !Boolean.FALSE.equals(animation.data().getRaw(ExtraAnimationData.EASING_BEFORE_KEY))
                || !variant.source.boneAnimations().equals(animation.boneAnimations())) return animation;
        return new Animation(animation.data(), animation.length(), animation.loopType(), variant.bones,
                animation.keyFrames(), animation.bones(), animation.parents());
    }

    private static Map<UUID, Variant> load() {
        Map<UUID, Variant> variants = new HashMap<>();
        for (String name : List.of("backflip", "twerk", "club_penguin_dance")) {
            try (var in = ClassicBuiltins.class.getResourceAsStream("/assets/emotecraft/emotes/" + name + ".json")) {
                if (in == null) throw new IOException("Missing stock emote " + name);
                Animation clip = UniversalAnimLoader.loadAnimations(in).values().iterator().next();
                boolean compact = name.equals("club_penguin_dance");
                Map<String, BoneAnimation> bones = new LinkedHashMap<>();
                clip.boneAnimations().forEach((bone, tracks) -> {
                    // PAL stores offsets from the rest pose in pixels. The old
                    // body channel uses blocks (16 px), other bones allow 8 px.
                    float limit = bone.equals("body") ? 16f : 8f;
                    var position = adapt(tracks.positionKeyFrames(), limit, compact ? 0.005f : 0f);
                    var rotation = compact ? adapt(tracks.rotationKeyFrames(), Float.MAX_VALUE, 0.001f)
                            : tracks.rotationKeyFrames();
                    bones.put(bone, new BoneAnimation(rotation, position, tracks.scaleKeyFrames(), tracks.bendKeyFrames()));
                });
                variants.put(clip.uuid(), new Variant(clip, Collections.unmodifiableMap(bones)));
            } catch (IOException | RuntimeException e) {
                CommonData.LOGGER.warn("Could not prepare v2 emote {}", name, e);
            }
        }
        return Map.copyOf(variants);
    }

    private static KeyframeStack adapt(KeyframeStack stack, float limit, float tolerance) {
        return new KeyframeStack(adapt(stack.xKeyframes(), limit, tolerance),
                adapt(stack.yKeyframes(), limit, tolerance), adapt(stack.zKeyframes(), limit, tolerance));
    }

    private static List<Keyframe> adapt(List<Keyframe> frames, float limit, float tolerance) {
        if (frames.isEmpty()) return frames;
        // PlayerAnimatorLoader shifts easing by one and appends a final easing
        // marker. Keep it separate from the last real sample, even for loops.
        int last = frames.size() - 2;
        float[] ticks = new float[last + 1], values = new float[last + 1];
        boolean linear = tolerance > 0 && last > 1;
        for (int i = 0; i <= last; i++) {
            Keyframe frame = frames.get(i);
            ticks[i] = (i == 0 ? 0 : ticks[i - 1]) + frame.length();
            float value = ((FloatExpression) frame.endValue().get(0)).value();
            values[i] = Math.max(-limit, Math.min(limit, value));
            if (i > 0 && (frame.easingType() != EasingType.LINEAR || frame.length() <= 0)) linear = false;
        }
        BitSet keep = new BitSet(last + 1);
        if (linear) {
            // The old player uses the second key as a loop re-entry anchor.
            keep.set(0);
            select(ticks, values, 1, last, tolerance, keep);
        } else keep.set(0, last + 1);

        List<Keyframe> result = new ArrayList<>(keep.cardinality() + 1);
        List<Expression> previous = frames.get(0).startValue();
        float time = 0;
        for (int i = keep.nextSetBit(0); i >= 0; i = keep.nextSetBit(i + 1)) {
            Keyframe frame = frames.get(i);
            List<Expression> end = List.of(FloatExpression.of(values[i]));
            result.add(new Keyframe(ticks[i] - time, previous, end, frame.easingType(), frame.easingArgs()));
            time = ticks[i];
            previous = end;
        }
        Keyframe marker = frames.get(last + 1);
        result.add(new Keyframe(marker.length(), previous, previous, marker.easingType(), marker.easingArgs()));
        return List.copyOf(result);
    }

    // Split at the worst interpolation error, measured at the original tick.
    // Only the fixed stock dance reaches this step (at most 151 samples per axis).
    private static void select(float[] t, float[] v, int lo, int hi, float tolerance, BitSet keep) {
        keep.set(lo);
        keep.set(hi);
        int split = -1;
        float worst = tolerance;
        for (int i = lo + 1; i < hi; i++) {
            float ratio = (t[i] - t[lo]) / (t[hi] - t[lo]);
            float error = Math.abs(v[i] - (v[lo] + ratio * (v[hi] - v[lo])));
            if (error > worst) {
                worst = error;
                split = i;
            }
        }
        if (split >= 0) {
            select(t, v, lo, split, tolerance, keep);
            select(t, v, split, hi, tolerance, keep);
        }
    }
}
