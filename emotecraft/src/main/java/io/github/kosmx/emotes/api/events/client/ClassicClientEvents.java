// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.api.events.client;

import dev.kosmx.playerAnim.core.impl.event.Event;
import dev.kosmx.playerAnim.core.impl.event.EventResult;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import io.github.kosmx.emotes.compat.ClassicClip;

/**
 * JVM field lookup uses both name and descriptor. A modern caller links to
 * the declared PAL field, while an old caller finds this inherited field.
 * Initialization and forwarding start only on the first old field access.
 */
public interface ClassicClientEvents {
    Event<ClientEmoteEvents.EmotePlayEvent> EMOTE_PLAY = connect();
    Event<ClientEmoteEvents.EmoteVerifier> EMOTE_VERIFICATION = verification();
    Event<ClientEmoteEvents.EmoteStopEvent> EMOTE_STOP = stops();
    Event<ClientEmoteEvents.LocalEmoteStopEvent> LOCAL_EMOTE_STOP = localStops();

    private static Event<ClientEmoteEvents.LocalEmoteStopEvent> localStops() {
        var old = new Event<>(ClientEmoteEvents.LocalEmoteStopEvent.class,
                listeners -> () -> listeners.forEach(ClientEmoteEvents.LocalEmoteStopEvent::onEmoteStop));
        ClientEmoteEvents.LOCAL_EMOTE_STOP.register(() -> old.invoker().onEmoteStop());
        return old;
    }

    private static Event<ClientEmoteEvents.EmoteStopEvent> stops() {
        var old = new Event<>(ClientEmoteEvents.EmoteStopEvent.class, listeners -> (clip, player) -> {
            for (var listener : listeners) listener.onEmoteStop(clip, player);
        });
        ClientEmoteEvents.EMOTE_STOP.register((clip, player) -> old.invoker().onEmoteStop(clip, player));
        return old;
    }

    private static Event<ClientEmoteEvents.EmoteVerifier> verification() {
        var old = new Event<>(ClientEmoteEvents.EmoteVerifier.class, listeners -> (animation, id) -> {
            KeyframeAnimation clip = null;
            for (var listener : listeners) {
                if (clip == null) clip = ClassicClip.view(animation, 0);
                var result = listener.verify(clip, id);
                if (result == EventResult.FAIL) return com.zigythebird.playeranimcore.event.EventResult.FAIL;
                // In 2.2.7 SUCCESS continues verification. Only CONSUME short-circuits it.
                if (result == EventResult.CONSUME) return com.zigythebird.playeranimcore.event.EventResult.SUCCESS;
            }
            return com.zigythebird.playeranimcore.event.EventResult.PASS;
        });
        ClientEmoteEvents.EMOTE_VERIFICATION.register((animation, id) -> old.invoker().verify(animation, id));
        return old;
    }

    private static Event<ClientEmoteEvents.EmotePlayEvent> connect() {
        var classic = new Event<>(ClientEmoteEvents.EmotePlayEvent.class, listeners -> (animation, tick, id) -> {
            KeyframeAnimation view = null;
            for (var listener : listeners) {
                if (view == null) view = ClassicClip.view(animation, tick);
                listener.onEmotePlay(view, id);
            }
        });
        ClientEmoteEvents.EMOTE_PLAY.register((animation, tick, id) ->
                classic.invoker().onEmotePlay(animation, tick, id));
        return classic;
    }
}
