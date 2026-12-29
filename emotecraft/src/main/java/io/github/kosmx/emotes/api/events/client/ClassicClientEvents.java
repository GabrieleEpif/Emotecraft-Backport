// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.api.events.client;

import dev.kosmx.playerAnim.core.impl.event.Event;
import io.github.kosmx.emotes.compat.ClassicClip;

/**
 * JVM field lookup uses both name and descriptor. A modern caller links to
 * the declared PAL field, while an old caller finds this inherited field.
 * Initialization and forwarding start only on the first old field access.
 */
public interface ClassicClientEvents {
    Event<ClientEmoteEvents.EmotePlayEvent> EMOTE_PLAY = connect();

    private static Event<ClientEmoteEvents.EmotePlayEvent> connect() {
        var classic = new Event<>(ClientEmoteEvents.EmotePlayEvent.class, listeners -> (animation, tick, id) -> {
            var view = ClassicClip.view(animation, tick);
            for (var listener : listeners) listener.onEmotePlay(view, id);
        });
        ClientEmoteEvents.EMOTE_PLAY.register((animation, tick, id) ->
                classic.invoker().onEmotePlay(animation, tick, id));
        return classic;
    }
}
