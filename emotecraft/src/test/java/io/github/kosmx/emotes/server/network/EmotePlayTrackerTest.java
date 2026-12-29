package io.github.kosmx.emotes.server.network;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import io.github.kosmx.emotes.server.serializer.type.impl.BinaryFormat;
import io.github.kosmx.emotes.server.serializer.type.EmoteSerializerException;
import org.junit.jupiter.api.Test;
import java.io.*;
import java.nio.file.*;
import java.util.concurrent.atomic.AtomicLong;
import static org.junit.jupiter.api.Assertions.*;

class EmotePlayTrackerTest {
    private static Animation joints() throws IOException {
        try (var in = Files.newInputStream(Path.of("../pal/src/test/resources/fixtures/joints.json"))) {
            return UniversalAnimLoader.loadAnimations(in).values().iterator().next();
        }
    }

    @Test void delayedViewerUsesOffsetAndReturnTick() throws Exception {
        var clock = new AtomicLong();
        var tracker = new EmotePlayTracker(clock::get);
        var a = joints();
        tracker.setPlayedEmote(new Animation(a.data(), 56, Animation.LoopType.returnToTickLoop(6),
                a.boneAnimations(), a.keyFrames(), a.bones(), a.parents()), true, 15);
        assertEquals(15F, tracker.getPlayedEmote().right());
        clock.set(102 * 50_000_000L);
        assertEquals(17F, tracker.getPlayedEmote().right());
        assertTrue(tracker.isForced());
        tracker.setPlayedEmote(null, false, 0);
        assertFalse(tracker.isForced());
        assertNull(tracker.getPlayedEmote());
    }

    @Test void customBinaryFilePreservesMetadata() throws Exception {
        var out = new ByteArrayOutputStream();
        var format = new BinaryFormat();
        var original = joints();
        format.write(original, out, "export.emotecraft");
        var copy = format.read(new ByteArrayInputStream(out.toByteArray()), "export.emotecraft").values().iterator().next();
        assertEquals(original.uuid(), copy.uuid());
        assertEquals(original.getNameOrId(), copy.getNameOrId());
        assertEquals(original.data().getRaw("author"), copy.data().getRaw("author"));
        assertEquals(original.boneAnimations(), copy.boneAnimations());
        assertTrue(copy.isPlayingAt(57));
        assertThrows(EmoteSerializerException.class, () -> format.read(new ByteArrayInputStream(new byte[5]), "bad.emotecraft"));
    }
}
