// Copyright (c) 2026 Vorian. SPDX-License-Identifier: GPL-3.0-or-later
// Standalone JDK 17 helper for LGPL relinking. Never included in the mod.
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import javax.tools.ToolProvider;

public final class RebuildNoteBlock {
    public static void main(String[] args) throws Exception {
        if (args.length != 2) throw new IllegalArgumentException("Expected a source directory and a new jar path");
        Path root = Path.of(args[0]).toRealPath();
        Path jar = Path.of(args[1]).toAbsolutePath();
        if (!Files.isDirectory(root) || Files.exists(jar)) throw new IllegalArgumentException("Use a source directory and an unused output path");
        Path classes = Files.createTempDirectory("noteblock-classes-");
        try {
            var options = new ArrayList<>(List.of("--release", "17", "-encoding", "UTF-8", "-proc:none",
                    "-d", classes.toString(), "-classpath", classes.toString()));
            try (var files = Files.walk(root)) {
                files.filter(p -> Files.isRegularFile(p) && p.toString().endsWith(".java"))
                     .sorted().map(Path::toString).forEach(options::add);
            }
            if (ToolProvider.getSystemJavaCompiler().run(null, null, null, options.toArray(String[]::new)) != 0)
                throw new IllegalStateException("Compilation failed");
            try (var files = Files.walk(classes);
                 var stream = new JarOutputStream(Files.newOutputStream(jar, StandardOpenOption.CREATE_NEW))) {
                for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                    var entry = new JarEntry(classes.relativize(file).toString().replace('\\', '/'));
                    entry.setTime(0L);
                    stream.putNextEntry(entry);
                    Files.copy(file, stream);
                    stream.closeEntry();
                }
            }
        } finally {
            try (var files = Files.walk(classes)) {
                for (Path p : files.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
            }
        }
    }
}
