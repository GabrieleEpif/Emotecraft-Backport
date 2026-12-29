// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.compat;

import com.zigythebird.playeranimcore.animation.Animation;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;

/**
 * Local identity view for old observers and server tracker hooks. The player
 * and the wire codec still use the original PAL animation, never this view.
 * No global table, animation conversion or data added to the PAL metadata.
 */
public record ClassicClip(Animation animation, float tick) {
    private static final String SOURCE = "emotecraft:local-pal-source";

    public static KeyframeAnimation view(Animation animation, float tick) {
        if (animation == null) return null;
        var builder = new KeyframeAnimation.AnimationBuilder(AnimationFormat.BINARY);
        builder.setUuid(animation.uuid());
        builder.endTick = Math.max(1, Math.min(1_728_000, (int) Math.ceil(animation.length())));
        builder.stopTick = builder.endTick + 1;
        var clip = builder.build();
        clip.extraData.put(SOURCE, new ClassicClip(animation, tick));
        return clip;
    }

    public static ClassicClip source(KeyframeAnimation clip) {
        if (clip.extraData.get(SOURCE) instanceof ClassicClip source) return source;
        throw new IllegalArgumentException("Only local compatibility views can be played through this overload");
    }
}
