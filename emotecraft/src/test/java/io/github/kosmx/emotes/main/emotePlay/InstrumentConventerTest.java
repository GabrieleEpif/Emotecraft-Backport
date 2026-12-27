package io.github.kosmx.emotes.main.emotePlay;

import net.minecraft.util.Identifier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InstrumentConventerTest {
    @Test
    void resolvesResourcePackPathsInUpstreamOrder() {
        var file = new Identifier("demo:sounds/notes/a.ogg");
        for (String path : new String[]{"demo:notes/a", "demo/notes/a"}) {
            assertEquals(new Identifier("demo:notes/a"), InstrumentConventer.resolveFile(path, file::equals));
        }
        assertEquals(new Identifier("minecraft:demo/notes/a"),
                InstrumentConventer.resolveFile("demo/notes/a", id -> true));
        assertNull(InstrumentConventer.resolveFile("missing", id -> false));
    }

    @Test
    void rejectsTraversalBeforeResourceLookup() {
        for (String path : new String[]{"../outside", "a/../b", "/absolute", "a//b", "demo:../bad", ""}) {
            assertNull(InstrumentConventer.resolveFile(path, id -> fail(id.toString())), path);
        }
    }
}
