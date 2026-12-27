// Shared between playback and assignment. Each tile owns its own paused pose.
package io.github.kosmx.emotes.arch.screen;

import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.main.network.ClientEmotePlay;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import java.util.UUID;
import static io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod.config;

final class ChooserTiles extends DrawableHelper implements AutoCloseable {
    // Equivalent to the in-world menu background and two-row separators from 1.21.11.
    static final int LIGHT = 0x33ffffff, DARK = 0xbf000000, BACKGROUND = 0x70000000;

    static void panel(MatrixStack m, int left, int top, int width, int height, int opacity) {
        paintPanel(m,left,top,width,height,opacity<<24,(opacity*51/255<<24)|0xffffff,opacity*191/255<<24);
    }

    private static void paintPanel(MatrixStack m, int left, int top, int width, int height,
                                   int interior, int outer, int inner) {
        int right = left + width, bottom = top + height;
        fill(m,left+1,top+1,right-1,bottom-1,interior);
        fill(m,left,top-1,right,top,outer);
        fill(m,left,top,right,top+1,inner);
        fill(m,left-1,top,left,bottom,outer);
        fill(m,left,top,left+1,bottom,inner);
        fill(m,right,top,right+1,bottom,outer);
        fill(m,right-1,top,right,bottom,inner);
        fill(m,left,bottom-1,right,bottom,inner);
        fill(m,left,bottom,right,bottom+1,outer);
    }

    private static final String[] LABELS = {"1","2","3","4","5","6","7","8"};
    private final EmoteVisuals[] avatars = new EmoteVisuals[8];
    private final Animation[] clips = new Animation[8];
    final ChooserLayout layout;
    private final boolean playback;
    private int hovered = -1;

    ChooserTiles(boolean playback) {
        this.playback = playback;
        layout = new ChooserLayout(playback);
        for (int i = 0; i < 8; i++) avatars[i] = new EmoteVisuals();
    }

    void tick() {
        layout.tick();
        for (int i = 0; i < 8; i++) avatars[i].tick(i == hovered);
    }

    Text draw(MatrixStack m, TextRenderer font, int mouseX, int mouseY, int page, boolean binding) {
        hovered = layout.hit(mouseX,mouseY);
        Text tip = null;
        int s = layout.half();
        for (int i = 0; i < 8; i++) {
            int x = layout.x(i), y = layout.y(i);
            UUID id = config().fastMenuEmotes[page][i];
            Animation clip = ClientEmotePlay.find(id);
            if (clip != clips[i]) {
                avatars[i].clearPlayers();
                clips[i] = clip;
            }
            boolean over = i == hovered;
            boolean invalid = id != null && clip == null && !playback;
            paintPanel(m,x-s,y-s,2*s,2*s,BACKGROUND,LIGHT,DARK);
            if (over && ChooserLayout.highlight(playback, clip != null, binding))
                fill(m,x-s,y-s,x+s,y+s,0x80424242);
            if (clip != null) {
                if (!config().showIconsIfPossible.get() || !avatars[i].icon(m,clip,x-s,y-s,2*s))
                    avatars[i].preview(m,clip,x,y,2*s-2,true);
                if (playback && config().enableWheelKeyboardNav.get())
                    drawCenteredText(m,font,LABELS[i],layout.labelX(i),layout.labelY(i)-4,0xffffff);
                if (over) tip = EmoteVisuals.label(clip,"name");
            } else if (invalid) {
                float scale = Math.min(1f,(2*s-2f)/font.getWidth("INVALID"));
                if (scale >= .6f) {
                    m.push();
                    m.translate(x,y,0);
                    m.scale(scale,scale,1);
                    drawCenteredText(m,font,"INVALID",0,-4,0xff5555);
                    m.pop();
                } else drawCenteredText(m,font,"!",x,y-4,0xff5555);
                if (over) tip = Text.literal("INVALID").formatted(net.minecraft.util.Formatting.RED);
            }
        }
        return tip;
    }

    @Override public void close() {
        for (int i = 0; i < 8; i++) {
            avatars[i].close();
            clips[i] = null;
        }
        hovered = -1;
    }
}
