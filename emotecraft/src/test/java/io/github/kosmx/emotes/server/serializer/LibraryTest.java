package io.github.kosmx.emotes.server.serializer;

import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.common.tools.UUIDMap;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import io.github.kosmx.emotes.server.config.*;
import io.github.kosmx.emotes.common.SerializableConfig;

import static org.junit.jupiter.api.Assertions.*;

class LibraryTest {
    private Serializer<?> previous;

    @org.junit.jupiter.api.BeforeEach void configure() {
        previous = Serializer.INSTANCE;
        Serializer.INSTANCE = new Serializer<>(new ConfigSerializer<>(SerializableConfig::new), SerializableConfig.class) {
            private final SerializableConfig settings = new SerializableConfig();
            @Override public SerializableConfig readConfig(boolean force) { return settings; }
        };
    }

    @org.junit.jupiter.api.AfterEach void restore() { Serializer.INSTANCE = previous; }

    @TempDir Path temp;

    @Test void importsDoNotOverwrite() throws Exception {
        Path source = Files.createDirectories(temp.resolve("pack/sub"));
        Path destination = temp.resolve("emotes");
        Path valid = Files.copy(Path.of("../pal/src/test/resources/fixtures/joints.json"), source.resolve("valid.json"));
        Files.writeString(source.resolve("broken.json"), "{");
        Files.writeString(source.resolve("ignored.tmp"), "temporary");
        var files = List.of(source.getParent());
        assertEquals(new LibraryImport.Counts(1,1,1), LibraryImport.copy(destination, files));
        Path copy = destination.resolve("pack/sub/valid.json");
        assertEquals(-1L, Files.mismatch(valid, copy));
        Files.writeString(copy, "existing");
        assertEquals(0, LibraryImport.copy(destination, files).added());
        assertEquals("existing", Files.readString(copy));
        assertEquals(-1L, Files.mismatch(valid, Path.of("../pal/src/test/resources/fixtures/joints.json")));
        assertFalse(Files.exists(copy.resolveSibling("broken.json")));
    }

    @Test void snapshotSeparatesPrivateSharedAndBuiltinEntries() throws Exception {
        Path fixture = Path.of("../pal/src/test/resources/fixtures/joints.json");
        UUID joint = UUID.fromString("e0e0fc4e-6862-4234-9775-76e722c491aa");
        UUID simple = UUID.fromString("48db1675-1df9-4c33-9fe4-bff75d033c93");
        Files.copy(fixture, temp.resolve("private.json"));
        Path shared = Files.createDirectory(temp.resolve("server"));
        Files.copy(Path.of("../pal/src/test/resources/fixtures/simple.json"), shared.resolve("public.json"));
        Files.copy(fixture, Files.createDirectory(temp.resolve("json_export")).resolve("copy.json"));
        var result = UniversalEmoteSerializer.readLibrary(false, false, temp, () -> false);
        assertEquals(Set.of(joint), result.hidden().keySet());
        assertEquals(Set.of(simple), result.shared().keySet());
        assertEquals(Set.of(simple), result.permitted().keySet());
        assertEquals(Set.of(joint, simple),
                UniversalEmoteSerializer.readLibrary(false, true, temp, () -> false).permitted().keySet());
        Files.delete(shared.resolve("public.json"));
        assertTrue(UniversalEmoteSerializer.readLibrary(false, false, temp, () -> false).permitted().isEmpty());
        assertEquals(11, UniversalEmoteSerializer.readLibrary(true, false, null, () -> false).permitted().size());
        assertTrue(UniversalEmoteSerializer.readLibrary(false, false, null, () -> false).hidden().isEmpty());
        assertEquals(1, result.permitted().size());
    }

    @Test void cancelledWorkSkipsInputsAndDestination() throws Exception {
        Path fixture = Files.copy(Path.of("../pal/src/test/resources/fixtures/joints.json"), temp.resolve("sample.json"));
        Path out = temp.resolve("new");
        assertEquals(0, LibraryImport.copy(out, List.of(fixture), () -> true).added());
        assertFalse(Files.exists(out));
        var entries = new UUIDMap<Animation>();
        EmoteSerializer.serializeEmotes(entries, temp, () -> true);
        assertTrue(entries.isEmpty());
    }

    @Test void importBinaryJsonAndIconPreservesOriginalsAndExistingSidecars() throws Exception {
        Path fixture = Files.copy(Path.of("../pal/src/test/resources/fixtures/joints.json"), temp.resolve("sample.json"));
        Path target = temp.resolve("target");
        Path icon = temp.resolve("sample.png");
        try (var stream = getClass().getResourceAsStream("/assets/emotecraft/emotes/waving.png")) {
            Files.copy(Objects.requireNonNull(stream), icon);
        }
        Path music = temp.resolve("sample.nbs");
        net.raphimc.noteblocklib.NoteBlockLib.writeSong(
                new net.raphimc.noteblocklib.format.nbs.model.NbsSong(), music);
        Path binary = temp.resolve("simple.emotecraft");
        try (var out = Files.newOutputStream(binary)) {
            var simple = EmoteSerializer.serializeExternalEmote(Path.of("../pal/src/test/resources/fixtures/simple.json"));
            UniversalEmoteSerializer.writeKeyframeAnimation(out, simple.values().iterator().next(), "simple.emotecraft");
        }
        var files = List.of(fixture, binary, fixture);
        assertEquals(new LibraryImport.Counts(2, 1, 0), LibraryImport.copy(target, files));
        for (Path original : List.of(fixture, binary, icon, music))
            assertEquals(-1, Files.mismatch(original, target.resolve(original.getFileName())));
        var result = new UUIDMap<Animation>();
        EmoteSerializer.serializeEmotes(result, target);
        assertEquals(2, result.size());
        assertTrue(result.values().stream().anyMatch(a -> a.data().getRaw("song") != null));
        Files.writeString(target.resolve("sample.png"), "keep");
        Files.delete(target.resolve("sample.json"));
        assertEquals(1, LibraryImport.copy(target, files).added());
        assertEquals("keep", Files.readString(target.resolve("sample.png")));
    }

    @Test void distinctLibraries() throws Exception {
        String template = Files.readString(Path.of("../pal/src/test/resources/fixtures/joints.json"));
        int previous = 0;
        for (int count : new int[]{10,50,100,250,500,1000}) {
            while (previous < count) {
                UUID id = new UUID(42, ++previous);
                Files.writeString(temp.resolve(previous+".json"),
                        template.replace("e0e0fc4e-6862-4234-9775-76e722c491aa", id.toString()));
            }
            for (int pass = 0; pass < 2; pass++) {
                var animations = new UUIDMap<Animation>();
                long start = System.nanoTime();
                EmoteSerializer.serializeEmotes(animations, temp);
                System.out.printf("LIBRARY,%d,%d,%d,%d%n", count, pass, animations.size(), System.nanoTime() - start);
                assertEquals(count, animations.size());
            }
        }
    }
}
