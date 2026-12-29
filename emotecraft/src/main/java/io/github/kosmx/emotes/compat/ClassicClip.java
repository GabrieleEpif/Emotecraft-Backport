// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.compat;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.network.LegacyAnimationBinary;
import dev.kosmx.playerAnim.core.data.AnimationBinary;
import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;

/**
 * Convert at the API boundary, never during rendering. The source reference
 * lives on the returned view only. It never enters the PAL network metadata.
 */
public record ClassicClip(Animation animation, float tick) {
    private static final String SOURCE = "emotecraft:local-pal-source";
    private static final String TIMING = "emotecraft:classic-timing";
    private record Timing(int stop, int restart) {}
    // Player Animator copies extraData into edited clips. Only the exact view
    // we handed out can bypass conversion, even if a copy kept the same UUID.
    private static final class Binding {
        final KeyframeAnimation owner;
        final ClassicClip source;
        Binding(KeyframeAnimation owner, Animation animation, float tick) {
            this.owner = owner;
            this.source = new ClassicClip(animation, tick);
        }
    }
    private static final int V2 = 2;
    private static final int MAX_BYTES = 4 * 1024 * 1024;
    private static final List<String> TEXT = List.of("name", "description", "author");

    public static dev.kosmx.playerAnim.core.util.Pair<KeyframeAnimation, Integer> played(
            it.unimi.dsi.fastutil.Pair<Animation, Float> playing) {
        if (playing == null) return null;
        return new dev.kosmx.playerAnim.core.util.Pair<>(view(playing.left(), playing.right()), playing.right().intValue());
    }

    /** A full view for listeners, library access and playback queries. */
    public static KeyframeAnimation view(Animation animation, float tick) {
        if (animation == null) return null;
        var buffer = Unpooled.buffer(256, MAX_BYTES);
        try {
            writeLegacy(animation, buffer, V2);
            var clip = AnimationBinary.read(buffer.nioBuffer(), V2);
            copyMetadata(animation.data().data(), clip.extraData);
            clip.extraData.put(SOURCE, new Binding(clip, animation, tick));
            return clip;
        } catch (IOException | RuntimeException unsupported) {
            // Some modern expressions and skeletons have no v2 representation.
            // A legacy observer must not prevent the original animation playing.
            return identity(animation, tick);
        } finally {
            buffer.release();
        }
    }

    /** Preserve representable header fields after the normal PAL validation. */
    public static Animation readLegacy(ByteBuf input, int version) throws IOException {
        int start = input.readerIndex();
        Animation animation = LegacyAnimationBinary.read(input, version);
        int end = input.getInt(start + 4);
        int stop = input.getInt(start + 8);
        int restart = input.getInt(start + 13);
        if (end > 0 && stop > end && stop <= 1_728_000 && restart >= 0 && restart <= end)
            animation.data().put(TIMING, new Timing(stop, restart));
        if (input.getBoolean(start + 18)) animation.data().put("nsfw", true);
        return animation;
    }

    /** Restore the old stop and restart fields which PAL normalizes on import. */
    public static void writeLegacy(Animation animation, ByteBuf out, int version) {
        int start = out.writerIndex();
        LegacyAnimationBinary.write(animation, out, version);
        // Legacy header: begin, end, stop, loop flag, restart, easing flag, content flag.
        if (animation.data().getRaw(TIMING) instanceof Timing timing) {
            out.setInt(start + 8, timing.stop());
            out.setInt(start + 13, timing.restart());
        }
        if (Boolean.TRUE.equals(animation.data().getRaw("nsfw"))) out.setBoolean(start + 18, true);
    }

    /** Cheap field view for mixins which only inspect the ID and call the tracker. */
    static KeyframeAnimation identity(Animation animation, float tick) {
        if (animation == null) return null;
        var builder = new KeyframeAnimation.AnimationBuilder(AnimationFormat.BINARY);
        builder.setUuid(animation.uuid());
        builder.endTick = Math.max(1, Math.min(1_728_000, (int) Math.ceil(animation.length())));
        builder.stopTick = builder.endTick + 1;
        builder.isLooped = animation.loopType().shouldPlayAgain(null, animation);
        builder.returnTick = Math.min(builder.endTick - 1,
                Math.max(0, (int) animation.loopType().restartFromTick(null, animation)));
        builder.nsfw = Boolean.TRUE.equals(animation.data().getRaw("nsfw"));
        var clip = builder.build();
        clip.extraData.put(SOURCE, new Binding(clip, animation, tick));
        return clip;
    }

    public static ClassicClip source(KeyframeAnimation clip) {
        if (clip.extraData.get(SOURCE) instanceof Binding binding && binding.owner == clip) return binding.source;
        // Player Animator 1.0.2 and PAL share the v2 codec, including the
        // rest-pose offsets, body units, easing direction and loop convention.
        int size = AnimationBinary.calculateSize(clip, V2);
        if (size <= 0 || size > MAX_BYTES) throw new IllegalArgumentException("Invalid legacy animation size");
        var bytes = ByteBuffer.allocate(size);
        AnimationBinary.write(clip, bytes, V2);
        var input = Unpooled.wrappedBuffer(bytes.flip());
        try {
            Animation converted = LegacyAnimationBinary.read(input, V2);
            if (input.isReadable() || !clip.getUuid().equals(converted.uuid()))
                throw new IllegalArgumentException("Incomplete legacy animation conversion");
            copyMetadata(clip.extraData, converted.data().data());
            converted.data().put(TIMING, new Timing(clip.stopTick, clip.returnToTick));
            if (clip.nsfw) converted.data().put("nsfw", true);
            return new ClassicClip(converted, 0);
        } catch (IOException error) {
            throw new IllegalArgumentException("Invalid legacy animation", error);
        } finally {
            input.release();
        }
    }

    private static void copyMetadata(Map<String, Object> from, Map<String, Object> to) {
        // Never import authorization, validation results, internal references
        // or a format-specific song object into another animation library.
        for (String key : TEXT) if (from.get(key) instanceof String text) to.put(key, text);
        if (from.get("previewTick") instanceof Number tick && Float.isFinite(tick.floatValue()))
            to.put("previewTick", tick.floatValue());
        if (from.get("iconData") instanceof ByteBuffer icon && icon.remaining() <= MAX_BYTES)
            to.put("iconData", icon.asReadOnlyBuffer());
    }
}
