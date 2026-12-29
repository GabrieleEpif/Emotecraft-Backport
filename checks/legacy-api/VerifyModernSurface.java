import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.jar.JarFile;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

import static org.objectweb.asm.Opcodes.*;

/** Compare the remapped backport JARs directly. No game classes are loaded. */
public final class VerifyModernSurface {
    private static final String ROOT = "io/github/kosmx/emotes/";
    private static final Map<String, Set<String>> HOT = Map.of(
            "main/network/ClientEmotePlay", Set.of("tick"),
            "arch/screen/EmoteMenu", Set.of("method_25393", "method_25394"),
            "arch/screen/AdvancedSearch", Set.of("render"),
            "arch/screen/ExportMenu", Set.of("method_25394")
    );

    private static Map<String, ClassNode> read(Path file) throws IOException {
        var result = new TreeMap<String, ClassNode>();
        try (var jar = new JarFile(file.toFile())) {
            for (var entry : Collections.list(jar.entries())) {
                if (!entry.getName().startsWith(ROOT) || !entry.getName().endsWith(".class")) continue;
                try (var stream = jar.getInputStream(entry)) {
                    var node = new ClassNode();
                    new ClassReader(stream).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    if (result.put(node.name, node) != null) throw new AssertionError(node.name);
                }
            }
        }
        if (!result.containsKey(ROOT + "main/emotePlay/EmotePlayer")) throw new AssertionError("Wrong artifact");
        return result;
    }

    private static boolean exported(int flags) {
        return (flags & (ACC_PUBLIC | ACC_PROTECTED)) != 0;
    }

    private static void compatible(String key, int old, int now) {
        if (!exported(now) || (old & ACC_PUBLIC) > (now & ACC_PUBLIC)
                || ((old ^ now) & (ACC_STATIC | ACC_INTERFACE)) != 0
                || ((now & ~old) & (ACC_FINAL | ACC_ABSTRACT)) != 0)
            throw new AssertionError("Incompatible access flags for " + key);
    }

    // Some server methods intentionally move to an internal superclass so that
    // old mixins have just one declared target. Constructors cannot be inherited.
    private static int find(Map<String, ClassNode> index, ClassNode owner, String name, String desc, boolean field) {
        for (var t = owner; t != null; t = index.get(t.superName)) {
            if (field) {
                for (var f : t.fields) if (f.name.equals(name) && f.desc.equals(desc)) return f.access;
            } else {
                for (var m : t.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m.access;
                if (name.equals("<init>")) break;
            }
        }
        throw new AssertionError("Missing " + owner.name + "." + name + desc);
    }

    private static byte[] code(ClassNode owner, MethodNode method) {
        // Rebuild with an independent constant pool to ignore unrelated additions,
        // source line numbers and the original constant pool numbering.
        var out = new ClassWriter(0);
        out.visit(V17, ACC_PUBLIC, owner.name, null, "java/lang/Object", null);
        method.accept(out);
        out.visitEnd();
        return out.toByteArray();
    }

    public static void main(String[] args) throws IOException {
        if (args.length != 2) throw new IllegalArgumentException("Expected Legacy.8 and candidate JARs");
        var old = read(Path.of(args[0]));
        var next = read(Path.of(args[1]));
        int classes = 0, methods = 0, fields = 0, hot = 0;
        for (var a : old.values()) {
            var b = Objects.requireNonNull(next.get(a.name), a.name);
            if (exported(a.access)) {
                compatible(a.name, a.access, b.access);
                classes++;
            }
            for (var f : a.fields) if (exported(f.access)) {
                compatible(a.name + "." + f.name, f.access, find(next, b, f.name, f.desc, true));
                fields++;
            }
            for (var m : a.methods) {
                if (exported(m.access)) {
                    compatible(a.name + "." + m.name + m.desc, m.access, find(next, b, m.name, m.desc, false));
                    methods++;
                }
                if (HOT.getOrDefault(a.name.substring(ROOT.length()), Set.of()).contains(m.name)) {
                    var current = b.methods.stream().filter(n -> m.name.equals(n.name) && m.desc.equals(n.desc))
                            .findFirst().orElseThrow();
                    // The public baseline renamed this single menu title after Legacy.8.
                    if (a.name.equals(ROOT + "arch/screen/EmoteMenu") && m.name.equals("method_25394")) {
                        for (var insn : m.instructions)
                            if (insn instanceof LdcInsnNode ldc && "Emotecraft Legacy".equals(ldc.cst))
                                ldc.cst = "Emotecraft Backport";
                    }
                    if (!Arrays.equals(code(a, m), code(b, current)))
                        throw new AssertionError("Review change to " + a.name + "." + m.name);
                    hot++;
                }
            }
        }
        if (hot != 5) throw new AssertionError("Missing tick or render check");
        System.out.printf("PASS %d public classes, %d public/protected methods and %d fields in %d classes%n",
                classes, methods, fields, old.size());
        System.out.println("PASS five tick/render method comparisons");
    }
}
