import dev.kosmx.playerAnim.core.data.AnimationFormat;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import io.github.kosmx.emotes.compat.ClassicCatalog;
import io.github.kosmx.emotes.compat.ClassicClip;
import io.github.kosmx.emotes.compat.ClassicPayload;
import io.github.kosmx.emotes.server.network.EmotePlayTracker;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Separate JVM with Serial GC. Keep both long-lived owners reachable after stop.
public final class VerifyLifetime {
    private static final EmotePlayTracker TRACKER = new EmotePlayTracker();
    private static final ClassicPayload PACKET = new ClassicPayload() {};
    private static final List<WeakReference<?>> WATCH = new ArrayList<>();

    private static void cycle(int index) {
        var builder = new KeyframeAnimation.AnimationBuilder(AnimationFormat.BINARY);
        builder.setUuid(new UUID(1, index));
        builder.endTick = 1200;
        builder.stopTick = 1201;
        builder.head.pitch.addKeyFrame(0, 0, Ease.LINEAR);
        builder.head.pitch.addKeyFrame(20, 0.1f, Ease.LINEAR);
        var external = builder.build();
        var pal = ClassicClip.source(external).animation();
        var catalog = ClassicCatalog.views(List.of(pal));
        var view = catalog.get(0);
        TRACKER.setPlayedEmote(view, false);
        PACKET.prepareClassicView(pal, 0);
        var payloadView = PACKET.emoteData;
        if (TRACKER.getPlayedEmote().left() != pal || payloadView == null || catalog.get(0) != view)
            throw new AssertionError("Unexpected conversion");
        WATCH.add(new WeakReference<>(external));
        WATCH.add(new WeakReference<>(pal));
        WATCH.add(new WeakReference<>(catalog));
        WATCH.add(new WeakReference<>(view));
        WATCH.add(new WeakReference<>(payloadView));
        TRACKER.setPlayedEmote(null, false, 0);
        PACKET.prepareClassicView(null, 0);
    }

    private static long live() {
        return WATCH.stream().filter(ref -> !ref.refersTo(null)).count();
    }

    public static void main(String[] args) throws InterruptedException {
        for (int i = 0; i < 512; i++) cycle(i);
        if (TRACKER.getPlayedEmote() != null || PACKET.emoteData != null)
            throw new AssertionError("Owner still active");
        for (int i = 0; i < 5 && live() > 0; i++) {
            System.gc();
            Thread.sleep(100);
        }
        long remaining = live();
        if (remaining > 0) throw new AssertionError(remaining + " references still live after GC requests");
        System.out.println("PASS cleared " + WATCH.size() + " weak references after 512 play/stop cycles");
    }
}
