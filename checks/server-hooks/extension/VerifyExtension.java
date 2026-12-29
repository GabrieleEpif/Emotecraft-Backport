import java.net.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.jar.JarFile;
import javax.tools.ToolProvider;

public final class VerifyExtension {
    private static final String ORIGINAL = "b87c4e4245fd8fe5d15e87c5f5aa2b544bf2239a84b711be916bea3e649bbb07";
    private static final String SERVICE = "META-INF/services/io.github.kosmx.emotes.api.events.server.ServerEmoteAPI";

    private static String hash(Path path) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(path)));
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 3) throw new IllegalArgumentException("Expected Legacy.8, candidate and dependency JARs");
        Path original = Path.of(args[0]), candidate = Path.of(args[1]);
        if (!hash(original).equals(ORIGINAL)) throw new AssertionError("Expected the original Legacy.8 release");
        var classes = Files.createTempDirectory(Path.of("."), ".peer-test-");
        try {
            // The candidate is absent from the compilation classpath.
            var cp = new ArrayList<>(Arrays.asList(args).subList(2, args.length));
            cp.add(0, original.toString());
            int status = ToolProvider.getSystemJavaCompiler().run(null, null, null,
                    "--release", "17", "-proc:none", "-d", classes.toString(),
                    "-classpath", String.join(java.io.File.pathSeparator, cp), "PeerExtension.java");
            if (status != 0) throw new AssertionError("Extension compilation failed");
            System.out.println("Compiled against Legacy.8 SHA-256 " + ORIGINAL);
            System.out.println("PeerExtension.class SHA-256 " + hash(classes.resolve("PeerExtension.class")));

            // Install the test peer as the server service, avoiding Fabric startup.
            var provider = classes.resolve(SERVICE);
            Files.createDirectories(provider.getParent());
            Files.writeString(provider, "PeerExtension\n");
            var nested = classes.resolve("NoteBlockLib.jar");
            try (var jar = new JarFile(candidate.toFile());
                 var in = jar.getInputStream(jar.getJarEntry("META-INF/jars/NoteBlockLib-3.4.0.jar"))) {
                Files.copy(in, nested);
            }
            cp.set(0, candidate.toString());
            cp.add(nested.toString());
            cp.add(classes.toString());
            var urls = new URL[cp.size()];
            for (int i = 0; i < urls.length; i++) urls[i] = Path.of(cp.get(i)).toUri().toURL();
            try (var loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader()) {
                @Override public Enumeration<URL> getResources(String name) throws java.io.IOException {
                    return SERVICE.equals(name) ? Collections.enumeration(List.of(provider.toUri().toURL())) : super.getResources(name);
                }
            }) {
                var extension = loader.loadClass("PeerExtension");
                var origin = extension.getSuperclass().getProtectionDomain().getCodeSource().getLocation();
                if (!Files.isSameFile(candidate, Path.of(origin.toURI()))) throw new AssertionError("Wrong API source");
                System.out.println("Running against SHA-256 " + hash(candidate));
                extension.getMethod("run").invoke(null);
            }
        } finally {
            try (var paths = Files.walk(classes)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }
}
