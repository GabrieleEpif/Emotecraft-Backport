package com.zigythebird.playeranimcore.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.util.AbstractList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/** Java 17 and Minecraft 1.19.2 Gson adapters. */
public final class LegacyCollections {
    private LegacyCollections() {}

    public static <T> T first(List<T> list) {
        if (list.isEmpty()) throw new NoSuchElementException();
        return list.get(0);
    }

    public static <T> T last(List<T> list) {
        if (list.isEmpty()) throw new NoSuchElementException();
        return list.get(list.size() - 1);
    }

    public static float clamp(float value, float min, float max) {
        if (Float.compare(min, max) > 0 || Float.isNaN(min) || Float.isNaN(max))
            throw new IllegalArgumentException("Invalid range");
        return Math.min(max, Math.max(min, value));
    }

    public static List<JsonElement> view(JsonArray array) {
        Objects.requireNonNull(array);
        return new AbstractList<>() {
            public JsonElement get(int index) { return array.get(index); }
            public int size() { return array.size(); }
            public JsonElement set(int i, JsonElement v) { return array.set(i, Objects.requireNonNull(v)); }
            public JsonElement remove(int i) {
                JsonElement old = array.remove(i);
                modCount++;
                return old;
            }
            public void add(int i, JsonElement v) {
                Objects.checkIndex(i, size() + 1);
                Objects.requireNonNull(v);
                if (i == size()) array.add(v);
                else {
                    array.add(array.get(size() - 1));
                    for (int j = size() - 2; j > i; j--) array.set(j, array.get(j - 1));
                    array.set(i, v);
                }
                modCount++;
            }
        };
    }
}