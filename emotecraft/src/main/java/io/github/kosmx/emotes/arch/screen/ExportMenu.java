// Adapted from Emotecraft build 176 for Fabric 1.19.2 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.arch.screen;

import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.api.events.client.ClientEmoteAPI;
import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.server.serializer.EmoteSerializer;
import io.github.kosmx.emotes.server.serializer.EmoteWriter;
import io.github.kosmx.emotes.server.serializer.UniversalEmoteSerializer;
import io.github.kosmx.emotes.server.serializer.type.IWriter;
import io.github.kosmx.emotes.server.services.InstanceService;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.Text;
import io.github.kosmx.emotes.PlatformTools;
import java.nio.file.Files;
import java.util.List;

public class ExportMenu extends Screen {
    protected final Screen parent;
    private final Animation selected;
    private boolean all;
    private Text status;

    public ExportMenu(Screen parent) {
        this(parent, null);
    }

    public ExportMenu(Screen parent, Animation selected) {
        super(Text.translatable("emotecraft.options.export"));
        this.parent = parent;
        this.selected = selected;
        all = selected == null;
    }

    private Text scope() {
        return Text.translatable(all ? "legacy.external" : "legacy.selected");
    }

    @Override public void init() {
        int size = Math.min(196, (width - 18) / 2);
        var scopeButton = addDrawableChild(new ButtonWidget(width/2-size, 30, size*2, 20, scope(), b -> {
            all = !all;
            b.setMessage(scope());
            status = null;
        }));
        scopeButton.active = selected != null;
        int i = 0;
        for (IWriter writer : UniversalEmoteSerializer.WRITERS) {
            int x = width/2 + (i%2 == 0 ? -size : 2);
            addDrawableChild(new ButtonWidget(x, 58+24*(i/2), size-2, 20,
                    Text.translatable("emotecraft.export", writer.getExtension()), b -> choose(writer)));
            i++;
        }
        addDrawableChild(new ButtonWidget(width/2-size, height-26, size-2, 20,
                Text.translatable("gui.done"), b -> close()));
        if (io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod.config().allowLocalEmotes.get())
            addDrawableChild(new ButtonWidget(width/2+2, height-26, size-2, 20,
                Text.translatable("emotecraft.folder"), b -> PlatformTools.openExternalEmotesDir()));
    }

    private void choose(IWriter writer) {
        if (!writer.possibleDataLoss()) {
            export(writer);
            return;
        }
        var confirm = new ConfirmScreen(accepted -> {
            if (accepted) export(writer);
            client.setScreen(this);
        }, Text.translatable("emotecraft.dataloss.msg"), Text.translatable("emotecraft.dataloss.descr"));
        client.setScreen(confirm);
        confirm.disableButtons(100);
    }

    private void export(IWriter writer) {
        var animations = all ? ClientEmoteAPI.clientAnimations().stream()
                .filter(a -> !a.data().has(EmoteSerializer.BUILT_IN_KEY)).toList() : List.of(selected);
        String extension = writer.getExtension();
        var directory = InstanceService.INSTANCE.getExternalEmoteDir().resolve(all ? extension + "_export" : "_export");
        int saved = 0;
        for (Animation animation : animations) {
            try {
                Files.createDirectories(directory);
                EmoteWriter.writeAnimationInFormat(animation, directory, writer);
                saved++;
            } catch (Exception ex) {
                CommonData.LOGGER.warn("Cannot export {} to {}", animation.uuid(), directory, ex);
                PlatformTools.addToast(Text.translatable("emotecraft.export.error", extension), EmoteVisuals.label(animation,"name"));
            }
        }
        var root = InstanceService.INSTANCE.getGameDirectory().toAbsolutePath().normalize();
        var output = directory.toAbsolutePath().normalize();
        // An external emote folder can live on another Windows drive.
        var target = root.getRoot().equals(output.getRoot()) ? root.relativize(output) : output;
        PlatformTools.addToast(Text.translatable("emotecraft.export.done", extension),
                Text.literal(target.toString().replace(java.io.File.separatorChar, '/')));
        status = Text.translatable("legacy.saved", saved, animations.size(), directory.getFileName().toString());
    }

    @Override public void render(MatrixStack matrices, int x, int y, float delta) {
        renderBackground(matrices);
        drawCenteredText(matrices, textRenderer, title, width/2, 10, 0xffffff);
        if (status != null) drawCenteredText(matrices, textRenderer, status, width/2, height-46, 0xffffff);
        super.render(matrices, x, y, delta);
    }

    @Override public void close() { client.setScreen(parent); }
}
