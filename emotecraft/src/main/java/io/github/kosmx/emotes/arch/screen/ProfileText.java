// Adaptation of 1.21.11 ObjectContents and PlayerSprite for Emotecraft only, by Vorian.
package io.github.kosmx.emotes.arch.screen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Keep the vanilla style and bidi traversal. A sprite occupies one object character
 *  inside that traversal, including in an extra, an array or a translated argument. */
final class ProfileText {
    record Head(UUID id, String name, boolean hat) {
        private Identifier texture() {
            var network = MinecraftClient.getInstance().getNetworkHandler();
            var entry = network == null ? null : id != null ? network.getPlayerListEntry(id)
                    : name != null ? network.getPlayerListEntry(name) : null;
            return entry == null ? DefaultSkinHelper.getTexture(id == null ? new UUID(0,0) : id)
                    : entry.getSkinTexture();
        }

        void draw(MatrixStack m, int x, int y, int color) {
            RenderSystem.setShaderTexture(0, texture());
            RenderSystem.enableBlend();
            try {
                for (int shadow = 1; shadow >= 0; shadow--) {
                    float scale = shadow == 0 ? 1f/255 : .25f/255;
                    RenderSystem.setShaderColor((color >> 16 & 255)*scale, (color >> 8 & 255)*scale,
                            (color & 255)*scale, 1);
                    DrawableHelper.drawTexture(m,x+shadow,y+shadow,8,8,8,8,64,64);
                    if (hat) DrawableHelper.drawTexture(m,x+shadow,y+shadow,40,8,8,8,64,64);
                }
            } finally {
                RenderSystem.setShaderColor(1,1,1,1);
                RenderSystem.disableBlend();
            }
        }
    }

    static UUID uuid(JsonElement id) {
        if (id == null) return null;
        if (id.isJsonPrimitive()) return UUID.fromString(id.getAsString());
        var parts = id.getAsJsonArray();
        if (parts.size() != 4) return null;
        return new UUID((long)parts.get(0).getAsInt() << 32 | Integer.toUnsignedLong(parts.get(1).getAsInt()),
                (long)parts.get(2).getAsInt() << 32 | Integer.toUnsignedLong(parts.get(3).getAsInt()));
    }

    static void prepare(JsonElement value, List<Head> heads, int depth) {
        if (depth > 64) throw new IllegalArgumentException("Text nesting");
        if (value.isJsonArray()) {
            for (var item : value.getAsJsonArray()) prepare(item,heads,depth+1);
        } else if (value instanceof JsonObject node) {
            for (String key : List.of("extra","with")) {
                if (node.has(key)) prepare(node.get(key),heads,depth+1);
            }
            if (!node.has("player")) return;
            var profile = node.remove("player");
            boolean hat = !node.has("hat") || !node.get("hat").isJsonPrimitive() || node.get("hat").getAsBoolean();
            Head head = null;
            try {
                if (profile instanceof JsonObject obj) {
                    var id = uuid(obj.get("id"));
                    String name = obj.has("name") ? obj.get("name").getAsString() : null;
                    if (id != null || name != null) head = new Head(id,name,hat);
                } else if (profile.isJsonPrimitive() && profile.getAsJsonPrimitive().isString()) {
                    head = new Head(null,profile.getAsString(),hat);
                }
            } catch (RuntimeException invalid) {
                // A malformed optional profile must not discard its siblings.
            }
            if (node.has("text") || node.has("translate")) return;
            if (head == null || heads == null) node.addProperty("text","");
            else {
                node.addProperty("text","\ufffc");
                node.addProperty("insertion","emotecraft:head/"+heads.size());
                heads.add(head);
            }
        }
    }

    private record Run(OrderedText text, Head head, int color, int width) {}
    private final List<Run> runs = new ArrayList<>();

    ProfileText(Text text, List<Head> heads, TextRenderer font) {
        if (heads.isEmpty()) {
            runs.add(new Run(text.asOrderedText(),null,0,font.getWidth(text)));
            return;
        }
        List<OrderedText> letters = new ArrayList<>();
        text.asOrderedText().accept((index, style, point) -> {
            String insertion = style.getInsertion();
            if (point == 0xfffc && insertion != null && insertion.startsWith("emotecraft:head/")) {
                int n;
                try { n = Integer.parseInt(insertion.substring("emotecraft:head/".length())); }
                catch (NumberFormatException ignored) { return true; }
                if (n >= 0 && n < heads.size()) {
                    flush(font,letters);
                    runs.add(new Run(null,heads.get(n),style.getColor()==null ? 0xffffff : style.getColor().getRgb(),
                            style.isBold() ? 9 : 8));
                    return true;
                }
            }
            letters.add(OrderedText.styled(point,style));
            return true;
        });
        flush(font,letters);
    }

    private void flush(TextRenderer font, List<OrderedText> letters) {
        if (letters.isEmpty()) return;
        OrderedText run = OrderedText.concat(List.copyOf(letters));
        runs.add(new Run(run,null,0,font.getWidth(run)));
        letters.clear();
    }

    int width() {
        int result = 0;
        for (var run : runs) result += run.width();
        return result;
    }

    void draw(TextRenderer font, MatrixStack matrices, int x, int y, int width, int color) {
        for (var run : runs) {
            if (width <= 0) break;
            if (run.head() != null) {
                if (width < run.width()) break;
                run.head().draw(matrices,x,y,run.color());
            } else if (run.width() <= width) {
                font.drawWithShadow(matrices,run.text(),x,y,color);
            } else {
                int available = width;
                OrderedText clipped = sink -> {
                    float[] used = {0};
                    return run.text().accept((i,s,c) -> {
                        used[0] += font.getTextHandler().getWidth(OrderedText.styled(c,s));
                        return used[0] <= available && sink.accept(i,s,c);
                    });
                };
                font.drawWithShadow(matrices,clipped,x,y,color);
                break;
            }
            x += run.width();
            width -= run.width();
        }
    }
}
