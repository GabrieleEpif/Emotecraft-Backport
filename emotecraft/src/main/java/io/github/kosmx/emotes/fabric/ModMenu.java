package io.github.kosmx.emotes.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import io.github.kosmx.emotes.arch.screen.EmoteMenu;

public final class ModMenu implements ModMenuApi {
    @Override public ConfigScreenFactory<?> getModConfigScreenFactory() { return EmoteMenu::new; }
}
