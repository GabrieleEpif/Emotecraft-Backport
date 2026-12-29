import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import io.github.kosmx.emotes.api.proxy.AbstractNetworkInstance;
import io.github.kosmx.emotes.common.SerializableConfig;
import io.github.kosmx.emotes.common.network.EmotePacket;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.server.config.ConfigSerializer;
import io.github.kosmx.emotes.server.config.Serializer;
import io.github.kosmx.emotes.server.network.*;
import java.io.IOException;
import java.util.*;

// Compile this extension against the original Legacy.8 API.
public final class PeerExtension extends AbstractServerEmotePlay<PeerExtension.Peer> {
    static final class Peer extends AbstractNetworkInstance implements IServerNetworkInstance {
        final EmotePlayTracker tracker = new EmotePlayTracker();
        public EmotePlayTracker getEmoteTracker() { return tracker; }
        public boolean isActive() { return true; }
    }

    private final Peer peer = new Peer();
    private final UUID player = new UUID(1, 2);
    private final List<String> calls = new ArrayList<>();

    @Override protected UUID getUUIDFromPlayer(Peer source) { return source == peer ? player : null; }
    @Override protected Peer getPlayerFromUUID(UUID id) { return player.equals(id) ? peer : null; }

    @Override protected void handleStreamEmote(NetData data, Peer source) throws IOException {
        calls.add("handle");
        super.handleStreamEmote(data, source);
        calls.add("handled");
    }

    @Override protected void streamEmote(NetData data, Peer source, boolean forced, boolean fromPlayer) {
        if (source != peer || forced || !fromPlayer) throw new AssertionError("Wrong stream arguments");
        calls.add("stream");
        super.streamEmote(data, source, forced, fromPlayer);
        calls.add("streamed");
    }

    @Override protected void sendForEveryoneElse(NetData data, Peer source) {
        if (source != peer || !player.equals(data.player)) throw new AssertionError("Wrong broadcast source");
        calls.add("broadcast");
    }

    public static void run() throws IOException {
        Serializer.INSTANCE = new Serializer<>(new ConfigSerializer<>(SerializableConfig::new), SerializableConfig.class) {
            @Override public SerializableConfig readConfig(boolean force) { return new SerializableConfig(); }
        };
        ((PeerExtension) INSTANCE).exercise();
    }

    private void exercise() throws IOException {
        var data = new ExtraAnimationData(ExtraAnimationData.UUID_KEY, new UUID(3, 4));
        var clip = new Animation(data, 1200, Animation.LoopType.PLAY_ONCE, Map.of(),
                new Animation.Keyframes(null, null, null), Map.of(), Map.of());
        ServerEmoteEvents.EMOTE_PLAY.register((actual, tick, user) -> {
            if (actual != clip || tick != 3.25f || !player.equals(user)) throw new AssertionError("Bad event");
            calls.add("event");
        });
        var packet = new EmotePacket.Builder().configureToStreamEmote(clip).configureEmoteTick(3.25f).build();
        receiveMessage(packet, peer);
        if (!calls.equals(List.of("handle", "stream", "event", "broadcast", "streamed", "handled")))
            throw new AssertionError("Unexpected call order " + calls);
        if (peer.tracker.getPlayedEmote().left() != clip) throw new AssertionError("Clip was not tracked");
        System.out.println("PASS " + calls);
    }
}
