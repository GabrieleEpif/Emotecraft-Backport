package com.vorian;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.loading.AnimationLimits;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import com.zigythebird.playeranimcore.network.AnimationBinary;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;
import org.redlance.mocha.parser.util.network.ProtocolUtils;
import org.redlance.mocha.parser.util.network.VarIntUtils;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class AnimationLimitsTest {
    private static Animation read(Path path) throws Exception {
        try (var input = Files.newInputStream(path)) {
            var results = UniversalAnimLoader.loadAnimations(input);
            assertEquals(1, results.size(), path.toString());
            return results.values().iterator().next();
        }
    }

    @Test void builtinAndCustomAnimationsRoundTrip() throws Exception {
        for (String folder : List.of("../emotecraft/src/main/resources/assets/emotecraft/emotes", "src/test/resources/fixtures")) {
            try (var paths = Files.newDirectoryStream(Path.of(folder), "*.json")) {
                for (Path path : paths) {
                    var anim = read(path);
                    var buf = Unpooled.buffer();
                    try {
                        AnimationBinary.write(buf, AnimationBinary.CURRENT_VERSION, anim);
                        var copy = AnimationBinary.read(buf, AnimationBinary.CURRENT_VERSION);
                        assertEquals(anim.uuid(), copy.uuid());
                        assertEquals(anim.length(), copy.length());
                        assertEquals(anim.boneAnimations(), copy.boneAnimations(), path.toString());
                        assertEquals(anim.isPlayingAt(anim.length()+1), copy.isPlayingAt(copy.length()+1));
                        assertEquals(0, buf.readableBytes());
                        assertTrue(copy.isPlayingAt(0));
                    } finally {
                        buf.release();
                    }
                }
            }
        }
    }

    @Test void rejectCyclicParents() throws Exception {
        var anim = read(Path.of("src/test/resources/fixtures/joints.json"));
        anim.parents().put("a", "b");
        anim.parents().put("b", "a");
        assertThrows(IllegalArgumentException.class, () -> AnimationLimits.check(anim));
    }

    @Test void rejectExcessiveListBeforeAllocation() {
        var buf = Unpooled.buffer();
        try {
            VarIntUtils.writeVarInt(buf, 1000000);
            assertThrows(IllegalArgumentException.class, () -> ProtocolUtils.readList(buf, ProtocolUtils::readString));
        } finally {
            buf.release();
        }
    }

    @Test void rejectTruncatedOrNonFiniteBinary() throws Exception {
        var buf = Unpooled.buffer();
        try {
            var anim = read(Path.of("src/test/resources/fixtures/joints.json"));
            AnimationBinary.write(buf, AnimationBinary.CURRENT_VERSION, anim);
            buf.setFloat(0, Float.NaN);
            assertThrows(IllegalArgumentException.class, () -> AnimationBinary.read(buf, AnimationBinary.CURRENT_VERSION));
            buf.clear().writeByte(0);
            assertThrows(IndexOutOfBoundsException.class, () -> AnimationBinary.read(buf, AnimationBinary.CURRENT_VERSION));
        } finally {
            buf.release();
        }
    }
}
