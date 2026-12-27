// Adapted from Emotecraft build 176 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.main.emotePlay.instances;

import net.minecraft.client.sound.*;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;

public class SoundDirectInstance extends AbstractSoundInstance {
    public SoundDirectInstance(Identifier id, float volume, float pitch, Vec3d pos) {
        this(new Sound(id.toString(), random -> 1f, random -> 1f, 1, Sound.RegistrationType.FILE,
                false, false, 16), volume, pitch, pos);
    }

    public SoundDirectInstance(Sound sound, float volume, float pitch, Vec3d pos) {
        super(sound.getIdentifier(), SoundCategory.PLAYERS, Random.create());
        this.sound = sound;
        this.volume = volume;
        this.pitch = pitch;
        x = pos.x + 0.5;
        y = pos.y + 0.5;
        z = pos.z + 0.5;
    }

    @Override
    public WeightedSoundSet getSoundSet(SoundManager manager) {
        WeightedSoundSet set = new WeightedSoundSet(getId(), null);
        set.add(sound);
        return set;
    }
}
