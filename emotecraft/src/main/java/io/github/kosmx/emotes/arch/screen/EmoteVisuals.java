// Modified for the unofficial backport by Vorian, 2026-12-22.
package io.github.kosmx.emotes.arch.screen;

import com.zigythebird.playeranimcore.animation.Animation;
import com.mojang.blaze3d.systems.RenderSystem;
import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.main.emotePlay.EmotePlayer;
import io.github.kosmx.emotes.main.network.ClientEmotePlay;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.OtherClientPlayerEntity;
import net.minecraft.client.texture.*;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import java.io.*;
import java.util.*;

final class EmoteVisuals implements AutoCloseable {
    // A private scoreboard keeps preview labels out of the wheel without changing live players.
    private static final net.minecraft.scoreboard.Team PREVIEW = new net.minecraft.scoreboard.Team(
            new net.minecraft.scoreboard.Scoreboard(), "emote_preview");
    static {
        PREVIEW.setNameTagVisibilityRule(net.minecraft.scoreboard.AbstractTeam.VisibilityRule.NEVER);
    }
    private final MinecraftClient mc = MinecraftClient.getInstance();
    // Own the native images. TextureManager.destroyTexture in 1.19.2 only releases the GL id.
    private final Map<UUID, Optional<NativeImageBackedTexture>> icons = new LinkedHashMap<>(96, .75f, true);
    private final Map<Animation,ProfileText> authors = new IdentityHashMap<>();

    private final Text authorPrefix = Text.translatable("emotecraft.emote.author");

    private ProfileText author(Animation animation) {
        return authors.computeIfAbsent(animation, a -> {
            var heads = new ArrayList<ProfileText.Head>();
            Object raw = a.data().getRaw("author");
            Text text = raw == null ? Text.empty() : component(raw,"author",heads);
            return new ProfileText(text,heads,mc.textRenderer);
        });
    }

    void drawAuthor(MatrixStack matrices, Animation animation, int center, int y, int width) {
        var line = author(animation);
        line.draw(mc.textRenderer,matrices,center-Math.min(width,line.width())/2,y,width,0xeeeeee);
    }

    void rowAuthor(MatrixStack matrices, Animation animation, int x, int y, int width) {
        var line = author(animation);
        if (line.width() == 0) return;
        Text prefix = authorPrefix;
        int labelWidth = mc.textRenderer.getWidth(prefix);
        if (width > labelWidth + 32) {
            mc.textRenderer.drawWithShadow(matrices,prefix,x,y,0xffaa00);
            x += labelWidth;
            width -= labelWidth;
        }
        line.draw(mc.textRenderer,matrices,x,y,width,0xffaa00);
    }

    private final Map<UUID, OtherClientPlayerEntity> previews = new HashMap<>();

    static Text label(Animation animation, String field) {
        Object raw = animation.data().getRaw(field);
        if (raw == null) return Text.literal(field.equals("name") ? animation.getNameOrId() : "");
        return component(raw, field);
    }

    static List<Text> badges(Animation animation) {
        Object raw = animation.data().getRaw("bages");
        if (!(raw instanceof List<?> || raw instanceof com.google.gson.JsonArray)) return List.of();
        List<Text> result = new ArrayList<>();
        for (Object value : animation.data().getList("bages")) {
            if (value == null) continue;
            var text = component(value, "bages");
            if (!text.getString().isBlank()) result.add(text);
        }
        return result;
    }

    private static Text component(Object raw, String field) {
        return component(raw,field,null);
    }

    private static Text component(Object raw, String field, List<ProfileText.Head> heads) {
        String str = raw.toString();
        if (str.startsWith("{") || str.startsWith("[") || str.startsWith("\"")) {
            try {
                if (str.contains("\"player\"")) {
                    var tree = com.google.gson.JsonParser.parseString(str);
                    ProfileText.prepare(tree,heads,0);
                    str = tree.toString();
                }
                if (str.startsWith("{") && str.contains("\"fallback")) {
                    var json = com.google.gson.JsonParser.parseString(str).getAsJsonObject();
                    var key = json.get("translate");
                    if (key != null && key.isJsonPrimitive()
                            && !net.minecraft.client.resource.language.I18n.hasTranslation(key.getAsString())) {
                        var fallback = json.get("fallback");
                        if (json.get("fallbacks") instanceof com.google.gson.JsonObject translations) {
                            var localized = translations.get(MinecraftClient.getInstance().options.language);
                            if (localized != null && localized.isJsonPrimitive()) fallback = localized;
                        }
                        if (fallback != null && fallback.isJsonPrimitive()) {
                            json.remove("translate");
                            json.addProperty("text", fallback.getAsString());
                            str = json.toString();
                        }
                    }
                }
                var text = Text.Serializer.fromJson(str);
                if (text != null) return text;
            } catch (RuntimeException | StackOverflowError e) {
                CommonData.LOGGER.debug("Invalid component in {}", field, e);
            }
        }
        return Text.literal(str);
    }

    private Optional<NativeImageBackedTexture> loadIcon(Animation animation) {
        var data = animation.data().getBinary("iconData");
        if (data == null || data.remaining() < 24 || data.remaining() > 1048576) return Optional.empty();
        int offset = data.position();
        if (data.getLong(offset) != 0x89504e470d0a1a0aL) return Optional.empty();
        int width = data.getInt(offset + 16), height = data.getInt(offset + 20);
        if (width <= 0 || height <= 0 || width > 512 || height > 512) return Optional.empty();
        byte[] bytes = new byte[data.remaining()];
        data.get(bytes);
        try {
            var texture = new NativeImageBackedTexture(NativeImage.read(new ByteArrayInputStream(bytes)));
            return Optional.of(texture);
        } catch (IOException | RuntimeException e) {
            CommonData.LOGGER.warn("Invalid emote icon {}", animation.uuid(), e);
            return Optional.empty();
        }
    }

    boolean icon(MatrixStack matrices, Animation animation, int x, int y, int size) {
        if (icons.size() >= 96 && !icons.containsKey(animation.uuid()))
            icons.remove(icons.keySet().iterator().next()).ifPresent(NativeImageBackedTexture::close);
        var icon = icons.get(animation.uuid());
        if (icon == null) {
            icon = loadIcon(animation);
            icons.put(animation.uuid(), icon);
        }
        if (icon.isEmpty()) return false;
        RenderSystem.setShaderTexture(0, icon.get().getGlId());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableBlend();
        DrawableHelper.drawTexture(matrices, x, y, 0, 0, size, size, size, size);
        RenderSystem.disableBlend();
        return true;
    }

    private static float previewTick(Animation animation) {
        if (animation.data().getRaw("previewTick") instanceof Number number &&
                Float.isFinite(number.floatValue())) return number.floatValue();
        float start = animation.loopType().shouldPlayAgain(null, animation)
                ? animation.loopType().restartFromTick(null, animation) : 0;
        return (animation.length() - Math.max(0, start)) / 2f;
    }

    void listPreview(MatrixStack stack, Animation animation, int x, int y, int width, int height,
                     int mouseX, int mouseY, float alpha) {
        int scale = Math.round(height/3f * alpha);
        if (scale > 0) preview(stack,animation,x,y,width,height,scale,x-mouseX,y-mouseY,false);
    }

    void preview(MatrixStack stack, Animation animation, int x, int y, int size, boolean wheel) {
        preview(stack,animation,x,y,size,size,Math.max(1,size/2),0,0,wheel);
    }

    private void preview(MatrixStack stack, Animation animation, int x, int y, int width, int size,
                         int scale, int mouseX, int mouseY, boolean wheel) {
        if (mc.player == null || mc.world == null) {
            icon(stack, animation, x - size/2, y - size/2, size);
            return;
        }
        if (previews.size() >= 10 && !previews.containsKey(animation.uuid())) clearPlayers();
        var player = previews.get(animation.uuid());
        if (player == null) {
            var copy = new OtherClientPlayerEntity(mc.world, mc.player.getGameProfile(), null) {
                @Override public net.minecraft.scoreboard.Team getScoreboardTeam() { return PREVIEW; }
            };
            copy.copyPositionAndRotation(mc.player);
            EmotePlayer controller = ClientEmotePlay.of(copy);
            controller.muteNbs = true;
            if (wheel) {
                var loop = animation.loopType().shouldPlayAgain(null, animation)
                        ? Animation.LoopType.DEFAULT : Animation.LoopType.LOOP;
                controller.triggerAnimation(com.zigythebird.playeranimcore.animation.RawAnimation.begin()
                        .then(animation, loop), previewTick(animation));
                copy.age++;
                com.zigythebird.playeranim.api.PlayerAnimationAccess.getPlayerAnimManager(copy)
                        .handleAnimations(0, true, false);
            } else controller.triggerAnimation(animation);
            previews.put(animation.uuid(), copy);
            player = copy;
        }
        drawClipped(x,y,width,size,scale,mouseX,mouseY,player);
    }

    // InventoryScreen draws directly into the framebuffer on 1.19.2.
    private void drawClipped(int x, int y, int width, int size, int modelScale,
                             int mouseX, int mouseY, OtherClientPlayerEntity player) {
        var window = mc.getWindow();
        double scale = window.getScaleFactor();
        int left = (int)Math.round((x - width/2) * scale);
        int bottom = window.getFramebufferHeight() - (int)Math.round((y + size/2) * scale);
        int span = (int)Math.round(size * scale);
        RenderSystem.enableScissor(left,bottom,(int)Math.round(width * scale),span);
        try {
            InventoryScreen.drawEntity(x,y+modelScale,modelScale,mouseX,mouseY,player);
        } finally {
            RenderSystem.disableScissor();
        }
    }

    void tick() { tick(true); }

    void tick(boolean focused) {
        for (var entry : previews.entrySet()) {
            var player = entry.getValue();
            var controller = ClientEmotePlay.of(player);
            if (!focused) {
                if (controller.isActive()) controller.pause();
                continue;
            }
            controller.unpause();
            player.age++;
            var manager = com.zigythebird.playeranim.api.PlayerAnimationAccess.getPlayerAnimManager(player);
            manager.handleAnimations(0, true, false);
            var animation = ClientEmotePlay.find(entry.getKey());
            if (!controller.isActive() && animation != null) controller.triggerAnimation(animation);
        }
    }

    void clearPlayers() {
        previews.values().forEach(p -> ClientEmotePlay.of(p).stop());
        previews.clear();
    }

    @Override public void close() {
        clearPlayers();
        icons.values().forEach(icon -> icon.ifPresent(NativeImageBackedTexture::close));
        icons.clear();
        authors.clear();
    }
}
