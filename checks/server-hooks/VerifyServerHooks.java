import java.util.*;
import java.util.jar.JarFile;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

// Inspect the remapped artifact without loading game, Fabric or mod classes.
public final class VerifyServerHooks {
    private static final String ROOT = "io/github/kosmx/emotes/";
    private static final String SERVER = ROOT + "server/network/AbstractServerEmotePlay";
    private static final String MOD = ROOT + "fabric/EmotecraftFabricMod";
    private static final String PEER = "L" + ROOT + "server/network/IServerNetworkInstance;";
    private static final String DATA = "L" + ROOT + "common/network/objects/NetData;";
    private static final String UUID = "Ljava/util/UUID;", OBJECT = "Ljava/lang/Object;";

    private static void require(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }

    private static ClassNode read(JarFile jar, String name) throws Exception {
        var entry = jar.getJarEntry(name + ".class");
        require(entry != null, "Missing " + name);
        var node = new ClassNode();
        try (var in = jar.getInputStream(entry)) {
            new ClassReader(in).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        return node;
    }

    private static MethodNode method(ClassNode owner, String name, String desc, int flags) {
        for (var m : owner.methods) {
            if (!m.name.equals(name) || !m.desc.equals(desc)) continue;
            int mask = ACC_PUBLIC | ACC_PROTECTED | ACC_PRIVATE | ACC_STATIC | ACC_ABSTRACT | ACC_BRIDGE | ACC_SYNTHETIC;
            require((m.access & mask) == flags, "Unexpected modifiers on " + owner.name + "." + name + desc);
            return m;
        }
        throw new AssertionError("Missing " + owner.name + "." + name + desc);
    }

    private static void call(MethodNode from, int opcode, String owner, String name, String desc) {
        for (var insn : from.instructions)
            if (insn instanceof MethodInsnNode m && m.getOpcode() == opcode && m.owner.equals(owner)
                    && m.name.equals(name) && m.desc.equals(desc)) return;
        throw new AssertionError(from.name + " must call " + owner + "." + name + desc);
    }

    private static void commands(JarFile jar) throws Exception {
        var mod = read(jar, MOD);
        var commands = read(jar, ROOT + "fabric/EmoteCommands");
        var hook = read(jar, ROOT + "arch/ServerCommands");
        String dispatcher = "Lcom/mojang/brigadier/CommandDispatcher;";
        String desc = "(" + dispatcher + "Lnet/minecraft/class_7157;Lnet/minecraft/class_2170$class_5364;)V";
        String callback = "net/fabricmc/fabric/api/command/v2/CommandRegistrationCallback";
        String event = "net/fabricmc/fabric/api/event/Event";
        call(method(mod, "onInitialize", "()V", ACC_PUBLIC), INVOKESTATIC, commands.name, "register", "()V");
        var register = method(commands, "register", "()V", ACC_STATIC);
        var target = new Handle(H_INVOKESTATIC, hook.name, "register", desc, false);
        boolean bound = false;
        for (var insn : register.instructions) {
            if (!(insn instanceof InvokeDynamicInsnNode lambda) || !lambda.desc.equals("()L" + callback + ";")) continue;
            bound = lambda.name.equals("register") && lambda.bsm.getOwner().equals("java/lang/invoke/LambdaMetafactory")
                    && Arrays.equals(lambda.bsmArgs, new Object[]{Type.getMethodType(desc), target, Type.getMethodType(desc)})
                    && lambda.getPrevious() instanceof FieldInsnNode f && f.getOpcode() == GETSTATIC
                    && f.owner.equals(callback) && f.name.equals("EVENT") && f.desc.equals("L" + event + ";")
                    && lambda.getNext() instanceof MethodInsnNode m && m.getOpcode() == INVOKEVIRTUAL
                    && m.owner.equals(event) && m.name.equals("register") && m.desc.equals("(" + OBJECT + ")V");
            if (bound) break;
        }
        require(bound, "CommandRegistrationCallback.EVENT must register ServerCommands::register");
        var bridge = method(hook, "register", desc, ACC_PUBLIC | ACC_STATIC);
        call(bridge, INVOKESTATIC, commands.name, "install", "(" + dispatcher + ")V");
        method(commands, "install", "(" + dispatcher + ")V", ACC_PUBLIC | ACC_STATIC);
        System.out.println("PASS remapped command registration");
    }

    private static MethodNode stream(ClassNode server, String name, String signature) {
        // Mixins selecting a method by name need exactly one declaration on this class.
        require(server.methods.stream().filter(m -> m.name.equals(name)).count() == 1, "Ambiguous or missing " + name);
        return method(server, name, "(" + DATA + OBJECT + signature + ")V", ACC_PROTECTED);
    }

    private static void dispatch(JarFile jar, ClassNode server, MethodNode caller, MethodNode legacy, String suffix) throws Exception {
        String name = legacy.name;
        String desc = "(" + DATA + PEER + suffix + ")V";
        var node = read(jar, server.superName);
        while (node.methods.stream().noneMatch(m -> m.name.equals(name) && m.desc.equals(desc))) {
            require(!node.superName.equals("java/lang/Object"), "Missing inherited " + name + desc);
            node = read(jar, node.superName);
        }
        method(node, name, desc, ACC_PROTECTED);
        call(caller, INVOKEVIRTUAL, SERVER, name, desc);

        // A Fabric peer must reach the entity-based mixin target via its generated bridge.
        var fabric = read(jar, MOD + "$Server");
        var bridge = method(fabric, name, desc, ACC_PROTECTED | ACC_BRIDGE | ACC_SYNTHETIC);
        String concrete = desc.replace(PEER, "L" + MOD + "$Peer;");
        call(bridge, INVOKEVIRTUAL, fabric.name, name, concrete);
        var override = method(fabric, name, concrete, ACC_PROTECTED);
        call(override, INVOKESPECIAL, SERVER, name, legacy.desc);
        // One straight delegation. Reject a branch that skips the mixin or calls another path.
        int[] expected = suffix.isEmpty()
                ? new int[]{ALOAD, ALOAD, ALOAD, GETFIELD, ALOAD, INVOKESPECIAL, RETURN}
                : new int[]{ALOAD, ALOAD, ALOAD, GETFIELD, ILOAD, ILOAD, INVOKESPECIAL, RETURN};
        var code = override.instructions.toArray();
        require(Arrays.equals(expected, Arrays.stream(code).mapToInt(AbstractInsnNode::getOpcode).toArray()),
                "Unexpected Fabric dispatch path in " + name);
        require(code[3] instanceof FieldInsnNode f && f.owner.equals(MOD + "$Peer")
                && f.name.equals("player") && f.desc.equals("Lnet/minecraft/class_3222;"),
                "No remapped server player in " + name);
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1) throw new IllegalArgumentException("Expected one remapped Emotecraft JAR");
        try (var jar = new JarFile(args[0])) {
            commands(jar);
            var server = read(jar, SERVER);
            var handle = stream(server, "handleStreamEmote", "L" + ROOT + "api/proxy/INetworkInstance;");
            var publish = stream(server, "streamEmote", "ZZ");
            method(server, "sendForPlayer", "(" + DATA + OBJECT + UUID + ")V", ACC_PROTECTED);
            method(server, "getUUIDFromPlayer", "(" + OBJECT + ")" + UUID, ACC_PROTECTED);
            String lookup = "(" + UUID + ")";
            var bridge = method(server, "getPlayerFromUUID", lookup + OBJECT, ACC_PROTECTED | ACC_BRIDGE | ACC_SYNTHETIC);
            call(bridge, INVOKEVIRTUAL, SERVER, "getPlayerFromUUID", lookup + PEER);
            method(server, "getPlayerFromUUID", lookup + PEER, ACC_PROTECTED | ACC_ABSTRACT);
            System.out.println("PASS declared legacy hooks and UUID bridge");
            var receive = method(server, "receiveMessage", "(L" + ROOT + "common/network/EmotePacket;" + PEER + ")V", ACC_PUBLIC);
            var start = method(server, "startStream", "(" + DATA + PEER + "ZZ)V", ACC_PRIVATE);
            dispatch(jar, server, receive, handle, "");
            dispatch(jar, server, start, publish, "ZZ");
            System.out.println("PASS inherited modern hooks and Fabric dispatch");
        }
    }
}
