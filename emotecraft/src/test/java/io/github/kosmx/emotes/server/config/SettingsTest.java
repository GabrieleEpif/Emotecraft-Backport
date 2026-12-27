package io.github.kosmx.emotes.server.config;

import io.github.kosmx.emotes.main.config.ClientConfig;
import io.github.kosmx.emotes.main.config.ClientConfigSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

final class SettingsTest {
    private static final UUID ID = UUID.fromString("32261459-fd5c-4142-8adb-0d374daa3d7c");
    private final Serializer<ClientConfig> settings = new Serializer<>(new ClientConfigSerializer(), ClientConfig.class);
    @TempDir Path temp;

    @Test void legacySlotsAndBookmarksSurviveAnInvalidNeighbor() throws Exception {
        Path file = temp.resolve("emotecraft.json");
        String original = """
            {"favorites":["bad","%1$s",null],"fastmenu":{"7":"%1$s","8":"%1$s","14":"bad"},
             "keys":{"bad":"key.keyboard.x"},"yratio":2,"stopthreshold":-1,"firstPersonArmor":true}
            """.formatted(ID);
        Files.writeString(file, original);
        ClientConfig result = settings.readConfig(file);
        assertEquals(ID, result.fastMenuEmotes[0][7]);
        assertEquals(java.util.Set.of(ID), result.favorites);
        assertTrue(result.firstPersonArmor.get());
        assertEquals(.75f, result.yRatio.get());
        assertEquals(.04f, result.stopThreshold.get());
        assertEquals(original, Files.readString(file));
    }

    @Test void lastPageRoundTripsAcrossRepeatedSaves() throws Exception {
        Path file = temp.resolve("config/emotecraft.json");
        var config = new ClientConfig();
        settings.writeConfig(file, config);
        config.fastMenuEmotes[14][7] = ID;
        config.firstPersonArmor.set(true);
        settings.writeConfig(file, config);
        ClientConfig loaded = settings.readConfig(file);
        assertEquals(ID, loaded.fastMenuEmotes[14][7]);
        assertTrue(loaded.firstPersonArmor.get());
        try (var files = Files.list(file.getParent())) {
            assertEquals(1,files.count());
        }
    }

    @Test void invalidDocumentDoesNotOverwriteOriginal() throws Exception {
        Path file = temp.resolve("emotecraft.json");
        Files.writeString(file, "{");
        assertFalse(settings.readConfig(file).firstPersonArmor.get());
        assertEquals("{", Files.readString(file));
    }

    @Test void packPolicyIsOptInAndNotAnEditableRow() throws Exception {
        Path file = temp.resolve("emotecraft.json");
        ClientConfig fresh = new ClientConfig();
        assertFalse(fresh.allowLocalEmotes.get());
        assertFalse(fresh.restrictToServerEmotes.get());
        assertFalse(fresh.basics.contains(fresh.allowLocalEmotes));
        assertFalse(fresh.expert.contains(fresh.allowLocalEmotes));
        assertFalse(fresh.legacy.contains(fresh.allowLocalEmotes));
        for (String json : new String[]{"{}", "{\"loadbuiltin\":false}", "{\"allowLocalEmotes\":\"true\"}"}) {
            Files.writeString(file, json);
            assertFalse(settings.readConfig(file).permitsExternalFiles());
        }
        for (boolean local : new boolean[]{true,false})
            for (boolean restricted : new boolean[]{true,false})
                for (boolean builtin : new boolean[]{true,false}) {
                    fresh.allowLocalEmotes.set(local);
                    fresh.loadBuiltinEmotes.set(builtin);
                    fresh.restrictToServerEmotes.set(restricted);
                    fresh.fastMenuEmotes[3][2] = ID;
                    fresh.favorites.add(ID);
                    settings.writeConfig(file, fresh);
                    var read = settings.readConfig(file);
                    assertEquals(local,read.permitsExternalFiles());
                    assertEquals(restricted,read.restrictToServerEmotes.get());
                    assertEquals(builtin,read.loadBuiltinEmotes.get());
                    read.iterate(io.github.kosmx.emotes.common.SerializableConfig.ConfigEntry::resetToDefault);
                    assertFalse(read.permitsExternalFiles());
                    assertFalse(read.restrictToServerEmotes.get());
                    assertEquals(ID,read.fastMenuEmotes[3][2]);
                    assertTrue(read.favorites.contains(ID));
                }
        assertTrue(new io.github.kosmx.emotes.common.SerializableConfig().permitsExternalFiles());
    }
}
