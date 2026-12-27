package io.github.kosmx.emotes.main.network;

import com.google.gson.JsonParser;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LibraryEntriesTest {
    private static Animation load(String filename, UUID id) throws Exception {
        var node = JsonParser.parseString(Files.readString(Path.of("../pal/src/test/resources/fixtures", filename))).getAsJsonObject();
        node.addProperty("uuid", id.toString());
        node.addProperty("name", id.toString());
        return UniversalAnimLoader.loadAnimations(node).values().iterator().next();
    }

    @Test void firstEquivalentAnimationIsVisibleAndAliasesStayAddressable() throws Exception {
        var first = load("joints.json", new UUID(0, 1));
        var alias = load("joints.json", new UUID(0, 2));
        var other = load("simple.json", new UUID(0, 3));
        Map<UUID, Animation> library = new LinkedHashMap<>();
        for (var clip : List.of(first, alias, other)) library.put(clip.uuid(), clip);
        var entries = ClientEmotePlay.entries(library, Map.of());
        assertEquals(2, entries.size());
        assertSame(first, entries.get(0));
        assertSame(other, entries.get(1));
        assertSame(alias, library.get(alias.uuid()));
        assertThrows(UnsupportedOperationException.class, entries::clear);
    }

    @Test void serverIdentityWinsAndPermissionsStaySeparate() throws Exception {
        UUID id = new UUID(0, 7);
        var local = load("simple.json", id);
        var shared = load("joints.json", id);
        var alias = load("joints.json", new UUID(0, 8));
        var entries = ClientEmotePlay.entries(Map.of(id, local), Map.of(id, shared, alias.uuid(), alias));
        assertEquals(Set.of(id,alias.uuid()), Set.copyOf(entries.stream().map(Animation::uuid).toList()));
        assertFalse(entries.contains(local));
    }
}
