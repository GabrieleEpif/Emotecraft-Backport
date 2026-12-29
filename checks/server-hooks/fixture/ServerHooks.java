package compatcheck.mixin;

import compatcheck.Probe;
import io.github.kosmx.emotes.server.network.AbstractServerEmotePlay;
import io.github.kosmx.emotes.server.network.IServerNetworkInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = AbstractServerEmotePlay.class, remap = false)
abstract class ServerHooks {
    @Shadow protected abstract IServerNetworkInstance getPlayerNetworkInstance(Object entity);

    @Inject(method = "handleStreamEmote", at = @At("HEAD"), cancellable = true)
    private void countRequest(CallbackInfo info) {
        Probe.requests++;
        info.cancel();
    }

    @Inject(method = "streamEmote", at = @At("HEAD"), cancellable = true)
    private void countStream(CallbackInfo info) {
        Probe.streams++;
        info.cancel();
    }
}
