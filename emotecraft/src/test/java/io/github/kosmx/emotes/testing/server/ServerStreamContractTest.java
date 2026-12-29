package io.github.kosmx.emotes.testing.server;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import com.zigythebird.playeranimcore.event.EventResult;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import io.github.kosmx.emotes.api.proxy.AbstractNetworkInstance;
import io.github.kosmx.emotes.common.SerializableConfig;
import io.github.kosmx.emotes.common.network.EmotePacket;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.server.config.ConfigSerializer;
import io.github.kosmx.emotes.server.config.Serializer;
import io.github.kosmx.emotes.server.network.AbstractServerEmotePlay;
import io.github.kosmx.emotes.server.network.EmotePlayTracker;
import io.github.kosmx.emotes.server.network.IServerNetworkInstance;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ServerStreamContractTest {
    private static final UUID PLAYER = new UUID(7, 8);
    private final Animation clip = new Animation(new ExtraAnimationData(ExtraAnimationData.UUID_KEY, new UUID(1, 2)),
            200, Animation.LoopType.PLAY_ONCE, Map.of(), new Animation.Keyframes(null, null, null), Map.of(), Map.of());
    private Serializer<?> previous;

    @BeforeEach void useInMemoryConfig() {
        previous = Serializer.INSTANCE;
        Serializer.INSTANCE = new Serializer<>(new ConfigSerializer<>(SerializableConfig::new), SerializableConfig.class) {
            @Override public SerializableConfig readConfig(boolean force) { return new SerializableConfig(); }
        };
    }

    @AfterEach void restoreConfig() {
        Serializer.INSTANCE = previous;
    }

    private static class Peer extends AbstractNetworkInstance implements IServerNetworkInstance {
        final EmotePlayTracker tracker = new EmotePlayTracker();
        UUID stopped;
        @Override public EmotePlayTracker getEmoteTracker() { return tracker; }
        @Override public boolean isActive() { return true; }
        @Override public void sendMessage(EmotePacket.Builder packet, UUID target) throws IOException {
            stopped = packet.build().data.stopEmoteID;
        }
    }

    // Ordinary Legacy.8 subclass outside the network package. No entity adapter.
    private static class Server extends AbstractServerEmotePlay<Peer> {
        final Peer peer = new Peer();
        int requests, streams, broadcasts;
        UUID lastBroadcastStop;
        @Override protected UUID getUUIDFromPlayer(Peer source) { return PLAYER; }
        @Override protected Peer getPlayerFromUUID(UUID id) { return PLAYER.equals(id) ? peer : null; }
        @Override protected boolean doValidate() { return true; }
        @Override protected void sendForEveryoneElse(NetData data, Peer source) {
            broadcasts++;
            lastBroadcastStop = data.stopEmoteID;
        }
        void stop() { stopEmote(peer, null); }
        @Override protected void handleStreamEmote(NetData data, Peer sender) throws IOException {
            requests++;
            super.handleStreamEmote(data, sender);
        }
        @Override protected void streamEmote(NetData data, Peer source, boolean forced, boolean fromPlayer) {
            streams++;
            super.streamEmote(data, source, forced, fromPlayer);
        }
    }

    private EmotePacket request() {
        return new EmotePacket.Builder().configureToStreamEmote(clip).configureEmoteTick(2.5f).build();
    }

    @Test void peerOnlyOverridesRunOnceAndKeepThePalClip() throws IOException {
        var server = new Server();
        server.receiveMessage(request(), server.peer);
        assertEquals(1, server.requests);
        assertEquals(1, server.streams);
        assertEquals(1, server.broadcasts);
        assertSame(clip, server.peer.tracker.getPlayedEmote().left());
    }

    @Test void verificationStillRejectsBeforeBroadcast() throws IOException {
        var server = new Server();
        ServerEmoteEvents.EmoteVerifier deny = (animation, id) -> EventResult.FAIL;
        ServerEmoteEvents.EMOTE_VERIFICATION.register(deny);
        try {
            server.receiveMessage(request(), server.peer);
            assertEquals(1, server.requests);
            assertEquals(0, server.streams);
            assertEquals(0, server.broadcasts);
            assertEquals(clip.uuid(), server.peer.stopped);
            assertNull(server.peer.tracker.getPlayedEmote());
        } finally {
            ServerEmoteEvents.EMOTE_VERIFICATION.unregister(deny);
        }
    }

    @Test void synchronousStopCannotBeFollowedByTheCancelledStart() throws IOException {
        var server = new Server();
        ServerEmoteEvents.EmotePlayEvent cancel = (animation, tick, id) -> server.stop();
        ServerEmoteEvents.EMOTE_PLAY.register(cancel);
        try {
            server.receiveMessage(request(), server.peer);
            assertEquals(1, server.streams);
            assertEquals(1, server.broadcasts);
            assertEquals(clip.uuid(), server.lastBroadcastStop);
            assertEquals(clip.uuid(), server.peer.stopped);
            assertNull(server.peer.tracker.getPlayedEmote());
        } finally {
            ServerEmoteEvents.EMOTE_PLAY.unregister(cancel);
        }
    }

    @Test void entityBoundaryRejectsStaleConnections() throws IOException {
        Object entity = new Object();
        class EntityServer extends Server {
            @Override protected Peer getPlayerNetworkInstance(Object player) { return entity == player ? peer : null; }
            void deliver(Peer sender) throws IOException {
                super.handleStreamEmote(request().data, entity, sender);
            }
            @Override protected void streamEmote(NetData data, Peer source, boolean forced, boolean fromPlayer) {
                super.streamEmote(data, entity, forced, fromPlayer);
            }
        }
        var server = new EntityServer();
        server.deliver(new Peer());
        assertEquals(0, server.broadcasts);
        server.deliver(server.peer);
        assertEquals(1, server.broadcasts);
        assertSame(clip, server.peer.tracker.getPlayedEmote().left());
    }
}
