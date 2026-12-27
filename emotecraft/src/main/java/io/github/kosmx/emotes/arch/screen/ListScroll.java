// Unofficial backport by Vorian, 2026-12-27.
package io.github.kosmx.emotes.arch.screen;

/** EmoteListWidget.filter adds a 13px header. AbstractSelectionList.contentHeight
 * adds four pixels once, independently of the row drawing inset. */
final class ListScroll {
    private ListScroll() {}

    static int content(int rows, int rowHeight, boolean wide) {
        return rows * rowHeight + (wide ? 13 + 4 : 0);
    }

    static int thumb(int viewport, int content, boolean wide) {
        int scaled = (int) ((float) viewport * viewport / Math.max(1, content));
        return wide ? Math.min(viewport - 8, Math.max(32, scaled)) : Math.max(3, scaled);
    }
}
