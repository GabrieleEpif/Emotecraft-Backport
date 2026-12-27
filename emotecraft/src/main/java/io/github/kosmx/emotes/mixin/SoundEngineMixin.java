// Adapted from Emotecraft build 176 for Fabric 1.19.2 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.kosmx.emotes.main.emotePlay.instances.SoundDirectInstance;
import io.github.kosmx.emotes.main.emotePlay.instances.SoundEventInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundSystem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SoundSystem.class)
public abstract class SoundEngineMixin {
    @WrapOperation(method = "getAdjustedPitch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/math/MathHelper;clamp(FFF)F"))
    private float emotecraft$extendOctaves(float pitch, float min, float max,
                                          Operation<Float> original, SoundInstance sound) {
        if (sound instanceof SoundEventInstance || sound instanceof SoundDirectInstance) {
            return Float.isFinite(pitch) && pitch > 0 ? pitch : 1f;
        }
        return original.call(pitch, min, max);
    }
}
