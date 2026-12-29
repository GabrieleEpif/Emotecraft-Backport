package io.github.kosmx.emotes.compat;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.keyframe.Keyframe;
import com.zigythebird.playeranimcore.animation.keyframe.KeyframeStack;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import com.zigythebird.playeranimcore.network.LegacyAnimationBinary;
import dev.kosmx.playerAnim.core.data.AnimationBinary;
import io.github.kosmx.emotes.common.network.EmotePacket;
import io.github.kosmx.emotes.common.network.PacketBound;
import io.github.kosmx.emotes.common.network.PacketConfig;
import io.github.kosmx.emotes.common.network.objects.EmoteDataPacket;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.redlance.mocha.parser.ast.FloatExpression;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ClassicBuiltinsTest {
    private static Animation stock(String name) throws IOException {
        try (var in = ClassicBuiltinsTest.class.getResourceAsStream("/assets/emotecraft/emotes/" + name + ".json")) {
            assertNotNull(in);
            return UniversalAnimLoader.loadAnimations(in).values().iterator().next();
        }
    }

    private static Animation modern(Animation source) {
        var buf = Unpooled.buffer();
        try {
            new EmotePacket.Builder().configureToStreamEmote(source).build().write(buf, PacketBound.SERVER);
            var received = new EmotePacket(buf, PacketBound.SERVER).data.emoteData;
            assertEquals(source.uuid(), received.uuid());
            assertEquals(source.boneAnimations(), received.boneAnimations());
            return received;
        } finally {
            buf.release();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"backflip", "twerk", "club_penguin_dance"})
    void legacyUploadAndForwardingFromModernServer(String name) throws IOException {
        var original = stock(name);
        for (var animation : new Animation[]{original, modern(original)}) {
            var packet = new EmotePacket.Builder().configureToStreamEmote(animation)
                    .setVersion(Map.of(PacketConfig.LEGACY_ANIMATION_FORMAT, (byte) 2)).build();
            packet.data.sizeLimit = 32701;
            packet.data.tick = 3;
            var buf = Unpooled.buffer();
            var raw = Unpooled.buffer();
            try {
                LegacyAnimationBinary.write(animation, raw, 2);
                var before = AnimationBinary.read(raw.nioBuffer(), 2);
                assertEquals(false, before.extraData.get("valid"));
                packet.write(buf, PacketBound.SERVER);
                assertSame(animation, packet.data.emoteData);
                assertEquals(1, buf.getByte(5));
                assertEquals(PacketConfig.LEGACY_ANIMATION_FORMAT, buf.getByte(6));
                assertEquals(2, buf.getByte(7));
                assertEquals(3, buf.getInt(12));
                var old = AnimationBinary.read(buf.nioBuffer(16, buf.readableBytes() - 16), 2);
                assertEquals(true, old.extraData.get("valid"));
                assertEquals(animation.uuid(), old.getUuid());
                assertEquals(before.nsfw, old.nsfw);
                assertEquals(before.beginTick, old.beginTick);
                assertEquals(before.endTick, old.endTick);
                assertEquals(before.stopTick, old.stopTick);
                assertEquals(before.isInfinite, old.isInfinite);
                assertEquals(before.returnToTick, old.returnToTick);
                var forwarded = AnimationBinary.write(old, ByteBuffer.allocate(32767), 2);
                assertTrue(forwarded.position() + 16 + 23 <= 32767);
                var viewer = AnimationBinary.read(forwarded.flip(), 2);
                assertEquals(true, viewer.extraData.get("valid"));
                assertEquals(old.getUuid(), viewer.getUuid());
                assertEquals(old.getUuid(), new EmotePacket(buf, PacketBound.CLIENT).data.emoteData.uuid());
            } finally {
                buf.release();
                raw.release();
            }
        }
        assertEquals(stock(name).boneAnimations(), original.boneAnimations());
    }

    @Test void otherClipsAndReusedIdsAreUntouched() throws IOException {
        var clap = stock("clap");
        assertSame(clap, ClassicBuiltins.forV2(clap));
        var flip = stock("backflip");
        var custom = new Animation(flip.data(), flip.length(), flip.loopType(), clap.boneAnimations(),
                flip.keyFrames(), flip.bones(), flip.parents());
        assertSame(custom, ClassicBuiltins.forV2(custom));
    }

    @Test void otherLegacyCodecsAreUnchanged() throws IOException {
        NetData data = new NetData();
        data.emoteData = stock("club_penguin_dance");
        for (byte version : new byte[]{1, 3, 4}) {
            var expected = Unpooled.buffer();
            var actual = Unpooled.buffer();
            try {
                expected.writeInt(0);
                LegacyAnimationBinary.write(data.emoteData, expected, version);
                new EmoteDataPacket().write(actual, data, version);
                assertEquals(expected, actual);
            } finally {
                actual.release();
                expected.release();
            }
        }
    }

    @Test void danceKeepsLoopAnchorsAndFollowsTheLimitedPose() throws IOException {
        var source = stock("club_penguin_dance");
        var wire = ClassicBuiltins.forV2(source);
        assertNotSame(source, wire);
        assertEquals(source.boneAnimations().keySet(), wire.boneAnimations().keySet());
        source.boneAnimations().forEach((name, bone) -> {
            var target = wire.boneAnimations().get(name);
            assertEquals(bone.bendKeyFrames(), target.bendKeyFrames());
            assertEquals(bone.scaleKeyFrames(), target.scaleKeyFrames());
            checkStack(bone.positionKeyFrames(), target.positionKeyFrames(), name.equals("body") ? 16 : 8, 0.005f);
            checkStack(bone.rotationKeyFrames(), target.rotationKeyFrames(), Float.MAX_VALUE, 0.001f);
        });
    }

    private static void checkStack(KeyframeStack source, KeyframeStack target, float limit, float tolerance) {
        checkAxis(source.xKeyframes(), target.xKeyframes(), limit, tolerance);
        checkAxis(source.yKeyframes(), target.yKeyframes(), limit, tolerance);
        checkAxis(source.zKeyframes(), target.zKeyframes(), limit, tolerance);
    }

    private static float value(Keyframe key) {
        return ((FloatExpression) key.endValue().get(0)).value();
    }

    private static void checkAxis(List<Keyframe> source, List<Keyframe> target, float limit, float tolerance) {
        if (source.isEmpty()) {
            assertTrue(target.isEmpty());
            return;
        }
        assertEquals(source.get(0).length(), target.get(0).length());
        assertEquals(source.get(1).length(), target.get(1).length());
        assertEquals(Keyframe.getLastKeyframeTime(source), Keyframe.getLastKeyframeTime(target));
        assertEquals(source.get(source.size() - 1).easingType(), target.get(target.size() - 1).easingType());
        int right = 0;
        float tick = 0, rightTick = target.get(0).length();
        for (int i = 0; i < source.size() - 1; i++) {
            tick += source.get(i).length();
            while (tick > rightTick) rightTick += target.get(++right).length();
            float actual = value(target.get(right));
            if (tick < rightTick) {
                float fraction = (rightTick - tick) / target.get(right).length();
                actual += fraction * (value(target.get(right - 1)) - actual);
            }
            float expected = Math.min(limit, Math.max(-limit, value(source.get(i))));
            assertEquals(expected, actual, tolerance + 0.000002f);
        }
    }
}
