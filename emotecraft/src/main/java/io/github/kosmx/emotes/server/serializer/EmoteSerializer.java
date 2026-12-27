// Modified for the unofficial backport by Vorian, 2026-12-22.
package io.github.kosmx.emotes.server.serializer;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.animation.ExtraAnimationData;
import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.common.tools.MathHelper;
import io.github.kosmx.emotes.common.tools.UUIDMap;
import net.raphimc.noteblocklib.NoteBlockLib;
import net.raphimc.noteblocklib.format.SongFormat;
import net.raphimc.noteblocklib.model.song.Song;

import java.io.File;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.file.LinkOption;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Map;
import java.nio.file.FileVisitResult;
import java.nio.file.attribute.BasicFileAttributes;

/**
 * Serializing emotes.
 */
public class EmoteSerializer {
    public static final String FOLDER_PATH_KEY = "folderpath";
    public static final String BUILT_IN_KEY = "isBuiltin";
    public static final String FILENAME_KEY = "fileName";

    public static void serializeEmotes(UUIDMap<Animation> emotes, Path externalEmotes) {
        serializeEmotes(emotes, externalEmotes, () -> false);
    }

    /** Root-relative exclusions are identical for the reader, watcher and importer. */
    public static boolean reserved(Path relative) {
        if (relative.getName(0).toString().equalsIgnoreCase("server")) return true;
        for (Path part : relative) {
            if (part.toString().toLowerCase(java.util.Locale.ROOT).endsWith("_export")) return true;
        }
        return false;
    }

    public static void serializeEmotes(UUIDMap<Animation> emotes, Path root,
                                       java.util.function.BooleanSupplier cancelled) {
        if (cancelled.getAsBoolean() || !Files.isDirectory(root, LinkOption.NOFOLLOW_LINKS)) return;
        try {
            Files.walkFileTree(root, java.util.Set.of(), 16, new java.nio.file.SimpleFileVisitor<>() {
                private boolean stop() {
                    return Thread.currentThread().isInterrupted() || cancelled.getAsBoolean();
                }

                @Override public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                    if (stop()) return FileVisitResult.TERMINATE;
                    return reserved(root.relativize(dir)) ? FileVisitResult.SKIP_SUBTREE : FileVisitResult.CONTINUE;
                }

                @Override public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (stop()) return FileVisitResult.TERMINATE;
                    if (attrs.isRegularFile() && UniversalEmoteSerializer.findReader(file.getFileName().toString()).isPresent()) {
                        String folder = root.relativize(file.getParent()).toString().replace(File.separator, "/");
                        emotes.addAll(serializeExternalEmote(file, folder).values());
                    }
                    return FileVisitResult.CONTINUE;
                }

                @Override public FileVisitResult visitFileFailed(Path file, java.io.IOException error) {
                    if (!(error instanceof java.nio.file.NoSuchFileException))
                        CommonData.LOGGER.warn("Cannot read {}", file, error);
                    return stop() ? FileVisitResult.TERMINATE : FileVisitResult.CONTINUE;
                }
            });
        } catch (java.io.IOException e) {
            CommonData.LOGGER.warn("Failed to walk emotes!", e);
        }
    }

    public static Map<String, Animation> serializeExternalEmote(Path file) {
        return EmoteSerializer.serializeExternalEmote(file, null);
    }

    public static Map<String, Animation> serializeExternalEmote(Path file, String folderPath) {
        String fileName = file.getFileName().toString();
        String baseFileName = getBaseName(fileName);

        try (InputStream reader = Files.newInputStream(file, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.size(file) > 16 * 1024 * 1024) throw new java.io.IOException("Emote exceeds 16 MiB");
            Map<String, Animation> emotes = UniversalEmoteSerializer.readData(reader, fileName);
            for (Animation emote : emotes.values()) { // Avoid lambda
                emote.uuid(); // Validate metadata before inserting into the shared map.
                ExtraAnimationData data = emote.data();
                if (folderPath != null && !folderPath.isBlank()) {
                    data.put(EmoteSerializer.FOLDER_PATH_KEY, folderPath);
                }
                data.put(EmoteSerializer.FILENAME_KEY, fileName);
                data.data().remove(EmoteSerializer.BUILT_IN_KEY);
            }

            Path icon = file.getParent().resolve(baseFileName + ".png");
            if (Files.isRegularFile(icon, java.nio.file.LinkOption.NOFOLLOW_LINKS) && Files.size(icon) <= 1024 * 1024) {
                try (InputStream iconStream = Files.newInputStream(icon)) {
                    final ByteBuffer byteBuffer = MathHelper.readFromIStream(iconStream);

                    for (Animation emote : emotes.values()) { // Avoid lambda
                        emote.data().put("iconData", byteBuffer);
                    }
                } catch (Exception th) {
                    CommonData.LOGGER.warn("Error while reading icon: {}", icon.getFileName(), th);
                }
            }

            Path song = file.getParent().resolve(baseFileName + ".nbs");
            if (Files.isRegularFile(song, java.nio.file.LinkOption.NOFOLLOW_LINKS) && Files.size(song) <= 4 * 1024 * 1024) {
                try (InputStream is = Files.newInputStream(song)) {
                    Song nbs = NoteBlockLib.readSong(is, SongFormat.NBS);

                    for (Animation emote : emotes.values()) { // Avoid lambda
                        emote.data().put("song", nbs);
                    }
                } catch (Exception th) {
                    CommonData.LOGGER.warn("Error while reading song: {}", song.getFileName(), th);
                }
            }

            return emotes;
        } catch (Exception th) {
            CommonData.LOGGER.warn("Error while importing external emote: {}", file.getFileName(), th);
            return Collections.emptyMap();
        }
    }

    protected static String getBaseName(String fileName) {
        int i = fileName.lastIndexOf('.');
        if (i > 0) {
            fileName = fileName.substring(0, i);
        }

        return fileName;
    }
}
