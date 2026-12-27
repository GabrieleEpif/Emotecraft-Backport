// Adapted from build 176 by Vorian for Fabric 1.19.2, 2026-12-22.
package io.github.kosmx.emotes.mc.services;

import io.github.kosmx.emotes.api.services.IEmotecraftService;
import io.github.kosmx.emotes.common.tools.ServiceLoaderUtil;
import io.github.kosmx.emotes.mc.services.impl.VanillaPermissionService;
import net.minecraft.server.command.ServerCommandSource;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public interface IPermissionService extends IEmotecraftService {
    IPermissionService INSTANCE = ServiceLoaderUtil.loadService(IPermissionService.class, VanillaPermissionService::new);

    default Predicate<ServerCommandSource> require(@NotNull String permission, int defaultValue) {
        Objects.requireNonNull(permission, "permission");
        return player -> check(player, permission, defaultValue);
    }

    default boolean check(@NotNull ServerCommandSource source, @NotNull String permission, int defaultValue) {
        return getPermissionValue(source, permission).orElseGet(() -> source.hasPermissionLevel(defaultValue));
    }

    Optional<Boolean> getPermissionValue(@NotNull ServerCommandSource source, @NotNull String permission);
}
