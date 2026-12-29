package compatcheck.mixin;

import compatcheck.Probe;
import io.github.kosmx.emotes.arch.ServerCommands;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerCommands.class, remap = false)
abstract class CommandHook {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static void interceptRegistration(CallbackInfo info) {
        Probe.commands++;
        info.cancel();
    }
}
