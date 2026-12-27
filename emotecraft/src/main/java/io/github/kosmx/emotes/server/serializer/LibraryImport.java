// Unofficial backport by Vorian, 2026-12-22.
package io.github.kosmx.emotes.server.serializer;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;

public final class LibraryImport {
    public record Counts(int added, int skipped, int invalid) {}
    private int added, skipped, invalid;

    public static Counts copy(Path destination, List<Path> sources) {
        return copy(destination, sources, () -> false);
    }

    public static Counts copy(Path destination, List<Path> sources, java.util.function.BooleanSupplier cancelled) {
        var batch = new LibraryImport();
        Path root = destination.toAbsolutePath().normalize();
        for (Path source : sources) {
            if (cancelled.getAsBoolean() || Thread.currentThread().isInterrupted()) break;
            Path from = source.toAbsolutePath().normalize();
            if (from.startsWith(root) || root.startsWith(from) || from.getParent() == null) {
                batch.skipped++;
                continue;
            }
            try (var tree = Files.walk(from, 15)) {
                var files = tree.iterator();
                while (!cancelled.getAsBoolean() && !Thread.currentThread().isInterrupted() && files.hasNext()) {
                    Path file = files.next();
                    if (Files.isRegularFile(file, NOFOLLOW_LINKS))
                        batch.transfer(file, root, from.getParent().relativize(file));
                }
            } catch (IOException | java.io.UncheckedIOException failure) {
                batch.invalid++;
            }
        }
        return new Counts(batch.added, batch.skipped, batch.invalid);
    }

    private void transfer(Path file, Path root, Path relative) {
        String name = file.getFileName().toString();
        if (EmoteSerializer.reserved(relative)
                || UniversalEmoteSerializer.findReader(name).isEmpty()) {
            skipped++;
            return;
        }
        Path target = root.resolve(relative);
        try {
            if (Files.exists(target, NOFOLLOW_LINKS)) { skipped++; return; }
            var animations = EmoteSerializer.serializeExternalEmote(file);
            if (animations.isEmpty()) { invalid++; return; }
            Files.createDirectories(root);
            Path dir = root;
            for (int i = 0; i < relative.getNameCount(); i++) {
                if (!Files.isDirectory(dir, NOFOLLOW_LINKS)) { invalid++; return; }
                if (i + 1 < relative.getNameCount()) {
                    dir = dir.resolve(relative.getName(i));
                    if (!Files.exists(dir, NOFOLLOW_LINKS)) Files.createDirectory(dir);
                }
            }
            copyNew(file, target);
            added += animations.size();
            String base = EmoteSerializer.getBaseName(name);
            for (String extension : List.of(".png", ".nbs")) {
                Path side = file.resolveSibling(base + extension);
                Path output = target.resolveSibling(base + extension);
                if (!Files.isRegularFile(side, NOFOLLOW_LINKS) || Files.exists(output, NOFOLLOW_LINKS)) continue;
                String field = extension.equals(".png") ? "iconData" : "song";
                if (animations.values().stream().anyMatch(a -> a.data().getRaw(field) != null))
                    copyNew(side, output);
            }
        } catch (FileAlreadyExistsException duplicate) {
            skipped++;
        } catch (IOException | RuntimeException failure) {
            invalid++;
        }
    }

    private static void copyNew(Path file, Path target) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), ".import-", ".tmp");
        try {
            try (var in = Files.newInputStream(file, NOFOLLOW_LINKS);
                 var out = Files.newOutputStream(temp)) { in.transferTo(out); }
            Files.move(temp, target);
        } finally { Files.deleteIfExists(temp); }
    }
}
