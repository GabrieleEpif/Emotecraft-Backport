package io.github.kosmx.emotes.arch.screen;

import net.minecraft.client.gui.widget.ButtonWidget;
import io.github.kosmx.emotes.api.events.client.ClientEmoteAPI;
import io.github.kosmx.emotes.arch.network.client.ClientNetwork;
import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;
import io.github.kosmx.emotes.main.config.CloseWheel;
import io.github.kosmx.emotes.main.network.ClientEmotePlay;
import io.github.kosmx.emotes.main.network.ClientPacketManager;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import static io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod.config;

public final class FastMenuScreen extends Screen {
    static int page;
    private ChooserTiles tiles;
    private Text warning;
    private java.util.List<net.minecraft.text.OrderedText> warningLines;
    private int header, side;
    private int revision;
    @Override protected void init() {
        if (tiles != null) tiles.close();
        tiles = new ChooserTiles(true);
        addDrawableChild(new ButtonWidget(width/2-124, height-26, 120,20,Text.translatable("gui.cancel"),b -> close()));
        addDrawableChild(new ButtonWidget(width/2+4, height-26, 120,20,Text.translatable("emotecraft.emotelist"),
                b -> client.setScreen(new FullMenuScreen(this))));
        revision = ClientEmotePlay.revision();
        warning = ClientNetwork.INSTANCE.isActive()
                ? (ClientPacketManager.isInstanceOutdatedForStreaming(ClientNetwork.INSTANCE)
                    ? Text.translatable("emotecraft.different_server") : null)
                : Text.translatable(ClientPacketManager.isAvailableProxy() ? "emotecraft.only_proxy" : "emotecraft.no_server");
        warningLines = warning == null ? java.util.List.of() : textRenderer.wrapLines(warning,width-24);
        header = warning == null ? 0 : Math.max(2,Math.min(warningLines.size(),3))*textRenderer.fontHeight;
        side = Math.min(512,Math.round(Math.min(width, height-header)*.8f));
    }
    public FastMenuScreen() { super(Text.translatable("key.emotecraft.fastchoose")); }
    private int centerY() {
        // Keep space for the footer on the smallest supported GUI scales.
        if (height < 320) return (height - 36 + header) / 2;
        return Math.min(height - 29 - (int)Math.ceil(side*.485),
                header + Math.max(30,(height - header - 36 - side)/2) + side/2);
    }
    private void updateLayout() {
        tiles.layout.update(width/2,centerY(),side,config().oldChooseWheel.get());
    }
    private int padding(String number) {
        return ChooserLayout.pagePadding(tiles.layout.half(),textRenderer.getWidth(number));
    }

    @Override public void render(MatrixStack m,int x,int y,float delta) {
        updateLayout();
        if (warning != null) {
            var lines = warningLines;
            for (int j=0;j<Math.min(lines.size(),3);j++) {
                var line = lines.get(j);
                textRenderer.drawWithShadow(m,line,(width-textRenderer.getWidth(line))/2f,5+j*10,0xff5555);
            }
        }
        int cx=width/2, cy=centerY();
        String number = Integer.toString(page+1);
        drawCenteredText(m,textRenderer,number,cx,cy-4,0xffffff);
        int spacing = padding(number);
        boolean hover = ChooserLayout.arrowHit(x-cx,y-cy,spacing);
        PageButton.drawArrow(m,cx-spacing-6,cy-8,true,hover && x<cx);
        PageButton.drawArrow(m,cx+spacing-6,cy-8,false,hover && x>=cx);
        Text tooltip = tiles.draw(m,textRenderer,x,y,page,false);
        super.render(m,x,y,delta);
        if (tooltip != null) renderTooltip(m,tooltip,x,y);
    }

    private boolean choose(int i) {
        if (i<0) return false;
        var animation = ClientEmotePlay.find(config().fastMenuEmotes[page][i]);
        if (animation == null || !ClientEmotePlay.playFromInput(animation)) return false;
        close();
        return true;
    }

    private void turnPage(int change) {
        page = Math.floorMod(page + change,config().fastMenuEmotes.length);
        tiles.close();
    }

    @Override public boolean mouseScrolled(double x, double y, double amount) {
        turnPage(-(int)Math.signum(amount));
        return true;
    }
    @Override public boolean mouseClicked(double x, double y, int button) {
        if (config().closeWheelType.get()==CloseWheel.PRESS && EmotecraftClientFabricMod.WHEEL.matchesMouse(button)) {
            close();
            return true;
        }
        if (button == 1) {
            ClientEmoteAPI.stopEmote();
            close();
            return true;
        }
        if (super.mouseClicked(x,y,button)) return true;
        if (button != 0) return false;
        updateLayout();
        double dx = x-width/2;
        if (ChooserLayout.arrowHit(dx,y-centerY(),padding(Integer.toString(page+1)))) {
            turnPage(dx < 0 ? -1 : 1);
            return true;
        }
        int i = tiles.layout.hit(x,y);
        if (i >= 0 && ClientEmotePlay.find(config().fastMenuEmotes[page][i]) != null) return choose(i);
        if (i >= 0 || (Math.abs(dx)<10 && Math.abs(y-centerY())<10)) {
            client.setScreen(new FullMenuScreen(this));
            return true;
        }
        return false;
    }
    @Override public boolean mouseReleased(double x,double y,int button) {
        if (config().closeWheelType.get()==CloseWheel.HOLD && EmotecraftClientFabricMod.WHEEL.matchesMouse(button)) {
            close();
            return true;
        }
        return super.mouseReleased(x,y,button);
    }
    @Override public boolean keyPressed(int key, int scan, int mods) {
        if (config().enableWheelKeyboardNav.get()) {
            if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_8 && choose(key-GLFW.GLFW_KEY_1)) return true;
            if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
                turnPage(key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
                return true;
            }
        }
        if (config().closeWheelType.get()==CloseWheel.PRESS && EmotecraftClientFabricMod.WHEEL.matchesKey(key,scan)) {
            close();
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean keyReleased(int key, int scan, int mods) {
        if (config().closeWheelType.get() == CloseWheel.HOLD && EmotecraftClientFabricMod.WHEEL.matchesKey(key,scan)) {
            close();
            return true;
        }
        return super.keyReleased(key,scan,mods);
    }
    @Override public void tick() {
        if (revision != ClientEmotePlay.revision()) {
            revision = ClientEmotePlay.revision();
            tiles.close();
        }
        tiles.tick();
    }
    @Override public void removed() { tiles.close(); }
    @Override public boolean shouldPause() { return false; }
}
