import java.net.*;
import java.nio.file.*;
import java.util.*;
import javax.tools.ToolProvider;

// Run from this directory using the JDK 17 single-file source launcher.
public final class VerifyEmotePlay {
    private static void compile(Path output, String source, Path... dependencies) {
        String cp = String.join(java.io.File.pathSeparator, Arrays.stream(dependencies).map(Path::toString).toList());
        int status = ToolProvider.getSystemJavaCompiler().run(null, null, null,
                "--release", "17", "-proc:none", "-classpath", cp, "-d", output.toString(), source);
        if (status != 0) throw new AssertionError("Compilation failed for " + source);
    }

    private static void run(String mode, Path... paths) throws Exception {
        URL[] urls = new URL[paths.length];
        for (int i = 0; i < paths.length; i++) urls[i] = paths[i].toUri().toURL();
        // Fresh static event registries for each run. Only one Emotecraft JAR is visible.
        try (var loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
            for (String side : List.of("client.ClientEmoteEvents", "server.ServerEmoteEvents")) {
                var api = loader.loadClass("io.github.kosmx.emotes.api.events." + side);
                var actual = api.getProtectionDomain().getCodeSource().getLocation();
                if (!Files.isSameFile(paths[0], Path.of(actual.toURI()))) throw new AssertionError("Wrong API source");
            }
            loader.loadClass("PlayOrder").getMethod("run", String.class).invoke(null, mode);
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 9) throw new IllegalArgumentException(
                "Expected classic, baseline, candidate, animator, PAL, fastutil, Gson, Netty buffer and common");
        Path[] jars = Arrays.stream(args).map(Path::of).toArray(Path[]::new);
        for (Path jar : jars) if (!Files.isRegularFile(jar)) throw new NoSuchFileException(jar.toString());
        Path classic = jars[0], baseline = jars[1], candidate = jars[2];
        Path animator = jars[3], pal = jars[4], fastutil = jars[5], gson = jars[6];
        Path classes = Files.createTempDirectory(Path.of("."), ".play-check-");
        try {
            compile(classes, "LegacyListener.java", classic, animator);
            compile(classes, "PlayOrder.java", baseline, pal, classes);
            run("baseline", baseline, animator, pal, fastutil, gson, classes);
            for (String mode : List.of("legacy-first", "modern-first"))
                run(mode, candidate, animator, pal, fastutil, gson, jars[7], jars[8], classes);
        } finally {
            try (var paths = Files.walk(classes)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }
}
