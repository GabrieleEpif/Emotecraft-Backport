// Adapted from build 176 by Vorian for Fabric 1.19.2, 2026-12-22.
package io.github.kosmx.emotes.mc.services.impl;

import io.github.kosmx.emotes.common.tools.ServiceLoaderUtil;
import io.github.kosmx.emotes.mc.services.IPermissionService;
import net.minecraft.server.command.ServerCommandSource;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public class VanillaPermissionService implements IPermissionService {
    @Override
    public Optional<Boolean> getPermissionValue(@NotNull ServerCommandSource source, @NotNull String permission) {
        return Optional.empty();
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    public int getPriority() {
        return ServiceLoaderUtil.LOWEST_PRIORITY;
    }
}
