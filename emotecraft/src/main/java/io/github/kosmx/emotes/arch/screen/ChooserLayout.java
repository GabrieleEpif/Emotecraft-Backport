// Derived from build 176 PreviewFastChooseWidget and PlayerChooseElement. Port by Vorian.
package io.github.kosmx.emotes.arch.screen;

import com.zigythebird.playeranimcore.easing.EasingType;
import it.unimi.dsi.fastutil.floats.Float2FloatFunction;

/** The index in storage is stable. Only geometry and pointing change between modes. */
final class ChooserLayout {
    private static final Float2FloatFunction CURVE = EasingType.EASE_IN_CIRC.buildTransformer(null);
    private static final int[] DX = {-1,0,1,-1,1,-1,0,1}, DY = {-1,-1,-1,0,0,1,1,1};
    private final int[] x = new int[8], y = new int[8], labelX = new int[8], labelY = new int[8];
    private float remaining;
    private int half;

    ChooserLayout(boolean animated) { remaining = animated ? 1f : 0f; }
    void tick() { remaining = Math.max(0f, remaining - 0.15f); }
    float progress() { return 1f - CURVE.get(remaining); }
    int x(int i) { return x[i]; }
    int y(int i) { return y[i]; }
    int labelX(int i) { return labelX[i]; }
    int labelY(int i) { return labelY[i]; }
    int half() { return half; }

    static boolean highlight(boolean playback, boolean occupied, boolean binding) {
        return playback ? occupied : !binding;
    }

    static int pagePadding(int half, int textWidth) {
        return Math.max((12 + textWidth) / 2 + 2, half);
    }

    static boolean arrowHit(double dx, double dy, int padding) {
        double offset = dx < 0 ? dx + padding : dx - padding;
        return offset >= -6 && offset < 6 && dy >= -8 && dy < 9;
    }

    // Each modern MultiLineTextWidget occupies nine pixels per text line.
    static int assignmentY(int keyY, int lines, int halfSide, int height) {
        return Math.min(height - 36 - halfSide, keyY + 20 + 8 + 9 * lines + 4 + halfSide);
    }

    void update(int cx, int cy, int side, boolean circle) {
        half = Math.max(1, side / 8);
        float progress = progress();
        float t = 1f - progress;
        for (int i = 0; i < 8; i++) {
            double angle = 45 * i * 0.0174533;
            double dx = circle ? Math.sin(angle) : DX[i];
            double dy = circle ? Math.cos(angle) : DY[i];
            if (circle) {
                x[i] = (int) (cx + side * .36 * dx * progress);
                y[i] = (int) (cy + side * .36 * dy * progress);
            } else {
                float distance = half * 2.5f * progress;
                // PlayerChooseSquareElement uses size / 2F, unlike the circular selector.
                float fraction = (side & 1) * .5f;
                x[i] = Math.round(cx + fraction + DX[i] * distance);
                y[i] = Math.round(cy + fraction + DY[i] * distance);
            }
            double scale = half / Math.max(Math.abs(dx), Math.abs(dy)) + (14 + half * .5 * t) / Math.hypot(dx, dy);
            labelX[i] = (int) Math.round(x[i] + t * (cx - x[i]) + scale * dx);
            labelY[i] = (int) Math.round(y[i] + t * (cy - y[i]) + scale * dy);
        }
    }

    int hit(double mx, double my) {
        if (progress() <= .9f) return -1;
        for (int i = 0; i < 8; i++)
            if (mx >= x[i]-half && mx < x[i]+half && my >= y[i]-half && my < y[i]+half) return i;
        return -1;
    }
}
