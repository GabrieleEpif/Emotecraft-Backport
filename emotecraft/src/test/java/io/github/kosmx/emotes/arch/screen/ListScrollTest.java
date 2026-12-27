package io.github.kosmx.emotes.arch.screen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ListScrollTest {
    @Test void matchesTheTwoRecordedListsAtGuiScaleTwo() {
        assertEquals(356, 2 * ListScroll.thumb(294, ListScroll.content(13, 36, true), true));
        assertEquals(330, 2 * ListScroll.thumb(294, ListScroll.content(14, 36, true), true));
    }

    @Test void clampsThumbAndKeepsTheSmallLayout() {
        assertEquals(286, ListScroll.thumb(294, 295, true));
        assertEquals(32, ListScroll.thumb(294, 36017, true));
        assertEquals(210, ListScroll.content(10, 21, false));
        assertEquals(3, ListScroll.thumb(100, 21000, false));
    }
}
