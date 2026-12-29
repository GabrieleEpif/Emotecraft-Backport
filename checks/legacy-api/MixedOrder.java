import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import com.zigythebird.playeranimcore.event.Event;
import com.zigythebird.playeranimcore.event.EventResult;
import io.github.kosmx.emotes.api.events.client.ClientEmoteEvents;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import java.util.*;

// Compiled against Legacy.8. Each test drives the normal modern event publisher.
public final class MixedOrder {
    private static final UUID PLAYER = new UUID(1, 2), ID = new UUID(3, 4);
    private static final Animation CLIP = new Animation(new ExtraAnimationData(ExtraAnimationData.UUID_KEY, ID),
            1200, Animation.LoopType.PLAY_ONCE, Map.of(), new Animation.Keyframes(null, null, null), Map.of(), Map.of());
    private static final List<String> errors = new ArrayList<>();

    private static <T> Mixed227.Subscription bind(Event<T> event, T listener) {
        return new Mixed227.Subscription(() -> event.register(listener), () -> event.unregister(listener));
    }

    private static Mixed227.Subscription modern(String channel, EventResult result) {
        Runnable record = () -> Mixed227.calls.add("B");
        return switch (channel) {
            case "client-play" -> bind(ClientEmoteEvents.EMOTE_PLAY, (a, t, p) -> record.run());
            case "server-play" -> bind(ServerEmoteEvents.EMOTE_PLAY, (a, t, p) -> record.run());
            case "client-stop" -> bind(ClientEmoteEvents.EMOTE_STOP, (a, p) -> record.run());
            case "server-stop" -> bind(ServerEmoteEvents.EMOTE_STOP_BY_USER, (a, p) -> record.run());
            case "local-stop" -> bind(ClientEmoteEvents.LOCAL_EMOTE_STOP, record::run);
            case "client-verify" -> bind(ClientEmoteEvents.EMOTE_VERIFICATION, (a, p) -> { record.run(); return result; });
            case "server-verify" -> bind(ServerEmoteEvents.EMOTE_VERIFICATION, (a, p) -> { record.run(); return result; });
            default -> throw new AssertionError(channel);
        };
    }

    private static void expect(String channel, EventResult expected, String... calls) {
        Mixed227.calls.clear();
        Mixed227.views.clear();
        EventResult actual = EventResult.PASS;
        switch (channel) {
            case "client-play" -> ClientEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(CLIP, 3.25f, PLAYER);
            case "server-play" -> ServerEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(CLIP, 3.25f, PLAYER);
            case "client-stop" -> ClientEmoteEvents.EMOTE_STOP.invoker().onEmoteStop(ID, PLAYER);
            case "server-stop" -> ServerEmoteEvents.EMOTE_STOP_BY_USER.invoker().onStopEmote(ID, PLAYER);
            case "local-stop" -> ClientEmoteEvents.LOCAL_EMOTE_STOP.invoker().onEmoteStop();
            case "client-verify" -> actual = ClientEmoteEvents.EMOTE_VERIFICATION.invoker().verify(CLIP, PLAYER);
            case "server-verify" -> actual = ServerEmoteEvents.EMOTE_VERIFICATION.invoker().verify(CLIP, PLAYER);
            default -> throw new AssertionError(channel);
        }
        if (actual != expected || !Mixed227.calls.equals(List.of(calls)))
            errors.add(channel + " expected " + expected + List.of(calls) + ", got " + actual + Mixed227.calls);
    }

    private static void order(String channel) {
        var a = Mixed227.listener(channel, "A", "SUCCESS");
        var b = modern(channel, EventResult.PASS);
        var c = Mixed227.listener(channel, "C", "PASS");
        a.add();
        b.add();
        c.add();
        expect(channel, EventResult.PASS, "A", "B", "C");
        if (channel.endsWith("-play") || channel.endsWith("-verify")) {
            var views = Mixed227.views;
            if (views.size() != 2 || views.get(0) == null || views.get(0) != views.get(1))
                errors.add(channel + " must share a single legacy view across a modern listener");
        }
        c.remove();
        a.add();
        expect(channel, EventResult.PASS, "A", "B", "A");
        a.remove();
        expect(channel, EventResult.PASS, "B", "A");
        a.remove();
        a.remove();
        expect(channel, EventResult.PASS, "B");
        b.remove();
        expect(channel, EventResult.PASS);
    }

    private static void verification(String channel) {
        var first = modern(channel, EventResult.FAIL);
        var later = Mixed227.listener(channel, "C", "CONSUME");
        first.add();
        later.add();
        expect(channel, EventResult.FAIL, "B");
        first.remove();
        expect(channel, EventResult.SUCCESS, "C");
        later.remove();

        var a = Mixed227.listener(channel, "A", "SUCCESS");
        a.add();
        first.add();
        later.add();
        expect(channel, EventResult.FAIL, "A", "B");
        a.remove();
        first.remove();
        later.remove();

        var accept = modern(channel, EventResult.SUCCESS);
        var reject = Mixed227.listener(channel, "C", "FAIL");
        a.add();
        accept.add();
        reject.add();
        expect(channel, EventResult.SUCCESS, "A", "B");
        a.remove();
        accept.remove();
        reject.remove();
    }

    public static void run() {
        // Access to unrelated legacy fields must not reserve priority for later verifiers.
        for (String side : List.of("client", "server")) {
            var stop = Mixed227.listener(side + "-stop", "warmup", "PASS");
            stop.add();
            stop.remove();
        }
        for (String side : List.of("client", "server")) verification(side + "-verify");
        for (String channel : List.of("client-play", "server-play", "client-stop", "server-stop",
                "local-stop", "client-verify", "server-verify")) order(channel);
        Mixed227.equalStop().add();
        Mixed227.equalStop().remove();
        expect("local-stop", EventResult.PASS);
        if (!errors.isEmpty()) throw new AssertionError(String.join("\n", errors));
        System.out.println("PASS mixed registration, duplicate removal and verification precedence");
    }
}
