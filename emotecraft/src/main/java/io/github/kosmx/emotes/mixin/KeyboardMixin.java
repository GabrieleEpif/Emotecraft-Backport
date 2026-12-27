package io.github.kosmx.emotes.mixin;

import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;
import io.github.kosmx.emotes.main.network.ClientEmotePlay;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyBinding.class, priority = 2000)
public abstract class KeyboardMixin {
    @Inject(method = "onKeyPressed", at = @At("HEAD"))
    private static void emotecraft$shortcut(InputUtil.Key input, CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.currentScreen != null || client.player == null) return;
        var id = EmotecraftClientFabricMod.config().emoteKeyMap.getL(input);
        var animation = ClientEmotePlay.find(id);
        if (animation != null) ClientEmotePlay.playFromInput(animation);
    }
}
