package io.github.kosmx.emotes.arch.screen;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProfileTextTest {
    @Test void positionsNamesLayersAndSignedWords() {
        var tree = JsonParser.parseString("""
            ["テスト",{"text":"A","extra":[{"player":{"id":[-1,2,-3,4]},"hat":false},"B",
              {"translate":"%s","with":[{"player":"Demo"}]}]}, "C",
              {"player":{"id":"ffffffff-0000-0002-ffff-fffd00000004"},"extra":[" D"]}]
            """);
        var heads = new ArrayList<ProfileText.Head>();
        ProfileText.prepare(tree,heads,0);
        var extra = tree.getAsJsonArray().get(1).getAsJsonObject().getAsJsonArray("extra");
        assertEquals(3, heads.size());
        assertEquals(UUID.fromString("ffffffff-0000-0002-ffff-fffd00000004"),heads.get(0).id());
        assertEquals(heads.get(0).id(),heads.get(2).id());
        assertFalse(heads.get(0).hat());
        assertTrue(heads.get(2).hat());
        assertEquals("Demo",heads.get(1).name());
        assertEquals("\ufffc",extra.get(0).getAsJsonObject().get("text").getAsString());
        assertEquals("B",extra.get(1).getAsString());
        assertEquals("emotecraft:head/2",tree.getAsJsonArray().get(3).getAsJsonObject().get("insertion").getAsString());
    }

    @Test void invalidProfileAndSearchDoNotLoseAdjacentText() {
        for (String id : new String[]{"[]","null","[0,1,2,3]","\"invalid\""}) {
            var tree = JsonParser.parseString("{\"player\":{\"id\":"+id+"},\"extra\":[\"Alice\"]}");
            ProfileText.prepare(tree,null,0);
            assertEquals("{\"extra\":[\"Alice\"],\"text\":\"\"}",tree.toString());
        }
    }

    @Test void limitTextRecursion() {
        var deep = JsonParser.parseString("[".repeat(70)+"1"+"]".repeat(70));
        assertThrows(IllegalArgumentException.class, () -> ProfileText.prepare(deep,null,0));
    }
}
