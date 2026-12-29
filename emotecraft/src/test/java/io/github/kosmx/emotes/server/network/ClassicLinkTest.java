// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.server.network;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.impl.event.Event;
import io.github.kosmx.emotes.api.events.client.ClientEmoteAPI;
import io.github.kosmx.emotes.api.events.client.ClientEmoteEvents;
import io.github.kosmx.emotes.api.events.server.ServerEmoteAPI;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import io.github.kosmx.emotes.api.proxy.INetworkInstance;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.compat.ClassicClip;
import io.github.kosmx.emotes.compat.ClassicPayload;
import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ClassicLinkTest {
    @Test void linkBothGenerationsWithoutInitializingMinecraft() throws ReflectiveOperationException {
        var lookup = MethodHandles.publicLookup();
        for (Class<?> side : new Class<?>[]{ClientEmoteEvents.class, ServerEmoteEvents.class}) {
            lookup.findStaticGetter(side, "EMOTE_PLAY", Event.class);
            lookup.findStaticGetter(side, "EMOTE_PLAY", com.zigythebird.playeranimcore.event.Event.class);
        }
        for (Class<?> clip : new Class<?>[]{KeyframeAnimation.class, Animation.class}) {
            lookup.findStatic(ClientEmoteAPI.class, "playEmote", MethodType.methodType(boolean.class, clip));
            lookup.findStatic(ServerEmoteAPI.class, "setPlayerPlayingEmote", MethodType.methodType(void.class, UUID.class, clip));
        }
    }

    @Test void mixinDescriptorsUseTheEntityAndNotTheConnection() throws ReflectiveOperationException {
        var type = AbstractServerEmotePlay.class;
        var lookup = MethodHandles.privateLookupIn(type, MethodHandles.lookup());
        lookup.findVirtual(type, "getPlayerNetworkInstance", MethodType.methodType(IServerNetworkInstance.class, Object.class));
        lookup.findVirtual(type, "getUUIDFromPlayer", MethodType.methodType(UUID.class, Object.class));
        lookup.findVirtual(type, "getPlayerFromUUID", MethodType.methodType(Object.class, UUID.class));
        lookup.findVirtual(type, "handleStreamEmote", MethodType.methodType(void.class, NetData.class, Object.class, INetworkInstance.class));
        lookup.findVirtual(type, "streamEmote", MethodType.methodType(void.class, NetData.class, Object.class, boolean.class, boolean.class));
        lookup.findVirtual(type, "sendForPlayer", MethodType.methodType(void.class, NetData.class, Object.class, UUID.class));
    }

    @Test void legacyTrackerPreservesTheOriginalClipAndTickAndCanStopIt() throws Throwable {
        var lookup = MethodHandles.publicLookup();
        var getter = lookup.findGetter(NetData.class, "emoteData", KeyframeAnimation.class);
        var packet = new NetData();
        try (var in = Files.newInputStream(Path.of("../pal/src/test/resources/fixtures/joints.json"))) {
            packet.emoteData = UniversalAnimLoader.loadAnimations(in).values().iterator().next();
        }
        packet.prepareClassicView(packet.emoteData, 4.25f);
        var clip = (KeyframeAnimation) getter.invokeExact(packet);
        assertEquals(packet.emoteData.uuid(), clip.getUuid());
        assertSame(packet.emoteData, ClassicClip.source(clip).animation());
        var tracker = new EmotePlayTracker(() -> 0L);
        tracker.setPlayedEmote(clip, true);
        assertTrue(tracker.isForced());
        assertSame(packet.emoteData, tracker.getPlayedEmote().left());
        assertEquals(4.25f, tracker.getPlayedEmote().right());
        tracker.setPlayedEmote((KeyframeAnimation) null, true);
        assertFalse(tracker.isForced());
        assertNull(tracker.getPlayedEmote());
        var copy = packet.copy();
        assertSame(packet.emoteData, copy.emoteData);
        assertNull((KeyframeAnimation) getter.invokeExact(copy));
    }

    @Test void aCanonicalServerClipWithTheSameIdReplacesTheRequestView() throws Exception {
        var packet = new NetData();
        try (var in = Files.newInputStream(Path.of("../pal/src/test/resources/fixtures/joints.json"))) {
            packet.emoteData = UniversalAnimLoader.loadAnimations(in).values().iterator().next();
        }
        Animation request = packet.emoteData;
        packet.prepareClassicView(request, 9.5f);
        var approved = new Animation(request.data(), 16, Animation.LoopType.PLAY_ONCE, request.boneAnimations(),
                request.keyFrames(), request.bones(), request.parents());
        packet.emoteData = approved;
        packet.prepareClassicView(approved, 0);
        var bound = ClassicClip.source(((ClassicPayload) packet).emoteData);
        assertSame(approved, bound.animation());
        assertEquals(0, bound.tick());
    }
}