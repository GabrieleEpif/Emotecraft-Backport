package io.github.kosmx.emotes.arch.screen;

import io.github.kosmx.emotes.common.SerializableConfig.*;
import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import java.util.*;
import static org.lwjgl.glfw.GLFW.*;

public final class ConfigScreen extends Screen {
    private final Screen parent;
    private record Row(Text heading, ConfigEntry<?> option) {}
    private int cursor = -1;
    private final List<Row> entries = new ArrayList<>();
    private int scroll;
    private FloatConfigEntry dragging;

    private void slide(double x) {
        double fraction = Math.max(0, Math.min(1, (x - (width - 140)) / 120.0));
        dragging.setConfigVal(dragging.min + Math.round(fraction * 1024) / 1024.0 * (dragging.max - dragging.min));
    }

    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if (button != 0 || dragging == null) return super.mouseDragged(x,y,button,dx,dy);
        slide(x);
        return true;
    }

    private void finishSlide() {
        if (dragging != null) {
            dragging = null;
            EmotecraftClientFabricMod.save();
        }
    }

    @Override public boolean mouseReleased(double x,double y,int button) {
        if (button != 0 || dragging == null) return super.mouseReleased(x,y,button);
        finishSlide();
        return true;
    }

    @Override public void removed() {
        finishSlide();
        super.removed();
    }

    public ConfigScreen(Screen parent) {
        super(Text.translatable("emotecraft.otherconfig"));
        this.parent = parent;
        refreshEntries();
    }

    private void refreshEntries() {
        entries.clear();
        var config = EmotecraftClientFabricMod.config();
        category("general", config.basics);
        category("expert", config.expert);
        category("legacy", config.legacy);
    }

    private void category(String name, List<ConfigEntry<?>> options) {
        boolean first = true;
        for (var option : options) {
            if (!option.showEntry() && !EmotecraftClientFabricMod.config().showHiddenConfig.get()) continue;
            if (!(option.get() instanceof Boolean || option.get() instanceof Enum<?> || option instanceof FloatConfigEntry)) continue;
            if (first) entries.add(new Row(Text.translatable("emotecraft.otherconfig.category."+name), null));
            first = false;
            entries.add(new Row(null, option));
        }
    }

    private void focusRow(int index) {
        cursor = index;
        if (index >= entries.size()) return;
        if (index <= scroll || index >= scroll + capacity()) {
            scroll = Math.max(0, index - (index <= scroll ? 1 : capacity()-1));
        }
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        int count = entries.size() + children().size();
        if (key == GLFW_KEY_TAB || key == GLFW_KEY_DOWN || key == GLFW_KEY_UP) {
            finishSlide();
            int step = key == GLFW_KEY_UP || (key == GLFW_KEY_TAB && (mods & GLFW_MOD_SHIFT) != 0) ? -1 : 1;
            int next = cursor < 0 && step < 0 ? 0 : cursor;
            do next = Math.floorMod(next + step, count);
            while (next < entries.size() && entries.get(next).option() == null);
            focusRow(next);
            return true;
        }
        boolean activate = key == GLFW_KEY_ENTER || key == GLFW_KEY_KP_ENTER || key == GLFW_KEY_SPACE;
        if (cursor >= entries.size() && activate) {
            ((ButtonWidget)children().get(cursor-entries.size())).onPress();
            return true;
        }
        if (cursor >= 0 && cursor < entries.size() && (activate || key == GLFW_KEY_LEFT || key == GLFW_KEY_RIGHT)) {
            var option = entries.get(cursor).option();
            int direction = key == GLFW_KEY_LEFT ? -1 : 1;
            if (option instanceof FloatConfigEntry number && !activate) {
                double step = (number.max-number.min)/1024.0;
                number.setConfigVal(Math.max(number.min, Math.min(number.max, number.getConfigVal()+step*direction)));
                EmotecraftClientFabricMod.save();
            } else change(option, direction);
            return true;
        }
        return super.keyPressed(key,scan,mods);
    }

    private int capacity() { return (height-55)/22; }
    @Override protected void init() {
        cursor = -1;
        scroll = Math.max(0, Math.min(scroll, entries.size()-capacity()));
        int side = Math.min(85, (width-30)/3);
        int middle = Math.min(140, width-30-2*side);
        int left = (width-middle)/2;
        addDrawableChild(new ButtonWidget(left-side-5,height-25,side,20,Text.translatable("controls.reset"),
                b -> client.setScreen(new net.minecraft.client.gui.screen.ConfirmScreen(this::resetAll,
                        Text.translatable("emotecraft.resetConfig.title"), Text.translatable("emotecraft.resetConfig.message")))));
        addDrawableChild(new ButtonWidget(left,height-25,middle,20,Text.translatable("gui.done"), b -> close()));
        addDrawableChild(new ButtonWidget(left+middle+5,height-25,side,20,Text.translatable("emotecraft.options.export"),
                b -> client.setScreen(new ExportMenu(this, null))));
    }

    private void resetAll(boolean confirmed) {
        if (confirmed) {
            EmotecraftClientFabricMod.config().iterate(ConfigEntry::resetToDefault);
            EmotecraftClientFabricMod.save();
            io.github.kosmx.emotes.main.network.ClientEmotePlay.reload();
            refreshEntries();
            scroll = 0;
        }
        client.setScreen(this);
    }

    @SuppressWarnings({"unchecked","rawtypes"})
    private void change(ConfigEntry entry, int direction) {
        if (entry.get() instanceof Boolean b) entry.set(!b);
        else if (entry.get() instanceof Enum<?> e) {
            Object[] values=e.getDeclaringClass().getEnumConstants();
            entry.set(values[Math.floorMod(e.ordinal()+direction,values.length)]);
        } else if (entry instanceof FloatConfigEntry f) {
            double step = f.step>0 ? f.step : (f.max-f.min)/50;
            f.setConfigVal(Math.max(f.min,Math.min(f.max,f.getConfigVal()+direction*step)));
        }
        EmotecraftClientFabricMod.save();
        if (entry == EmotecraftClientFabricMod.config().loadBuiltinEmotes)
            io.github.kosmx.emotes.main.network.ClientEmotePlay.reload();
        if (entry == EmotecraftClientFabricMod.config().showHiddenConfig) {
            refreshEntries();
            if (cursor >= 0) {
                cursor = -1;
                for (int i=0;i<entries.size();i++) if (entries.get(i).option() == entry) focusRow(i);
            }
            scroll = Math.max(0, Math.min(scroll, entries.size() - capacity()));
        }
    }

    @Override public boolean mouseScrolled(double x,double y,double delta) {
        finishSlide();
        cursor = -1;
        scroll = Math.max(0,Math.min(entries.size()-capacity(),scroll-(int)delta));
        return true;
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        cursor = -1;
        int i=(int)((y-25)/22);
        if (y>=25 && i<capacity() && i+scroll<entries.size()) {
            var entry = entries.get(i+scroll).option();
            if (entry == null || button > 1 || x < 10 || x >= width-10) return false;
            if (button == 0 && x >= width-140 && x <= width-20 && entry instanceof FloatConfigEntry number) {
                dragging = number;
                slide(x);
            } else change(entry,button==1?-1:1);
            return true;
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public void render(MatrixStack m,int x,int y,float delta) {
        renderBackground(m);
        drawCenteredText(m,textRenderer,title,width/2,8,0xffffff);
        Text tip = null;
        for (int i=0;i<capacity() && i+scroll<entries.size();i++) {
            var row=entries.get(i+scroll);
            int top=25+i*22;
            if (row.heading()!=null) {
                drawCenteredText(m,textRenderer,row.heading(),width/2,top+6,0xffdb60);
                continue;
            }
            var entry = row.option();
            boolean over = cursor < 0 ? y>=top && y<top+22 : cursor == i+scroll;
            String key="emotecraft.otherconfig."+entry.getName();
            fill(m,10,top,width-10,top+20,over?0xca315371:0x970e1620);
            textRenderer.drawWithShadow(m,textRenderer.trimToWidth(Text.translatable(key).getString(),width-155),16,top+6,0xffffff);
            if (entry instanceof FloatConfigEntry number) {
                double position = (number.getConfigVal()-number.min)/(number.max-number.min);
                int marker = width-140+(int)Math.round(120*Math.max(0, Math.min(1, position)));
                fill(m,width-140,top+17,width-20,top+18,0xff859cab);
                fill(m,marker-2,top+15,marker+2,top+20,0xff9be1ff);
            }
            String value=entry instanceof FloatConfigEntry f ? String.format(Locale.ROOT,"%.3f",f.getTextVal()) : entry.get().toString();
            textRenderer.drawWithShadow(m,value,width-17-textRenderer.getWidth(value),top+6,0x9be1ff);
            if (cursor < 0 && over && entry.hasTooltip) tip = Text.translatable(key+".tooltip");
        }
        super.render(m,x,y,delta);
        if (cursor >= entries.size()) {
            var button = (ButtonWidget)children().get(cursor-entries.size());
            fill(m,button.x,button.y+19,button.x+button.getWidth(),button.y+21,0xff9be1ff);
        }
        if (tip!=null) renderOrderedTooltip(m,textRenderer.wrapLines(tip,Math.max(1, width/2 - 28)),x,y);
    }
    @Override public void close() { client.setScreen(parent); }
}
