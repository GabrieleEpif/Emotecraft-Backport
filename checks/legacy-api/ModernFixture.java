import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.event.EventResult;
import io.github.kosmx.emotes.api.events.client.*;
import io.github.kosmx.emotes.api.events.server.*;
import io.github.kosmx.emotes.server.serializer.UniversalEmoteSerializer;
import io.github.kosmx.emotes.common.SerializableConfig;
import io.github.kosmx.emotes.server.config.ConfigSerializer;
import io.github.kosmx.emotes.server.config.Serializer;
import io.github.kosmx.emotes.api.proxy.AbstractNetworkInstance;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.server.network.*;
import it.unimi.dsi.fastutil.Pair;
import java.util.*;

// Providers and event publishers compiled with the unmodified Legacy.8 API.
public final class ModernFixture {
    private static Animation client;
    private static boolean checkStops;

    public static final class Client extends ClientEmoteAPI {
        @Override protected boolean playEmoteImpl(Animation clip, float tick) { client = clip; return true; }
        @Override protected Collection<Animation> clientEmoteListImpl() { return List.of(client); }
    }

    static final class Peer extends AbstractNetworkInstance implements IServerNetworkInstance {
        final EmotePlayTracker tracker = new EmotePlayTracker();
        public EmotePlayTracker getEmoteTracker() { return tracker; }
        public boolean isActive() { return true; }
    }

    public static final class Server extends AbstractServerEmotePlay<Peer> {
        private final Peer peer = new Peer();
        @Override protected UUID getUUIDFromPlayer(Peer source) { return Consumer227.PLAYER; }
        @Override protected Peer getPlayerFromUUID(UUID id) { return Consumer227.PLAYER.equals(id) ? peer : null; }
        @Override protected Pair<Animation, Float> getPlayedEmoteImpl(UUID player) {
            var active = super.getPlayedEmoteImpl(player);
            return active == null ? null : Pair.of(active.left(), 3.75f);
        }
        @Override protected void sendForEveryoneElse(NetData data, Peer from) { capture(data, false); }
        @Override protected void sendForPlayer(NetData data, Peer from, Peer to) { capture(data, true); }

        private void capture(NetData data, boolean self) {
            if (!checkStops) return;
            Consumer227.check(Consumer227.ID.equals(data.stopEmoteID) && data.emoteData == null
                    && data.isForced == self && Consumer227.PLAYER.equals(data.player), "Unexpected packet after stop");
            Consumer227.calls.add(self ? "stop-self" : "stop-others");
        }
    }

    private static EventResult tail() {
        Consumer227.calls.add("modern-tail");
        return EventResult.PASS;
    }

    private static void events() {
        Consumer227.register();
        var player = Consumer227.PLAYER;
        var id = Consumer227.ID;
        ClientEmoteEvents.EMOTE_STOP.invoker().onEmoteStop(id, player);
        ServerEmoteEvents.EMOTE_STOP_BY_USER.invoker().onStopEmote(id, player);
        ClientEmoteEvents.LOCAL_EMOTE_STOP.invoker().onEmoteStop();
        Consumer227.check(Consumer227.calls.equals(List.of("client", "server", "local")), "Stop order");
        ClientEmoteEvents.EMOTE_VERIFICATION.register((a, p) -> tail());
        ServerEmoteEvents.EMOTE_VERIFICATION.register((a, p) -> tail());
        for (String side : List.of("client", "server")) {
            for (String result : List.of("FAIL", "SUCCESS", "CONSUME", "PASS")) {
                Consumer227.calls.clear();
                Consumer227.result = result;
                var actual = side.equals("client") ? ClientEmoteEvents.EMOTE_VERIFICATION.invoker().verify(client, player)
                        : ServerEmoteEvents.EMOTE_VERIFICATION.invoker().verify(client, player);
                var expected = switch (result) {
                    case "FAIL" -> EventResult.FAIL;
                    case "CONSUME" -> EventResult.SUCCESS;
                    default -> EventResult.PASS;
                };
                var order = expected == EventResult.PASS ? List.of(side, "old-tail", "modern-tail") : List.of(side);
                Consumer227.check(actual == expected && Consumer227.calls.equals(order),
                        side + " " + result + " returned " + actual + " " + Consumer227.calls);
                Consumer227.invokeLegacy(side);
            }
        }
        System.out.println("PASS stop and verification events on both sides");
    }

    public static void run() throws Exception {
        Consumer227.playback();
        Consumer227.check(client.uuid().equals(Consumer227.ID), "Playback state");
        System.out.println("PASS external playback, forced playback, old server and tracker pairs");
        events();
        Serializer.INSTANCE = new Serializer<>(new ConfigSerializer<>(SerializableConfig::new), SerializableConfig.class) {
            @Override public SerializableConfig readConfig(boolean force) { return new SerializableConfig(); }
        };
        var library = UniversalEmoteSerializer.readLibrary(true, false, null, () -> false);
        library.shared().put(client.uuid(), client);
        UniversalEmoteSerializer.install(library);
        Consumer227.library(library.hidden().keySet().iterator().next());
        System.out.println("PASS library queries and JSON loading");
        Consumer227.check(ClientEmoteAPI.clientEmoteList().iterator().next() == client, "Modern list");
        Consumer227.clientList();
        System.out.println("PASS typed client collections");
        Consumer227.stopOnPlay();
        ClientEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(client, 0, Consumer227.PLAYER);
        Consumer227.check(client == null, "Client did not stop");
        checkStops = true;
        Consumer227.startAndExpectStop();
        System.out.println("PASS synchronous stop with no stale server start");
    }
}
