// Adapted from the Emotecraft 3 commands by Vorian, 2026-12-22.
package io.github.kosmx.emotes.fabric;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.*;
import com.mojang.brigadier.suggestion.*;
import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.api.events.server.ServerEmoteAPI;
import io.github.kosmx.emotes.server.serializer.UniversalEmoteSerializer;
import io.github.kosmx.emotes.mc.services.IPermissionService;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import static net.minecraft.server.command.CommandManager.*;

public final class EmoteCommands {
    static Animation find(Collection<Animation> list, String name) throws CommandSyntaxException {
        for (var animation : list) {
            if (animation.uuid().toString().equalsIgnoreCase(name) || animation.getNameOrId().equalsIgnoreCase(name))
                return animation;
        }
        throw new SimpleCommandExceptionType(Text.literal("Unknown emote")).create();
    }

    static CompletableFuture<Suggestions> suggest(Collection<Animation> list, SuggestionsBuilder builder) {
        for (var animation : list) {
            String name = StringArgumentType.escapeIfRequired(animation.getNameOrId());
            if (name.regionMatches(true, 0, builder.getRemaining(), 0, builder.getRemaining().length()))
                builder.suggest(name);
        }
        return builder.buildFuture();
    }

    private static Collection<Animation> available(ServerCommandSource source) {
        return IPermissionService.INSTANCE.check(source, "emotes.play.showhidden", 1) ? UniversalEmoteSerializer.getLoadedEmotes().values()
                : UniversalEmoteSerializer.SERVER_EMOTES.values();
    }

    private static int play(ServerCommandSource source, ServerPlayerEntity player, String name, boolean forced)
            throws CommandSyntaxException {
        var id = player.getUuid();
        if (!EmotecraftFabricMod.connected(id))
            throw new SimpleCommandExceptionType(Text.literal("Player has no Emotecraft connection")).create();
        if (!IPermissionService.INSTANCE.check(source, "emotes.stop.forced", 2) && ServerEmoteAPI.isForcedEmote(id))
            throw new SimpleCommandExceptionType(Text.literal("Cannot interrupt a forced emote")).create();
        ServerEmoteAPI.playEmote(id, name == null ? null : find(available(source), name), forced);
        return 1;
    }

    static void register() {
        CommandRegistrationCallback.EVENT.register(io.github.kosmx.emotes.arch.ServerCommands::register);
    }

    public static void install(com.mojang.brigadier.CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("emotes")
                        .then(literal("play").then(argument("emote", StringArgumentType.string())
                                .suggests((ctx, builder) -> suggest(available(ctx.getSource()), builder))
                                .executes(c -> play(c.getSource(), c.getSource().getPlayerOrThrow(), StringArgumentType.getString(c,"emote"), false))
                                .then(argument("avatar", EntityArgumentType.player()).requires(IPermissionService.INSTANCE.require("emotes.play.player", 1))
                                        .executes(c -> play(c.getSource(), EntityArgumentType.getPlayer(c,"avatar"), StringArgumentType.getString(c,"emote"), false))
                                        .then(argument("forced", BoolArgumentType.bool())
                                                .executes(c -> play(c.getSource(), EntityArgumentType.getPlayer(c,"avatar"),
                                                        StringArgumentType.getString(c,"emote"), BoolArgumentType.getBool(c,"forced")))))))
                        .then(literal("stop")
                                .executes(c -> play(c.getSource(), c.getSource().getPlayerOrThrow(), null, false))
                                .then(argument("avatar", EntityArgumentType.player()).requires(IPermissionService.INSTANCE.require("emotes.stop.player", 1))
                                        .executes(c -> play(c.getSource(), EntityArgumentType.getPlayer(c,"avatar"), null, false))))
                        .then(literal("reload").requires(s -> s.getServer().isDedicated() && IPermissionService.INSTANCE.check(s, "emotes.reload", 3))
                                .executes(c -> EmotecraftFabricMod.reloadLibrary(c.getSource().getServer()))));
    }
}
