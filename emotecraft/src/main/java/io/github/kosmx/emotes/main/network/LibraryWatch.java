// Unofficial backport by Vorian, 2026-12-22.
package io.github.kosmx.emotes.main.network;

import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.server.serializer.EmoteSerializer;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import static java.nio.file.StandardWatchEventKinds.*;

/** Construct on the library worker, before its first scan. No game objects on this thread. */
public final class LibraryWatch implements AutoCloseable {
    private final WatchService watch;
    private final Path root;
    private final AtomicBoolean dirty = new AtomicBoolean();
    private volatile boolean closed;

    public LibraryWatch(Path root) throws IOException {
        this.root = root.toAbsolutePath().normalize();
        Files.createDirectories(this.root);
        watch = root.getFileSystem().newWatchService();
        try {
            // Observe replacement of the root itself without walking the parent.
            if (this.root.getParent() != null) this.root.getParent().register(watch, ENTRY_CREATE, ENTRY_DELETE);
            register(this.root);
            Thread thread = new Thread(this::monitor, "Emotecraft folder watcher");
            thread.setDaemon(true);
            thread.start();
        } catch (IOException | RuntimeException failure) {
            close();
            throw failure;
        }
    }

    private void register(Path path) throws IOException {
        int depth = path.equals(root) ? 0 : root.relativize(path).getNameCount();
        if (depth >= 16 || !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) return;
        Files.walkFileTree(path, Set.of(), 16 - depth, new SimpleFileVisitor<>() {
            @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                if (closed || Thread.currentThread().isInterrupted()) return FileVisitResult.TERMINATE;
                if (EmoteSerializer.reserved(root.relativize(dir))) return FileVisitResult.SKIP_SUBTREE;
                dir.register(watch, ENTRY_CREATE, ENTRY_DELETE, ENTRY_MODIFY);
                return FileVisitResult.CONTINUE;
            }

            @Override public FileVisitResult visitFileFailed(Path file, IOException error) {
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void monitor() {
        try {
            while (!closed) {
                WatchKey key = watch.take();
                Path folder = (Path) key.watchable();
                for (var event : key.pollEvents()) {
                    if (event.kind() == OVERFLOW) {
                        register(root);
                    } else {
                        Path file = folder.resolve((Path) event.context());
                        if (!file.startsWith(root) || EmoteSerializer.reserved(root.relativize(file))) continue;
                        String name = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
                        if (name.startsWith(".import-")) continue;
                        // Windows can notify the parent again when the last handle to a deleted
                        // child closes. Content changes are already reported by the child key.
                        if (event.kind() == ENTRY_MODIFY && (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)
                                || !(name.endsWith(".png") || name.endsWith(".nbs") ||
                                io.github.kosmx.emotes.server.serializer.UniversalEmoteSerializer.findReader(name).isPresent())))
                            continue;
                        if (event.kind() == ENTRY_CREATE) {
                            try { register(file); }
                            catch (NoSuchFileException vanished) { /* Renamed during registration. */ }
                        }
                    }
                    dirty.set(true);
                }
                key.reset();
            }
        } catch (ClosedWatchServiceException ignored) {
            // Normal stop or settings reset.
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        } catch (IOException failure) {
            CommonData.LOGGER.warn("Folder monitoring unavailable", failure);
        } finally {
            close();
        }
    }

    public boolean changed() { return dirty.getAndSet(false); }
    boolean isOpen() { return !closed; }

    @Override public void close() {
        closed = true;
        try { watch.close(); }
        catch (IOException failure) { CommonData.LOGGER.warn("Could not close emote watcher", failure); }
    }
}
