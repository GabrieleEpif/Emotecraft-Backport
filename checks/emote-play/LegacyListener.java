import io.github.kosmx.emotes.api.events.client.ClientEmoteEvents;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import java.util.UUID;
import java.util.function.BiConsumer;

// This file is compiled with the two-argument API only.
final class LegacyListener {
    static Runnable subscribe(boolean client, BiConsumer<UUID, UUID> seen) {
        if (client) {
            ClientEmoteEvents.EmotePlayEvent listener = (clip, player) -> seen.accept(clip.getUuid(), player);
            ClientEmoteEvents.EMOTE_PLAY.register(listener);
            return () -> ClientEmoteEvents.EMOTE_PLAY.unregister(listener);
        }
        ServerEmoteEvents.EmotePlayEvent listener = (clip, player) -> seen.accept(clip.getUuid(), player);
        ServerEmoteEvents.EMOTE_PLAY.register(listener);
        return () -> ServerEmoteEvents.EMOTE_PLAY.unregister(listener);
    }
}
