package io.github.kosmx.emotes.compat;

import com.zigythebird.playeranimcore.animation.Animation;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.AbstractList;
import java.util.Collection;
import java.util.List;

/**
 * Both generations compiled clientEmoteList() as ()Collection. The JVM has
 * no return descriptor to select. Classify only unambiguous legacy callers
 * on their first catalog request and prefer PAL when the type is unknown.
 */
public final class ClassicCatalog {
    private ClassicCatalog() {}

    private static final ClassValue<Boolean> LEGACY = new ClassValue<>() {
        @Override protected Boolean computeValue(Class<?> caller) {
            String path = "/" + caller.getName().replace('.', '/') + ".class";
            try (var stream = caller.getResourceAsStream(path)) {
                if (stream == null) return false;
                byte[] bytes = stream.readNBytes(2 * 1024 * 1024);
                if (stream.read() != -1) return false;
                String constants = new String(bytes, StandardCharsets.ISO_8859_1);
                return constants.contains("dev/kosmx/playerAnim/core/data/KeyframeAnimation")
                        && !constants.contains("com/zigythebird/playeranimcore/animation/Animation");
            } catch (IOException | SecurityException inaccessible) {
                return false;
            }
        }
    };

    public static boolean expectsLegacy(Class<?> caller) {
        return LEGACY.get(caller);
    }

    /** The snapshot owns its lazy conversions. No player or global clip cache. */
    public static List<KeyframeAnimation> views(Collection<Animation> animations) {
        var clips = List.copyOf(animations);
        return new AbstractList<>() {
            private final KeyframeAnimation[] values = new KeyframeAnimation[clips.size()];
            @Override public int size() { return values.length; }
            @Override public KeyframeAnimation get(int index) {
                var clip = values[index];
                if (clip == null) values[index] = clip = ClassicClip.view(clips.get(index), 0);
                return clip;
            }
        };
    }
}
