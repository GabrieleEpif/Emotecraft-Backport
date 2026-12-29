// Searchables integration adapted from build 176 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.arch.screen;

import com.blamejared.searchables.api.SearchableComponent;
import com.blamejared.searchables.api.SearchableType;
import com.blamejared.searchables.api.autcomplete.AutoCompletingEditBox;
import com.blamejared.searchables.api.context.ContextVisitor;
import com.blamejared.searchables.api.context.SearchContext;
import com.blamejared.searchables.lang.StringSearcher;
import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.api.events.client.ClientEmoteAPI;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import java.util.*;
import java.util.function.Predicate;

final class AdvancedSearch {
    private static final String[] FIELDS = {"name","description","author","fileName","folderpath"};
    private static Optional<String> value(Animation animation, String field) {
        return Optional.of(EmoteVisuals.label(animation, field).getString()).filter(s -> !s.isBlank());
    }

    private static final SearchableType<Animation> TYPE = new SearchableType.Builder<Animation>()
            .defaultComponent(SearchableComponent.create("default", a -> value(a,"name"),
                    (a, term) -> {
                        String q = term.toLowerCase(Locale.ROOT);
                        for (String key : FIELDS)
                            if (value(a,key).orElse("").toLowerCase(Locale.ROOT).contains(q)) return true;
                        return false;
                    }))
            .component(SearchableComponent.create("name", a -> value(a,"name")))
            .component(SearchableComponent.create("description", a -> value(a,"description")))
            .component(SearchableComponent.create("author", a -> value(a,"author")))
            .component(SearchableComponent.create("fileName", a -> value(a,"fileName")))
            .build();

    static Predicate<Animation> predicate(String query) {
        Optional<SearchContext<Animation>> context = StringSearcher.search(query, new ContextVisitor<>());
        return context.map(c -> c.createPredicate(TYPE)).orElse(a -> true);
    }

    static TextFieldWidget create(TextRenderer font, int x, int y, int width) {
        return new AutoCompletingEditBox<>(font,x,y,width,18,Text.translatable("legacy.search"),
                TYPE, () -> List.copyOf(ClientEmoteAPI.clientAnimations()));
    }

    static boolean over(TextFieldWidget box, double x, double y) {
        return ((AutoCompletingEditBox<?>)box).autoComplete().isMouseOver(x,y);
    }

    static boolean click(TextFieldWidget box, double x, double y, int button) {
        return ((AutoCompletingEditBox<?>)box).autoComplete().mouseClicked(x,y,button);
    }

    static boolean scroll(TextFieldWidget box, double x, double y, double amount) {
        return ((AutoCompletingEditBox<?>)box).autoComplete().mouseScrolled(x,y,amount);
    }

    static void render(TextFieldWidget box, MatrixStack matrices, int x, int y, float delta) {
        ((AutoCompletingEditBox<?>)box).autoComplete().render(matrices,x,y,delta);
    }
}
