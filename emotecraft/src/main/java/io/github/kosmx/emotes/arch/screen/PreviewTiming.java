package io.github.kosmx.emotes.arch.screen;

import com.zigythebird.playeranimcore.easing.EasingType;
import it.unimi.dsi.fastutil.floats.Float2FloatFunction;

/** The list quiet period is clock based. PlayerPreview fades by game tick. */
final class PreviewTiming {
    private static final long SCROLL_STOP_DELAY = 400L;
    private static final Float2FloatFunction FADE = EasingType.EASE_OUT_QUART.buildTransformer(null);
    private long resume = Long.MIN_VALUE;
    private float time = 1;

    void moved(long now) { resume = now + SCROLL_STOP_DELAY; }
    boolean scrolling(long now) { return now < resume; }
    void playing() { time = 0; }
    void tickStopped() { time = Math.min(1, time + .1f); }
    float alpha() { return 1f - FADE.get(time); }
}
