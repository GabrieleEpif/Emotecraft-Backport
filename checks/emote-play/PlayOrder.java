import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import io.github.kosmx.emotes.api.events.client.ClientEmoteEvents;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import java.util.*;
import java.util.function.Supplier;

// Compiled with the unmodified three-argument API before loading the candidate.
public final class PlayOrder {
    private static final float TICK = 3.25f;
    private static final List<String> calls = new ArrayList<>();

    private static void expect(String... order) {
        if (!calls.equals(List.of(order))) throw new AssertionError("Expected " + List.of(order) + ", got " + calls);
        calls.clear();
    }

    private static void checkSide(boolean client, String mode) {
        UUID player = new UUID(1, client ? 11 : 12);
        UUID id = new UUID(2, client ? 21 : 22);
        var data = new ExtraAnimationData(ExtraAnimationData.UUID_KEY, id);
        var clip = new Animation(data, 12, Animation.LoopType.PLAY_ONCE, Map.of(),
                new Animation.Keyframes(null, null, null), Map.of(), Map.of());

        Supplier<Runnable> legacy = () -> LegacyListener.subscribe(client, (actual, user) -> {
            if (!id.equals(actual) || !player.equals(user)) throw new AssertionError("Legacy callback arguments");
            calls.add("legacy");
        });
        ClientEmoteEvents.EmotePlayEvent modern = (actual, tick, user) -> {
            if (clip != actual || tick != TICK || !player.equals(user)) throw new AssertionError("Modern callback arguments");
            calls.add("modern");
        };
        ServerEmoteEvents.EmotePlayEvent server = modern::onEmotePlay;
        Runnable fire = () -> {
            if (client) ClientEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(clip, TICK, player);
            else ServerEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(clip, TICK, player);
        };

        boolean first = mode.equals("legacy-first");
        Runnable remove = first ? legacy.get() : null;
        if (client) ClientEmoteEvents.EMOTE_PLAY.register(modern);
        else ServerEmoteEvents.EMOTE_PLAY.register(server);
        if (mode.equals("baseline")) {
            try {
                legacy.get();
                throw new AssertionError("Baseline unexpectedly supports the legacy field");
            } catch (NoSuchFieldError expected) {
                if (!expected.getMessage().contains("EMOTE_PLAY")) throw expected;
            }
        } else {
            if (!first) remove = legacy.get();
            fire.run();
            if (first) expect("legacy", "modern");
            else expect("modern", "legacy");
            remove.run();
        }
        fire.run();
        expect("modern");
        if (client) ClientEmoteEvents.EMOTE_PLAY.unregister(modern);
        else ServerEmoteEvents.EMOTE_PLAY.unregister(server);
        fire.run();
        expect();
        if (!data.data().equals(Map.of(ExtraAnimationData.UUID_KEY, id))) throw new AssertionError("Metadata changed");
    }

    public static void run(String mode) {
        checkSide(true, mode);
        checkSide(false, mode);
        System.out.println("PASS " + mode + " (client and server)");
    }
}
