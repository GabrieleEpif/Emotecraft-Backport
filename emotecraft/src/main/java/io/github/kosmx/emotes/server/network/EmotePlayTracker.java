// Modified for Fabric 1.19.2 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.server.network;

import com.zigythebird.playeranimcore.animation.Animation;
import it.unimi.dsi.fastutil.Pair;
import org.jetbrains.annotations.Nullable;
import java.util.function.LongSupplier;

/** Monotonic elapsed time keeps late joiners in phase through lag and system clock changes. */
public class EmotePlayTracker {
    private Animation currentEmote = null;
    private final LongSupplier clock;
    private long startTime;
    private float offset;

    public EmotePlayTracker() { this(System::nanoTime); }
    EmotePlayTracker(LongSupplier clock) { this.clock = clock; }
    private boolean isForced = false;
    private long revision;

    long revision() { return revision; }

    /**
     * Set the currently played emote.
     * @param data Emote, null if stop playing
     */
    /** Injected tracker updates must keep the original PAL instance and fractional tick. */
    public void setPlayedEmote(@Nullable dev.kosmx.playerAnim.core.data.KeyframeAnimation clip, boolean forced) {
        if (clip == null) {
            setPlayedEmote(null, false, 0);
            return;
        }
        var view = io.github.kosmx.emotes.compat.ClassicClip.source(clip);
        setPlayedEmote(view.animation(), forced, view.tick());
    }

    public void setPlayedEmote(@Nullable Animation data, boolean isForced) {
        setPlayedEmote(data, isForced, 0);
    }

    public void setPlayedEmote(@Nullable Animation data, boolean isForced, float offset) {
        revision++;
        this.offset = offset;
        this.currentEmote = data;

        if (data == null) {
            this.startTime = 0;
            this.isForced = false;
        } else {
            this.startTime = clock.getAsLong();
            this.isForced = isForced;
        }
    }

    /**
     * Is the currently played emote forced
     * Returns false if not playing emote
     * a.k.a. disallow the user play a different emote
     * @return true if forced, false if not playing any emote.
     */
    public boolean isForced() {
        if (getPlayedEmote() != null) {
            return isForced;
        } else return false;
    }

    public dev.kosmx.playerAnim.core.util.Pair<dev.kosmx.playerAnim.core.data.KeyframeAnimation, Integer> getClassicPlayedEmote() {
        return io.github.kosmx.emotes.compat.ClassicClip.played(getPlayedEmote());
    }

    /**
     * Get the currently played emote and the tick time
     * @return null if not playing emote
     */
    @Nullable
    public Pair<Animation, Float> getPlayedEmote() {
        if (currentEmote == null) return null;
        double elapsed = offset + (clock.getAsLong() - startTime) / 50_000_000.0;
        float tick = (float) elapsed;
        if (elapsed >= currentEmote.length() && currentEmote.loopType().shouldPlayAgain(null, currentEmote)) {
            float restart = currentEmote.loopType().restartFromTick(null, currentEmote);
            float period = currentEmote.length() - restart;
            tick = currentEmote.loopType() == Animation.LoopType.HOLD_ON_LAST_FRAME || period <= 0
                    ? currentEmote.length() : restart + (float) ((elapsed - restart) % period);
        }
        if (!currentEmote.isPlayingAt(tick)) {
            currentEmote = null;
            startTime = 0;
            isForced = false;
            return null;
        }
        return Pair.of(currentEmote, tick);
    }
}
