// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.arch;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kosmx.emotes.fabric.EmoteCommands;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;

/** Keep the cancellable command registration point before any nodes are installed. */
public final class ServerCommands {
    private ServerCommands() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher,
                                CommandRegistryAccess registry, CommandManager.RegistrationEnvironment environment) {
        EmoteCommands.install(dispatcher);
    }
}
