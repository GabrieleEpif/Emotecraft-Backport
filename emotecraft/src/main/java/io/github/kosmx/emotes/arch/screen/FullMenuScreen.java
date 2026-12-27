// Adapted for Fabric 1.19.2 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.arch.screen;

import net.minecraft.client.gui.screen.Screen;

/** Shared library view in immediate-play mode, without assignment controls. */
public final class FullMenuScreen extends EmoteMenu {
    public FullMenuScreen(Screen parent) { super(parent, true); }
}
