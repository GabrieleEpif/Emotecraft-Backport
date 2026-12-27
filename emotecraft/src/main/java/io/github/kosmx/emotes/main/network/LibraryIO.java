// Unofficial backport by Vorian, 2026-12-22.
package io.github.kosmx.emotes.main.network;

import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;
import io.github.kosmx.emotes.server.serializer.*;
import io.github.kosmx.emotes.server.services.InstanceService;
import net.minecraft.client.MinecraftClient;
import io.github.kosmx.emotes.PlatformTools;
import io.github.kosmx.emotes.arch.screen.EmoteMenu;
import net.minecraft.text.Text;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.*;

public final class LibraryIO {
    private static final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "Emotecraft library");
        thread.setDaemon(true);
        return thread;
    });
    // Reload requests are serialized on the client thread. Workers only publish detached maps.
    private static volatile LibraryWatch watcher;
    private static volatile long generation;
    private static volatile boolean closed, enabled;
    private static boolean loading, pending, announce;
    private static int imports;
    private static long quietUntil;

    private static boolean allowed() { return EmotecraftClientFabricMod.config().allowLocalEmotes.get(); }

    private static void stopWatch() {
        LibraryWatch old = watcher;
        watcher = null;
        if (old != null) old.close();
    }

    private static void startWatch(Path root) {
        LibraryWatch current = watcher;
        if (current != null && current.isOpen()) return;
        try {
            watcher = new LibraryWatch(root);
            if (!enabled || closed) stopWatch();
        } catch (java.io.IOException | RuntimeException error) {
            CommonData.LOGGER.warn("Cannot monitor emote folder", error);
        }
    }

    private static void changed() {
        if (MinecraftClient.getInstance().currentScreen instanceof EmoteMenu) announce = true;
        generation++;
        pending = true;
        quietUntil = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(450);
    }

    /** Observe one in-memory flag. No directory queries on the tick path. */
    public static void tick() {
        if (closed || !enabled) return;
        LibraryWatch current = watcher;
        if (current != null && current.changed()) changed();
        if (pending && System.nanoTime() - quietUntil >= 0) start();
    }

    public static void reload() {
        if (closed) return;
        MinecraftClient client = MinecraftClient.getInstance();
        if (!client.isOnThread()) {
            client.execute(LibraryIO::reload);
            return;
        }
        enabled = allowed();
        generation++;
        if (!enabled) {
            stopWatch();
            ClientEmotePlay.discardPersonal();
        }
        pending = true;
        announce = client.currentScreen != null && client.player != null;
        quietUntil = System.nanoTime();
        start();
    }

    private static void start() {
        if (closed || loading || imports > 0) return;
        long ticket = generation;
        pending = false;
        loading = true;
        boolean builtin = EmotecraftClientFabricMod.config().loadBuiltinEmotes.get();
        Path root = enabled ? InstanceService.INSTANCE.getExternalEmoteDir() : null;
        MinecraftClient client = MinecraftClient.getInstance();
        long started = System.nanoTime();
        boolean show = announce;
        announce = false;
        if (show) PlatformTools.addToast(Text.translatable("emotecraft.reloading"));
        CompletableFuture.supplyAsync(() -> {
            if (root != null && generation == ticket) startWatch(root);
            var result = UniversalEmoteSerializer.builtins(builtin);
            if (root != null) EmoteSerializer.serializeEmotes(result, root, () -> ticket != generation);
            return result;
        }, worker).whenCompleteAsync((result, error) -> {
            loading = false;
            if (closed) return;
            if (ticket != generation) {
                if (pending && System.nanoTime() - quietUntil >= 0) start();
                return;
            }
            if (enabled != allowed() || builtin != EmotecraftClientFabricMod.config().loadBuiltinEmotes.get()) {
                reload();
                return;
            }
            if (error != null) {
                CommonData.LOGGER.error("Library reload failed", error);
                return;
            }
            ClientEmotePlay.publish(result);
            long ms = (System.nanoTime() - started) / 1000000;
            CommonData.LOGGER.info("Loaded {} local emotes in {} ms", result.size(), ms);
            if (show && client.currentScreen != null && client.player != null)
                PlatformTools.addToast(Text.translatable("emotecraft.reloading.done",
                        new java.text.DecimalFormat("#0.000").format(ms / 1000.0)));
        }, client);
    }

    public static void drop(List<Path> files) {
        if (closed || !enabled || !allowed() || files.isEmpty()) return;
        if (imports >= 8) {
            PlatformTools.addToast(Text.translatable("emotecraft.reloading.wait"));
            return;
        }
        imports++;
        var sources = List.copyOf(files);
        var root = InstanceService.INSTANCE.getExternalEmoteDir();
        CompletableFuture.supplyAsync(() -> LibraryImport.copy(root, sources, () -> closed || !enabled), worker)
                .whenCompleteAsync((counts, error) -> {
                    imports--;
                    if (closed || !enabled) {
                        if (!closed && pending) start();
                        return;
                    }
                    if (error != null) CommonData.LOGGER.error("Import failed", error);
                    else {
                        PlatformTools.addToast(Text.translatable("legacy.import.summary", counts.added(), counts.skipped(), counts.invalid()));
                        if (counts.added() > 0) changed();
                    }
                }, MinecraftClient.getInstance());
    }


    public static void close() {
        closed = true;
        generation++;
        stopWatch();
        worker.shutdownNow();
    }
}
