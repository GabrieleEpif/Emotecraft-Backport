// Adapted from build 176 by Vorian for Fabric 1.19.2, 2026-12-22.
package io.github.kosmx.emotes.fabric.services;

import io.github.kosmx.emotes.mc.services.IPermissionService;
import me.lucko.fabric.api.permissions.v0.Permissions;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.command.ServerCommandSource;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class FabricPermissionService implements IPermissionService {
    @Override
    public Optional<Boolean> getPermissionValue(@NotNull ServerCommandSource source, @NotNull String permission) {
        return Optional.ofNullable(Permissions.getPermissionValue(source, permission).getBoxed());
    }

    @Override
    public boolean isActive() {
        return FabricLoader.getInstance().isModLoaded("fabric-permissions-api-v0");
    }
}
