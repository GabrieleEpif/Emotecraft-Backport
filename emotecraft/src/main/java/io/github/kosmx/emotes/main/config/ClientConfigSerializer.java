// Modified for Minecraft 1.19.2 Fabric by Vorian, 2026-12-22.
package io.github.kosmx.emotes.main.config;

import com.google.gson.*;
import net.minecraft.client.util.InputUtil;
import io.github.kosmx.emotes.server.config.ConfigSerializer;
import it.unimi.dsi.fastutil.Pair;

import java.lang.reflect.Type;
import java.util.UUID;

public class ClientConfigSerializer extends ConfigSerializer<ClientConfig> {
    public ClientConfigSerializer() {
        super(ClientConfig::new);
    }

    @Override
    public ClientConfig deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        ClientConfig config = super.deserialize(json, typeOfT, context);
        clientDeserialize(json.getAsJsonObject(), config);
        return config;
    }

    @Override
    public JsonElement serialize(ClientConfig config, Type typeOfSrc, JsonSerializationContext context) {
        JsonObject node = super.serialize(config, typeOfSrc, context).getAsJsonObject();
        clientSerialize(config, node);
        return node;
    }

    private void clientDeserialize(JsonObject node, ClientConfig config) {
        if (node.get("favorites") instanceof JsonArray favorites) {
            for (JsonElement element : favorites) {
                UUID id = getEmoteID(element);
                if (id != null) config.favorites.add(id);
            }
        }
        if (node.get("fastmenu") instanceof JsonObject slots) {
            for (int page = 0; page < config.fastMenuEmotes.length; page++) {
                JsonElement item = slots.get(Integer.toString(page));
                UUID[] target = config.fastMenuEmotes[page];
                if (item instanceof JsonObject contents) {
                    for (int slot = 0; slot < target.length; slot++) {
                        target[slot] = getEmoteID(contents.get(Integer.toString(slot)));
                    }
                } else if (item != null && page < config.fastMenuEmotes[0].length) {
                    // Older settings stored a single wheel keyed directly by slot.
                    config.fastMenuEmotes[0][page] = getEmoteID(item);
                }
            }
        }

        JsonElement keys = node.get("keys");
        if (keys instanceof JsonArray entries) {
            for (var entry : entries) {
                if (entry instanceof JsonObject binding)
                    bind(config, getEmoteID(binding.get("id")), binding.get("key"));
            }
        } else if (keys instanceof JsonObject entries) {
            entries.entrySet().forEach(entry ->
                    bind(config, getEmoteID(new JsonPrimitive(entry.getKey())), entry.getValue()));
        }
    }

    private static void bind(ClientConfig config, UUID id, JsonElement key) {
        if (id == null || !(key instanceof JsonPrimitive name) || !name.isString()) return;
        try {
            config.emoteKeyMap.put(id, InputUtil.fromTranslationKey(name.getAsString()));
        } catch (IllegalArgumentException ex) {
            io.github.kosmx.emotes.common.CommonData.LOGGER.warn("Invalid key for emote {}", id, ex);
        }
    }

    private void clientSerialize(ClientConfig config, JsonObject node){
        JsonArray favorites = new JsonArray();
        config.favorites.forEach(id -> favorites.add(id.toString()));
        node.add("favorites", favorites);
        node.add("fastmenu", fastMenuSerializer(config));
        node.add("keys", keyBindsSerializer(config));
    }

    private JsonObject fastMenuSerializer(ClientConfig config){
        JsonObject node = new JsonObject();
        for(int j = 0; j < config.fastMenuEmotes.length; j++){
            if (config.fastMenuEmotes[j] != null) {
                JsonObject subNode = new JsonObject();
                for (int i = 0; i != 8; i++) {
                    if (config.fastMenuEmotes[j][i] != null) {
                        subNode.addProperty(Integer.toString(i), config.fastMenuEmotes[j][i].toString());
                        node.add(Integer.toString(j), subNode);
                    }
                }
            }
        }
        return node;
    }

    private JsonObject keyBindsSerializer(ClientConfig config){
        JsonObject array = new JsonObject();
        for(Pair<UUID, InputUtil.Key> emote : config.emoteKeyMap){
            array.addProperty(emote.left().toString(), emote.right().getTranslationKey());
        }
        return array;
    }

    public static UUID getEmoteID(JsonElement element) {
        if (!(element instanceof JsonPrimitive text) || !text.isString()) return null;
        try {
            return UUID.fromString(text.getAsString());
        } catch (IllegalArgumentException ex) {
            io.github.kosmx.emotes.common.CommonData.LOGGER.warn("Skipping invalid emote UUID in settings");
            return null;
        }
    }
}
