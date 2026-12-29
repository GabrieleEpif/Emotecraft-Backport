// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.api.events.server;

import dev.kosmx.playerAnim.core.impl.event.Event;
import dev.kosmx.playerAnim.core.impl.event.EventResult;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import io.github.kosmx.emotes.compat.ClassicClip;
import io.github.kosmx.emotes.compat.ClassicEvent;

/**
 * JVM field lookup uses both name and descriptor. A modern caller links to
 * the declared PAL field, while an old caller finds this inherited field.
 * Forwarding starts on registration, never just by reading a field.
 */
public interface ClassicServerEvents {
    Event<ServerEmoteEvents.EmotePlayEvent> EMOTE_PLAY = connect();
    Event<ServerEmoteEvents.EmoteVerifier> EMOTE_VERIFICATION = verification();
    Event<ServerEmoteEvents.EmoteStopEvent> EMOTE_STOP_BY_USER = stops();

    private static Event<ServerEmoteEvents.EmoteStopEvent> stops() {
        return new ClassicEvent<>(ServerEmoteEvents.EmoteStopEvent.class, listeners -> (clip, player) -> {
            for (var listener : listeners) listener.onStopEmote(clip, player);
        }, ServerEmoteEvents.EMOTE_STOP_BY_USER, listener -> listener::onStopEmote);
    }

    private static Event<ServerEmoteEvents.EmoteVerifier> verification() {
        return new ClassicEvent<>(ServerEmoteEvents.EmoteVerifier.class, listeners -> (animation, id) -> {
            KeyframeAnimation clip = null;
            for (var listener : listeners) {
                if (clip == null) clip = ClassicClip.view(animation, 0);
                var result = listener.verify(clip, id);
                if (result == EventResult.FAIL) return com.zigythebird.playeranimcore.event.EventResult.FAIL;
                // In 2.2.7 SUCCESS continues verification. Only CONSUME short-circuits it.
                if (result == EventResult.CONSUME) return com.zigythebird.playeranimcore.event.EventResult.SUCCESS;
            }
            return com.zigythebird.playeranimcore.event.EventResult.PASS;
        }, ServerEmoteEvents.EMOTE_VERIFICATION, listener -> (ServerEmoteEvents.ClassicVerifier) listener::verify);
    }

    private static Event<ServerEmoteEvents.EmotePlayEvent> connect() {
        return new ClassicEvent<>(ServerEmoteEvents.EmotePlayEvent.class, listeners -> (animation, tick, id) -> {
            KeyframeAnimation view = null;
            for (var listener : listeners) {
                if (view == null) view = ClassicClip.view(animation, tick);
                listener.onEmotePlay(view, id);
            }
        }, ServerEmoteEvents.EMOTE_PLAY, listener -> (ServerEmoteEvents.ClassicPlay) listener::onEmotePlay);
    }
}
