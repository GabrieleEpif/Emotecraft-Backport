// Modified for the unofficial backport by Vorian, 2026-12-22.
package io.github.kosmx.emotes.server.config;

import com.google.gson.*;
import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.common.SerializableConfig;

import java.lang.reflect.Type;
import java.util.function.Supplier;

public class ConfigSerializer<T extends SerializableConfig> implements JsonDeserializer<T>, JsonSerializer<T> {
    protected final Supplier<T> configSuppler;

    public ConfigSerializer(Supplier<T> configSuppler) {
        this.configSuppler = configSuppler;
    }

    @Override
    public T deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException{
        JsonObject node = json.getAsJsonObject();
        T config = this.configSuppler.get();
        config.configVersion = SerializableConfig.staticConfigVersion;
        if (node.has("config_version"))
            config.configVersion = node.get("config_version").getAsInt();

        if (config.configVersion < SerializableConfig.staticConfigVersion) {
            CommonData.LOGGER.debug("Serializing config with older version...");

        } else if (config.configVersion > SerializableConfig.staticConfigVersion) {
            CommonData.LOGGER.warn("You are trying to load version {} config. The mod can only load correctly up to {}. If you won't modify any config, I won't overwrite your config file.", config.configVersion, SerializableConfig.staticConfigVersion);
        }

        config.iterate(entry -> deserializeEntry(entry, node, context));

        return config;
    }

    protected <E> void deserializeEntry(SerializableConfig.ConfigEntry<E> entry, JsonObject node, JsonDeserializationContext context) {
        String id = null;
        if (node.has(entry.getName())) {
            id = entry.getName();
        } else {
            String old = entry.getOldConfigName();
            if (old != null && node.has(old)) {
                id = old;
            }
        }

        if (id == null) return;
        if (entry.get() instanceof Boolean && (!(node.get(id) instanceof JsonPrimitive flag) || !flag.isBoolean())) return;
        try {
            E value = context.deserialize(node.get(id), entry.get().getClass());
            if (value == null || (value instanceof Float f && !Float.isFinite(f))) return;
            entry.set(value);
            // Several controls use nonlinear display values, including log(stop threshold).
            if (entry instanceof SerializableConfig.FloatConfigEntry slider) {
                double position = slider.getConfigVal();
                if (!Double.isFinite(position) || position < slider.min || position > slider.max)
                    entry.resetToDefault();
            }
        } catch (JsonParseException | IllegalStateException | IllegalArgumentException ex) {
            CommonData.LOGGER.warn("Invalid setting {}. Keeping its default", id, ex);
        }
    }

    @Override
    public JsonElement serialize(SerializableConfig config, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject node = new JsonObject();
        node.addProperty("config_version", SerializableConfig.staticConfigVersion); //I always save config with the latest format.
        config.iterate(entry -> serializeEntry(entry, node, context));
        return node;
    }

    protected <E> void serializeEntry(SerializableConfig.ConfigEntry<E> entry, JsonObject node, JsonSerializationContext context) {
        node.add(entry.getName(), context.serialize(entry.get()));
    }
}
