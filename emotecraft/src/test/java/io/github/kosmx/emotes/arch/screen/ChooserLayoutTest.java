package io.github.kosmx.emotes.arch.screen;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChooserLayoutTest {
    @Test void oddSquareUsesTheFractionalCenterOfTheGrid() {
        var grid = new ChooserLayout(false);
        int y = ChooserLayout.assignmentY(46,3,78,360);
        assertEquals(183,y);
        grid.update(429,y,157,false);
        assertEquals(19,grid.half());
        // Top-left, centre-top and bottom-right from the 1280 by 720 original at GUI scale 2.
        assertEquals(363,grid.x(0)-grid.half());
        assertEquals(117,grid.y(0)-grid.half());
        assertEquals(430,grid.x(1));
        assertEquals(477,grid.x(7));
        assertEquals(231,grid.y(7));
        grid.update(429,y,157,true);
        assertEquals(429,grid.x(0));
        assertEquals(239,grid.y(0));
    }

    @Test void recipePageArrowsKeepTheirTwelveBySeventeenHitArea() {
        assertEquals(34,ChooserLayout.pagePadding(34,6));
        assertEquals(14,ChooserLayout.pagePadding(10,12));
        assertEquals(19,ChooserLayout.pagePadding(19,6));
        for (int x : new int[]{-34,34}) {
            assertTrue(ChooserLayout.arrowHit(x-6,-8,34));
            assertTrue(ChooserLayout.arrowHit(x+5.9,8.9,34));
            assertFalse(ChooserLayout.arrowHit(x-6.1,0,34));
            assertFalse(ChooserLayout.arrowHit(x+6,0,34));
            assertFalse(ChooserLayout.arrowHit(x,9,34));
        }
        assertFalse(ChooserLayout.arrowHit(0,0,34));
    }

    @Test void originalHoverRulesDistinguishPickerAndAssignment() {
        assertTrue(ChooserLayout.highlight(true,true,false));
        assertFalse(ChooserLayout.highlight(true,false,false));
        assertTrue(ChooserLayout.highlight(false,false,false));
        assertFalse(ChooserLayout.highlight(false,true,true));
    }

    @Test void quietPeriodRestartsWhenTheListMoves() {
        var preview = new PreviewTiming();
        assertEquals(0f,preview.alpha());
        preview.playing();
        assertEquals(1f,preview.alpha());
        preview.moved(40);
        preview.moved(240);
        assertTrue(preview.scrolling(639));
        assertFalse(preview.scrolling(640));
        for (int tick = 1; tick<=10; tick++) {
            preview.tickStopped();
            assertEquals(Math.pow(1-tick/10d,4), preview.alpha(), 1e-6);
        }
        preview.playing();
        assertEquals(1f,preview.alpha());
    }

    @Test void circularEasingAndHoverGate() {
        var layout = new ChooserLayout(true);
        for (int t = 0; t <= 7; t++) {
            layout.update(200, 120, 192, false);
            double v = Math.max(0, 1 - t * .15);
            assertEquals(Math.sqrt(1-v*v), layout.progress(), .00001);
            assertEquals(t < 4 ? -1 : 0, layout.hit(layout.x(0), layout.y(0)));
            layout.tick();
        }
        assertEquals(1f, layout.progress());
    }

    @Test void sameIndicesDifferentGeometry() {
        var layout = new ChooserLayout(false);
        for (boolean old : new boolean[]{true,false}) {
            layout.update(200, 120, 192, old);
            assertEquals(-1, layout.hit(200,120));
            for (int i = 0; i < 8; i++)
                assertEquals(i,layout.hit(layout.x(i), layout.y(i)));
            assertEquals(old ? 200 : 140, layout.x(0));
            assertEquals(old ? 189 : 60, layout.y(0));
        }
    }
}
