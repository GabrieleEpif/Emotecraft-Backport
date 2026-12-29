import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.impl.event.EventResult;
import dev.kosmx.playerAnim.core.util.Ease;
import io.github.kosmx.emotes.api.events.client.*;
import io.github.kosmx.emotes.api.events.server.*;
import io.github.kosmx.emotes.server.network.EmotePlayTracker;
import java.util.*;

// Compiled with 2.2.7 build 50 and Player Animator 1.0.2 only.
final class Consumer227 {
    static final UUID PLAYER = new UUID(1, 2), ID = new UUID(3, 4);
    static final List<String> calls = new ArrayList<>();
    static String result;
    private static KeyframeAnimation external;

    static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static void clip(KeyframeAnimation clip) {
        check(clip != null && ID.equals(clip.getUuid()), "Clip identity");
        check(clip.getPart("head").pitch.length() >= 2, "Missing external keyframes");
    }

    static void register() {
        ClientEmoteEvents.EMOTE_STOP.register((id, player) -> stop("client", id, player));
        ServerEmoteEvents.EMOTE_STOP_BY_USER.register((id, player) -> stop("server", id, player));
        ClientEmoteEvents.LOCAL_EMOTE_STOP.register(() -> calls.add("local"));
        ClientEmoteEvents.EMOTE_VERIFICATION.register((a, p) -> verify("client", a, p));
        ServerEmoteEvents.EMOTE_VERIFICATION.register((a, p) -> verify("server", a, p));
        ClientEmoteEvents.EMOTE_VERIFICATION.register((a, p) -> next());
        ServerEmoteEvents.EMOTE_VERIFICATION.register((a, p) -> next());
    }

    private static void stop(String side, UUID id, UUID player) {
        check(ID.equals(id) && PLAYER.equals(player), "Stop arguments");
        calls.add(side);
    }

    private static EventResult verify(String side, KeyframeAnimation animation, UUID player) {
        clip(animation);
        check(PLAYER.equals(player), "Verification player");
        calls.add(side);
        return EventResult.valueOf(result);
    }

    private static EventResult next() {
        calls.add("old-tail");
        return EventResult.PASS;
    }

    static void invokeLegacy(String side) {
        calls.clear();
        var actual = side.equals("client") ? ClientEmoteEvents.EMOTE_VERIFICATION.invoker().verify(external, PLAYER)
                : ServerEmoteEvents.EMOTE_VERIFICATION.invoker().verify(external, PLAYER);
        var expected = result.equals("SUCCESS") ? EventResult.PASS : EventResult.valueOf(result);
        var order = expected == EventResult.PASS ? List.of(side, "old-tail") : List.of(side);
        check(actual == expected && calls.equals(order), "Legacy verifier " + side + " " + result);
    }

    static void playback() {
        var builder = new KeyframeAnimation.AnimationBuilder(AnimationFormat.BINARY);
        builder.setUuid(ID);
        builder.endTick = 1200;
        builder.stopTick = 1201;
        builder.head.pitch.addKeyFrame(0, 0, Ease.LINEAR);
        builder.head.pitch.addKeyFrame(10, 0.3f, Ease.LINEAR);
        external = builder.build();
        check(ClientEmoteAPI.playEmote(external), "Client play");
        ServerEmoteAPI.forcePlayEmote(PLAYER, external);
        check(ServerEmoteAPI.isForcedEmote(PLAYER), "Force play");
        var playing = ServerEmoteAPI.getPlayedEmote(PLAYER);
        clip(playing.getLeft());
        check(playing.getRight() == 3, "Legacy server tick");
        ServerEmoteAPI.playEmote(PLAYER, external, false);
        check(!ServerEmoteAPI.isForcedEmote(PLAYER), "Ordinary play");
        clip(ServerEmoteAPI.getPlayedEmote(PLAYER).getLeft());
        ServerEmoteAPI.setPlayerPlayingEmote(PLAYER, null);
        check(ServerEmoteAPI.getPlayedEmote(PLAYER) == null, "Server stop");

        var tracker = new EmotePlayTracker();
        tracker.setPlayedEmote(external, true);
        var tracked = tracker.getPlayedEmote();
        clip(tracked.getLeft());
        check(tracked.getRight() >= 0 && tracker.isForced(), "Legacy tracker pair");
        tracker.setPlayedEmote(null, false);
        check(tracker.getPlayedEmote() == null && !tracker.isForced(), "Tracker stop");
    }

    static void library(UUID hidden) throws Exception {
        clip(ServerEmoteAPI.getEmote(ID));
        clip(ServerEmoteAPI.getPublicEmotes().get(ID));
        var all = ServerEmoteAPI.getLoadedEmotes();
        clip(all.get(ID));
        check(all.containsKey(hidden) && ServerEmoteAPI.getHiddenEmotes().containsKey(hidden)
                && !ServerEmoteAPI.getPublicEmotes().containsKey(hidden), "Library visibility");
        all.clear();
        clip(ServerEmoteAPI.getEmote(ID));
        try (var in = Consumer227.class.getResourceAsStream("/assets/emotecraft/emotes/waving.json")) {
            var parsed = ServerEmoteAPI.deserializeEmote(in, "waving", "json");
            check(parsed.size() == 1 && parsed.get(0).getUuid() != null, "Legacy JSON reader");
        }
    }

    static void clientList() {
        var catalog = ClientEmoteAPI.clientEmoteList();
        clip(catalog.iterator().next());
        clip(ClientEmoteAPI.clientEmoteList().iterator().next());
    }

    static void stopOnPlay() {
        calls.clear();
        ClientEmoteEvents.EMOTE_PLAY.register((animation, user) -> {
            clip(animation);
            check(PLAYER.equals(user) && ClientEmoteAPI.playEmote(null), "Client stop during play");
            calls.add("client-play");
        });
        ServerEmoteEvents.EMOTE_PLAY.register((animation, user) -> {
            clip(animation);
            check(PLAYER.equals(user), "Server player");
            calls.add("server-play");
            ServerEmoteAPI.setPlayerPlayingEmote(user, null);
        });
    }

    static void startAndExpectStop() {
        ServerEmoteAPI.playEmote(PLAYER, external, false);
        check(ServerEmoteAPI.getPlayedEmote(PLAYER) == null, "Stopped clip still active");
        check(calls.equals(List.of("client-play", "server-play", "server", "stop-others", "stop-self")),
                "Stop during play " + calls);
    }
}
