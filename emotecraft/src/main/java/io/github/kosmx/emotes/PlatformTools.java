// Adapted from the build 176 client platform helpers for Fabric 1.19.2 by Vorian, 2026-12-27.
package io.github.kosmx.emotes;

import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;
import io.github.kosmx.emotes.main.config.ClientConfig;
import io.github.kosmx.emotes.server.services.InstanceService;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

public final class PlatformTools {
    public static final boolean HAS_SEARCHABLES = FabricLoader.getInstance().isModLoaded("searchables");

    public static @Nullable PlayerEntity getAvatarFromUUID(UUID uuid) {
        var world = MinecraftClient.getInstance().world;
        return world == null ? null : world.getPlayerByUuid(uuid);
    }

    public static void openExternalEmotesDir() {
        if (getConfig().allowLocalEmotes.get())
            Util.getOperatingSystem().open(InstanceService.INSTANCE.getExternalEmoteDir().toFile());
    }

    public static ClientConfig getConfig() {
        return EmotecraftClientFabricMod.config();
    }

    public static Perspective getCameraType() {
        return MinecraftClient.getInstance().options.getPerspective();
    }

    public static void setCameraType(Perspective perspective) {
        MinecraftClient.getInstance().options.setPerspective(perspective);
    }

    public static void addToast(Text title, Text message) {
        MinecraftClient client = MinecraftClient.getInstance();
        client.getToastManager().add(SystemToast.create(client, SystemToast.Type.WORLD_BACKUP, title, message));
    }

    public static void addToast(Text message) {
        addToast(Text.literal(CommonData.MOD_NAME), message);
    }
}
