// Based on build 176 PageButton. Fabric 1.19.2 atlas adaptation by Vorian, 2026-12-27.
package io.github.kosmx.emotes.arch.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

final class PageButton extends ButtonWidget {
    private static final Identifier BOOK = new Identifier("minecraft", "textures/gui/recipe_book.png");
    private final boolean back, background;

    PageButton(int x, int y, boolean back, boolean background, PressAction action) {
        super(x, y, background ? 20 : 12, background ? 20 : 17, Text.empty(), action);
        this.back = back;
        this.background = background;
    }

    @Override public void renderButton(MatrixStack matrices, int mx, int my, float delta) {
        if (background) super.renderButton(matrices, mx, my, delta);
        drawArrow(matrices, x + (width-12)/2, y + (height-17)/2, back, active && isHovered());
    }

    @Override protected MutableText getNarrationMessage() {
        return getNarrationMessage(Text.translatable(background ? "gui.back" : back ? "spectatorMenu.previous_page" : "spectatorMenu.next_page"));
    }

    // Same 12 by 17 sprites as RecipeBookResults, including its hover row.
    static void drawArrow(MatrixStack m, int left, int top, boolean back, boolean hover) {
        RenderSystem.setShaderTexture(0, BOOK);
        RenderSystem.setShaderColor(1,1,1,1);
        drawTexture(m, left, top, back ? 14f : 1f, hover ? 226f : 208f, 12, 17, 256, 256);
    }
}
