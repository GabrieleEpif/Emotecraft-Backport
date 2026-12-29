import dev.kosmx.playerAnim.core.impl.event.Event;
import dev.kosmx.playerAnim.core.impl.event.EventResult;
import io.github.kosmx.emotes.api.events.client.ClientEmoteEvents;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import java.util.*;

// Compile only against 2.2.7. Reuse the same object on repeated registration.
final class Mixed227 {
    static final List<String> calls = new ArrayList<>();
    static final List<Object> views = new ArrayList<>();
    record Subscription(Runnable subscribe, Runnable unsubscribe) {
        void add() { subscribe.run(); }
        void remove() { unsubscribe.run(); }
    }

    private static <T> Subscription bind(Event<T> event, T listener) {
        return new Subscription(() -> event.register(listener), () -> event.unregister(listener));
    }

    static Subscription listener(String channel, String tag, String result) {
        return switch (channel) {
            case "client-play" -> bind(ClientEmoteEvents.EMOTE_PLAY, (a, p) -> { views.add(a); calls.add(tag); });
            case "server-play" -> bind(ServerEmoteEvents.EMOTE_PLAY, (a, p) -> { views.add(a); calls.add(tag); });
            case "client-stop" -> bind(ClientEmoteEvents.EMOTE_STOP, (a, p) -> calls.add(tag));
            case "server-stop" -> bind(ServerEmoteEvents.EMOTE_STOP_BY_USER, (a, p) -> calls.add(tag));
            case "local-stop" -> bind(ClientEmoteEvents.LOCAL_EMOTE_STOP, () -> calls.add(tag));
            case "client-verify" -> bind(ClientEmoteEvents.EMOTE_VERIFICATION, (a, p) -> {
                views.add(a);
                calls.add(tag);
                return EventResult.valueOf(result);
            });
            case "server-verify" -> bind(ServerEmoteEvents.EMOTE_VERIFICATION, (a, p) -> {
                views.add(a);
                calls.add(tag);
                return EventResult.valueOf(result);
            });
            default -> throw new AssertionError(channel);
        };
    }

    // Removing an equivalent instance should remove the first matching registration.
    private record EqualStop(String key) implements ClientEmoteEvents.LocalEmoteStopEvent {
        public void onEmoteStop() { calls.add(key); }
    }

    static Subscription equalStop() {
        return bind(ClientEmoteEvents.LOCAL_EMOTE_STOP, new EqualStop("equal"));
    }
}
