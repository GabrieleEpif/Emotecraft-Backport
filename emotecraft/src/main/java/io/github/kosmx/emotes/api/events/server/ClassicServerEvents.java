// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.api.events.server;

import dev.kosmx.playerAnim.core.impl.event.Event;
import io.github.kosmx.emotes.compat.ClassicClip;

/**
 * JVM field lookup uses both name and descriptor. A modern caller links to
 * the declared PAL field, while an old caller finds this inherited field.
 * Initialization and forwarding start only on the first old field access.
 */
public interface ClassicServerEvents {
    Event<ServerEmoteEvents.EmotePlayEvent> EMOTE_PLAY = connect();

    private static Event<ServerEmoteEvents.EmotePlayEvent> connect() {
        var classic = new Event<>(ServerEmoteEvents.EmotePlayEvent.class, listeners -> (animation, tick, id) -> {
            var view = ClassicClip.view(animation, tick);
            for (var listener : listeners) listener.onEmotePlay(view, id);
        });
        ServerEmoteEvents.EMOTE_PLAY.register((animation, tick, id) ->
                classic.invoker().onEmotePlay(animation, tick, id));
        return classic;
    }
}
