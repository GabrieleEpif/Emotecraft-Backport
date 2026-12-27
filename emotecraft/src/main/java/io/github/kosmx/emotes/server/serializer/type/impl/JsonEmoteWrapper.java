// Modified for Fabric 1.19.2 by Vorian, 2026-12-22.
package io.github.kosmx.emotes.server.serializer.type.impl;

import com.google.gson.JsonParseException;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.loading.UniversalAnimLoader;
import io.github.kosmx.emotes.server.serializer.type.EmoteSerializerException;
import io.github.kosmx.emotes.server.serializer.type.IReader;

import java.io.*;
import java.util.Collections;
import java.util.Map;

public class JsonEmoteWrapper implements IReader {
    @Override
    public Map<String, Animation> read(InputStream inputStream, String filename) throws EmoteSerializerException {
        try {
            Map<String, Animation> deserialized = UniversalAnimLoader.loadAnimations(inputStream);
            if (deserialized == null) throw new IOException("Can't load emote, " + filename + " is empty.");
            return Collections.unmodifiableMap(deserialized);
        } catch (JsonParseException | IOException e) {
            throw new EmoteSerializerException("Exception has occurred", getExtension(), e);
        }
    }


    @Override
    public String getExtension() {
        return "json";
    }

}
