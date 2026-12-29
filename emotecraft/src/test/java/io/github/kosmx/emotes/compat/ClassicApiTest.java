package io.github.kosmx.emotes.compat;

import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import io.github.kosmx.emotes.api.events.server.ServerEmoteAPI;
import io.github.kosmx.emotes.common.network.objects.EmoteDataPacket;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.common.network.objects.NewAnimPacket;
import io.github.kosmx.emotes.server.network.EmotePlayTracker;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.nio.ByteBuffer;
import java.util.UUID;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ClassicApiTest {
    private static final UUID ID = new UUID(7, 42);

    static KeyframeAnimation external(boolean loop) {
        var b = new KeyframeAnimation.AnimationBuilder(AnimationFormat.BINARY);
        b.setUuid(ID);
        b.beginTick = 2;
        b.endTick = 38;
        b.stopTick = 42;
        b.isLooped = loop;
        b.returnTick = loop ? 6 : 0;
        b.isEasingBefore = loop;
        b.setName("example");
        b.setAuthor("test");
        b.setDescription("API test");
        b.head.pitch.addKeyFrame(2, 0.1f, Ease.INQUAD);
        b.head.pitch.addKeyFrame(18, 0.5f, Ease.OUTQUAD);
        b.body.y.addKeyFrame(4, 0.25f, Ease.LINEAR);
        b.leftArm.x.addKeyFrame(6, 6.25f, Ease.LINEAR);
        b.leftArm.bend.addKeyFrame(9, 0.5f, Ease.LINEAR);
        b.rightItem.z.addKeyFrame(8, 0.75f, Ease.LINEAR);
        return b.build();
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void externalClipsRetainMotionTimingAndMetadata(boolean loop) {
        var original = external(loop);
        var icon = ByteBuffer.wrap(new byte[]{1, 2, 3});
        original.extraData.put("iconData", icon);
        original.extraData.put("isBuiltin", true);
        original.extraData.put("previewTick", 12);
        var source = ClassicClip.source(original);
        var pal = source.animation();
        assertEquals(0, source.tick());
        assertEquals(ID, pal.uuid());
        assertEquals(loop ? 38 : 42, pal.length());
        assertEquals(2f, pal.data().getRaw(ExtraAnimationData.BEGIN_TICK_KEY));
        assertEquals(38f, pal.data().getRaw(ExtraAnimationData.END_TICK_KEY));
        assertEquals(loop, pal.loopType().shouldPlayAgain(null, pal));
        assertEquals(loop ? 5 : 0, pal.loopType().restartFromTick(null, pal));
        assertEquals("example", pal.data().getRaw("name"));
        assertEquals("test", pal.data().getRaw("author"));
        assertEquals("API test", pal.data().getRaw("description"));
        assertEquals(12f, pal.data().getRaw("previewTick"));
        assertNull(pal.data().getRaw("isBuiltin"));
        pal.data().getBinary("iconData").get();
        assertEquals(0, icon.position());
        var view = ClassicClip.view(pal, 4.25f);
        assertEquals(original.isEasingBefore, view.isEasingBefore);
        assertEquals(original.isInfinite, view.isInfinite);
        assertEquals(original.beginTick, view.beginTick);
        assertEquals(original.endTick, view.endTick);
        assertEquals(original.returnToTick, view.returnToTick);
        assertEquals(original.stopTick, view.stopTick);
        check(original.getPart("head").pitch, view.getPart("head").pitch);
        check(original.getPart("body").y, view.getPart("body").y);
        check(original.getPart("leftArm").x, view.getPart("leftArm").x);
        check(original.getPart("leftArm").bend, view.getPart("leftArm").bend);
        check(original.getPart("rightItem").z, view.getPart("rightItem").z);
        assertSame(pal, ClassicClip.source(view).animation());
        assertEquals(4.25f, ClassicClip.source(view).tick());
    }

    private static void check(KeyframeAnimation.StateCollection.State a, KeyframeAnimation.StateCollection.State b) {
        assertTrue(a.length() > 0);
        assertEquals(a.length(), b.length());
        for (int i = 0; i < a.length(); i++) {
            var left = a.getKeyFrames().get(i);
            var right = b.getKeyFrames().get(i);
            assertEquals(left.tick, right.tick);
            assertEquals(left.value, right.value, 0.00001f);
            assertEquals(left.ease, right.ease);
        }
    }

    @Test void bothPairReturnDescriptorsResolve() throws Throwable {
        var lookup = MethodHandles.publicLookup();
        var legacy = dev.kosmx.playerAnim.core.util.Pair.class;
        var modern = it.unimi.dsi.fastutil.Pair.class;
        for (var pair : new Class<?>[]{legacy, modern}) {
            lookup.findStatic(ServerEmoteAPI.class, "getPlayedEmote", MethodType.methodType(pair, UUID.class));
            lookup.findVirtual(EmotePlayTracker.class, "getPlayedEmote", MethodType.methodType(pair));
        }
        var tracker = new EmotePlayTracker();
        tracker.setPlayedEmote(external(true), true);
        var handle = lookup.findVirtual(EmotePlayTracker.class, "getPlayedEmote", MethodType.methodType(legacy));
        var old = (dev.kosmx.playerAnim.core.util.Pair<?, ?>) handle.invoke(tracker);
        assertEquals(ID, ((KeyframeAnimation) old.getLeft()).getUuid());
        assertInstanceOf(Integer.class, old.getRight());
        assertTrue(tracker.isForced());
        tracker.setPlayedEmote((KeyframeAnimation) null, false);
        assertNull(handle.invoke(tracker));
    }

    @Test void repeatedAccessReusesLocalViewsAndRefreshesTheTick() {
        var pal = ClassicClip.source(external(false)).animation();
        var list = ClassicCatalog.views(List.of(pal));
        var view = list.get(0);
        var payload = new ClassicPayload() {};
        payload.prepareClassicView(pal, 0);
        var original = payload.emoteData;
        for (int i = 0; i < 10_000; i++) {
            assertSame(view, list.get(0));
            assertSame(pal, ClassicClip.source(view).animation());
            payload.prepareClassicView(pal, 0);
            assertSame(original, payload.emoteData);
        }
        payload.prepareClassicView(pal, 4.5f);
        assertNotSame(original, payload.emoteData);
        assertEquals(4.5f, ClassicClip.source(payload.emoteData).tick());
        payload.prepareClassicView(null, 0);
        assertNull(payload.emoteData);
    }

    @Test void externalTimingAndContentFlagSurviveLegacyRelay() {
        var builder = external(true).mutableCopy();
        builder.nsfw = true;
        builder.returnTick = 0;
        var old = builder.build();
        var pal = ClassicClip.source(old).animation();
        var again = ClassicClip.view(pal, 0);
        assertTrue(again.nsfw);
        assertEquals(old.returnToTick, again.returnToTick);
        assertEquals(old.stopTick, again.stopTick);
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void editsToACopiedViewDoNotRevertToThePreviousClip(boolean newId) {
        var first = ClassicClip.source(external(false)).animation();
        var view = ClassicClip.view(first, 4.25f);
        var builder = view.mutableCopy();
        var id = newId ? new UUID(8, 77) : ID;
        builder.setUuid(id);
        builder.head.pitch.addKeyFrame(25, 0.6f, Ease.LINEAR);
        var edited = builder.build();
        var current = ClassicClip.source(edited);
        assertNotSame(first, current.animation());
        assertEquals(id, current.animation().uuid());
        assertEquals(0, current.tick());
        check(edited.getPart("head").pitch, ClassicClip.view(current.animation(), 0).getPart("head").pitch);
        assertSame(first, ClassicClip.source(view).animation());
    }

    @ParameterizedTest @ValueSource(booleans = {true, false})
    void modernRelayKeepsTheLastKeyForHistoricalListeners(boolean easeBefore) {
        var original = external(easeBefore);
        var packet = new NewAnimPacket();
        var send = new NetData();
        send.tick = 2.5f;
        send.emoteData = ClassicClip.source(original).animation();
        var receive = new NetData();
        var bytes = Unpooled.buffer();
        try {
            packet.write(bytes, send, packet.getVer());
            packet.read(bytes, receive, packet.getVer());
            assertFalse(bytes.isReadable());
            assertEquals(2.5f, receive.tick);
            var view = ClassicClip.view(receive.emoteData, receive.tick);
            assertEquals(ID, view.getUuid());
            assertEquals(easeBefore, view.isEasingBefore);
            check(original.getPart("head").pitch, view.getPart("head").pitch);
        } finally {
            bytes.release();
        }
    }

    @ParameterizedTest @ValueSource(ints = {0, 1, 6})
    void v2ForwardingPreservesDistinctLoopHeaders(int restart) throws Exception {
        var builder = external(true).mutableCopy();
        builder.returnTick = restart;
        builder.nsfw = true;
        var original = builder.build();
        var packet = new EmoteDataPacket();
        var send = new NetData();
        send.tick = 3;
        send.emoteData = ClassicClip.source(original).animation();
        var receive = new NetData();
        var bytes = Unpooled.buffer();
        try {
            bytes.writeZero(7).skipBytes(7);
            packet.write(bytes, send, (byte) 2);
            packet.read(bytes, receive, (byte) 2);
            assertTrue(receive.valid);
            assertFalse(bytes.isReadable());
            assertEquals(3, receive.tick);
            packet.write(bytes, receive, (byte) 2);
            assertEquals(3, bytes.readInt());
            var old = dev.kosmx.playerAnim.core.data.AnimationBinary.read(bytes.nioBuffer(), 2);
            assertEquals(original.getUuid(), old.getUuid());
            assertEquals(original.stopTick, old.stopTick);
            assertEquals(restart, old.returnToTick);
            assertTrue(old.nsfw);
        } finally {
            bytes.release();
        }
    }
}
