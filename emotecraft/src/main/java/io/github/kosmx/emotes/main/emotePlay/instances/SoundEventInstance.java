// Adapted from Emotecraft build 176 for Fabric 1.19.2 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.main.emotePlay.instances;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public class SoundEventInstance extends PositionedSoundInstance {
    public SoundEventInstance(SoundEvent event, float volume, float pitch, Vec3d pos) {
        super(event, SoundCategory.PLAYERS, volume, pitch, Random.create(), pos.x, pos.y, pos.z);
    }
}
