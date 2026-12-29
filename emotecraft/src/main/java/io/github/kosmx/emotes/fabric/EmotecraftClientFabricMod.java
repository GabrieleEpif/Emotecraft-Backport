package io.github.kosmx.emotes.fabric;

import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import io.github.kosmx.emotes.api.events.client.ClientEmoteAPI;
import io.github.kosmx.emotes.arch.network.client.ClientNetwork;
import io.github.kosmx.emotes.main.config.*;
import io.github.kosmx.emotes.main.emotePlay.EmotePlayer;
import io.github.kosmx.emotes.main.network.ClientEmotePlay;
import io.github.kosmx.emotes.server.config.Serializer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.glfw.GLFW;
import io.github.kosmx.emotes.arch.screen.*;

public final class EmotecraftClientFabricMod implements ClientModInitializer {
    public static final KeyBinding STOP = new KeyBinding("key.emotecraft.stop", GLFW.GLFW_KEY_UNKNOWN, "emotecraft.menu");
    public static final KeyBinding WHEEL = new KeyBinding("key.emotecraft.fastchoose", GLFW.GLFW_KEY_B, "emotecraft.menu");
    public static final KeyBinding MENU = new KeyBinding("emotecraft.menu", GLFW.GLFW_KEY_UNKNOWN, "emotecraft.menu");
    private static Serializer<ClientConfig> settings;

    public static ClientConfig config() { return settings.readConfig(false); }
    public static void save() { settings.saveConfig(); }

    @Override public void onInitializeClient() {
        settings = new Serializer<>(new ClientConfigSerializer(), ClientConfig.class);
        Serializer.INSTANCE = settings;
        config();
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(ClientEmotePlay.LAYER, 1000, EmotePlayer::new);
        ClientNetwork.INSTANCE.init();
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof net.minecraft.client.network.OtherClientPlayerEntity observer)
                ClientEmotePlay.observerLoaded(observer);
        });
        net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback.EVENT.register((dispatcher, registry) ->
                dispatcher.register(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("emotes-client")
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("play")
                                .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument("emote", com.mojang.brigadier.arguments.StringArgumentType.string())
                                        .suggests((ctx, builder) -> EmoteCommands.suggest(ClientEmoteAPI.clientAnimations(), builder))
                                        .executes(c -> ClientEmoteAPI.playEmote(EmoteCommands.find(ClientEmoteAPI.clientAnimations(), c.getArgument("emote", String.class))) ? 1 : 0)))
                        .then(net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal("stop")
                                .executes(c -> ClientEmoteAPI.stopEmote() ? 1 : 0))));
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(
                client -> io.github.kosmx.emotes.main.network.LibraryIO.close());
        ClientEmotePlay.reload();
        KeyBindingHelper.registerKeyBinding(STOP);
        KeyBindingHelper.registerKeyBinding(MENU);
        KeyBindingHelper.registerKeyBinding(WHEEL);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            io.github.kosmx.emotes.main.network.LibraryIO.tick();
            ClientEmotePlay.tick(client);
            if (client.player != null && client.currentScreen == null) {
                if (MENU.wasPressed()) client.setScreen(new EmoteMenu(null));
                else if (WHEEL.wasPressed() && (config().alwaysOpenEmoteScreen.get() || client.getCameraEntity() == client.player))
                    client.setScreen(new FastMenuScreen());
            }
            while (STOP.wasPressed()) ClientEmoteAPI.stopEmote();
        });
    }
}
