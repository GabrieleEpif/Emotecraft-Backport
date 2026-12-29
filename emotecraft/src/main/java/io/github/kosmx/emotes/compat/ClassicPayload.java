// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.compat;

import com.zigythebird.playeranimcore.animation.Animation;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;

/** Old GETFIELD instructions look up this member by its Player Animator descriptor.
 * NetData's PAL field is still the authoritative object and the only one encoded. */
public abstract class ClassicPayload {
    public KeyframeAnimation emoteData;

    public final void prepareClassicView(Animation animation, float tick) {
        if (emoteData != null) {
            var current = ClassicClip.source(emoteData);
            if (current.animation() == animation && current.tick() == tick) return;
        }
        emoteData = ClassicClip.identity(animation, tick);
    }
}
