import java.net.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import javax.tools.ToolProvider;

public final class VerifyConsumer {
    private static final String OLD = "6d6401921ae01912ca03680ae0c906d20c87016c8981f2adf46684e4aaf55b9b";
    private static final String BASE = "b87c4e4245fd8fe5d15e87c5f5aa2b544bf2239a84b711be916bea3e649bbb07";

    private static String hash(Path file) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
    }

    private static void compile(Path classes, String file, List<String> cp) {
        int status = ToolProvider.getSystemJavaCompiler().run(null, null, null, "--release", "17", "-proc:none",
                "-classpath", String.join(java.io.File.pathSeparator, cp), "-d", classes.toString(), file);
        if (status != 0) throw new AssertionError("Compilation failed for " + file);
    }

    public static void main(String[] args) throws Exception {
        if (args.length < 5 || !hash(Path.of(args[0])).equals(OLD) || !hash(Path.of(args[1])).equals(BASE))
            throw new IllegalArgumentException("Expected 2.2.7 build 50, Legacy.8, candidate, animator and dependencies");
        var classes = Files.createTempDirectory(Path.of("."), ".consumer-");
        try {
            compile(classes, "Consumer227.java", List.of(args[0], args[3]));
            compile(classes, "Mixed227.java", List.of(args[0], args[3]));
            var consumer = classes.resolve("Consumer227.class");
            String fingerprint = hash(consumer);
            System.out.println("2.2.7 consumer SHA-256 " + fingerprint);
            var cp = new ArrayList<>(Arrays.asList(args).subList(3, args.length));
            cp.add(classes.toString());
            cp.add(0, args[1]);
            compile(classes, "ModernFixture.java", cp);
            compile(classes, "MixedOrder.java", cp);
            if (!hash(consumer).equals(fingerprint)) throw new AssertionError("Consumer changed");

            var services = new HashMap<String, URL>();
            for (String side : List.of("Client", "Server")) {
                String name = "META-INF/services/io.github.kosmx.emotes.api.events." + side.toLowerCase(Locale.ROOT)
                        + "." + side + "EmoteAPI";
                var file = classes.resolve(name);
                Files.createDirectories(file.getParent());
                Files.writeString(file, "ModernFixture$" + side + "\n");
                services.put(name, file.toUri().toURL());
            }
            cp.set(0, args[2]);
            try (var jar = new java.util.jar.JarFile(args[2])) {
                var nested = jar.stream().filter(e -> e.getName().startsWith("META-INF/jars/NoteBlockLib-"))
                        .findFirst().orElseThrow();
                try (var in = jar.getInputStream(nested)) {
                    var path = classes.resolve("NoteBlockLib.jar");
                    Files.copy(in, path);
                    cp.add(path.toString());
                }
            }
            URL[] urls = new URL[cp.size()];
            for (int i = 0; i < urls.length; i++) urls[i] = Path.of(cp.get(i)).toUri().toURL();
            try (var loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader()) {
                @Override public Enumeration<URL> getResources(String name) throws java.io.IOException {
                    if (services.containsKey(name)) return Collections.enumeration(List.of(services.get(name)));
                    return super.getResources(name);
                }
            }) {
                for (String side : List.of("client.ClientEmoteAPI", "server.ServerEmoteAPI")) {
                    var api = loader.loadClass("io.github.kosmx.emotes.api.events." + side);
                    var origin = api.getProtectionDomain().getCodeSource().getLocation();
                    if (!Files.isSameFile(Path.of(args[2]), Path.of(origin.toURI()))) throw new AssertionError("Wrong API");
                }
                System.out.println("Candidate SHA-256 " + hash(Path.of(args[2])));
                loader.loadClass("ModernFixture").getMethod("run").invoke(null);
            }
            try (var loader = new URLClassLoader(urls, ClassLoader.getPlatformClassLoader())) {
                loader.loadClass("MixedOrder").getMethod("run").invoke(null);
            }
        } finally {
            try (var paths = Files.walk(classes)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
            }
        }
    }
}
