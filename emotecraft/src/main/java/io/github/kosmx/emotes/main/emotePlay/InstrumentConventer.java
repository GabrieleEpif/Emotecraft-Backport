// Adapted from build 176 by Vorian for Fabric 1.19.2, 2026-12-22.
package io.github.kosmx.emotes.main.emotePlay;

import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.main.emotePlay.instances.SoundDirectInstance;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.*;
import net.minecraft.resource.ResourceManager;
import net.minecraft.sound.SoundEvent;
import io.github.kosmx.emotes.main.emotePlay.instances.SoundEventInstance;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.registry.Registry;
import net.raphimc.noteblocklib.format.minecraft.MinecraftInstrument;
import net.raphimc.noteblocklib.format.nbs.model.NbsCustomInstrument;
import net.raphimc.noteblocklib.model.note.Note;
import java.util.Locale;

public final class InstrumentConventer {
    private InstrumentConventer() {}

    public static SoundInstance getInstrument(Note note, Vec3d pos) {
        Identifier id = null;
        if (note.getInstrument() instanceof MinecraftInstrument instrument) {
            id = Identifier.tryParse(instrument.mcSoundName());
        } else if (note.getInstrument() instanceof NbsCustomInstrument custom) {
            String path = custom.getSoundFilePathOr("").replace('\\', '/').replace("Custom/", "")
                    .replaceFirst("\\.ogg$", "").toLowerCase(Locale.ROOT);
            Identifier file = parseSoundFile(MinecraftClient.getInstance().getResourceManager(), path);
            if (file != null) return new SoundDirectInstance(file, note.getVolume(), note.getPitch(), pos);
            SoundEvent named = parseSoundName(custom.getNameOr(""));
            if (named != null) return new SoundEventInstance(named, note.getVolume(), note.getPitch(), pos);
            id = Identifier.tryParse(path);
        }
        if (id == null || !Registry.SOUND_EVENT.containsId(id)) {
            CommonData.LOGGER.debug("Unknown instrument {}", note.getInstrument());
            return null;
        }
        return new SoundEventInstance(Registry.SOUND_EVENT.get(id), note.getVolume(), note.getPitch(), pos);
    }

    public static Identifier parseSoundFile(ResourceManager manager, String file) {
        return resolveFile(file, id -> manager.getResource(id).isPresent());
    }

    static Identifier resolveFile(String file, java.util.function.Predicate<Identifier> exists) {
        Identifier first = Identifier.tryParse(file);
        if (available(first, exists)) return first;
        int split = file.indexOf('/');
        if (split == 0 || file.indexOf(':') >= 0) return null;
        Identifier second = Identifier.of(split < 0 ? file : file.substring(0, split), file.substring(split + 1));
        return available(second, exists) ? second : null;
    }

    private static boolean available(Identifier id, java.util.function.Predicate<Identifier> exists) {
        if (id == null || id.getNamespace().isEmpty() || id.getNamespace().equals(".") || id.getNamespace().equals("..")) return false;
        for (String segment : id.getPath().split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) return false;
        }
        return exists.test(new Identifier(id.getNamespace(), "sounds/" + id.getPath() + ".ogg"));
    }

    public static SoundEvent parseSoundName(String name) {
        Identifier id = Identifier.tryParse(name);
        if (id == null) return null;
        if (Registry.SOUND_EVENT.containsId(id)) return Registry.SOUND_EVENT.get(id);
        if (!name.contains(".firework.")) return null;
        return Registry.SOUND_EVENT.getOrEmpty(new Identifier(name.replace(".firework.", ".firework_rocket."))).orElse(null);
    }
}
