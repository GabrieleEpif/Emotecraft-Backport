package io.github.kosmx.emotes.arch;

import com.zigythebird.playeranimcore.event.EventResult;
import io.github.kosmx.emotes.api.events.client.ClientEmoteEvents;
import io.github.kosmx.emotes.api.events.server.ServerEmoteEvents;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ListenerContractTest {
    private static final UUID PLAYER = new UUID(3, 5);
    private static final UUID CLIP = new UUID(7, 9);

    @Test void clientValidationStopsAtFirstDecisionAndHonoursRemoval() {
        var event = ClientEmoteEvents.EMOTE_VERIFICATION;
        var invoke = event.invoker();
        var seen = new ArrayList<UUID>();
        ClientEmoteEvents.EmoteVerifier pass = (a, id) -> { seen.add(id); return EventResult.PASS; };
        ClientEmoteEvents.EmoteVerifier accept = (a, id) -> EventResult.SUCCESS;
        ClientEmoteEvents.EmoteVerifier reject = (a, id) -> EventResult.FAIL;
        try {
            event.register(pass);
            event.register(accept);
            event.register(reject);
            assertEquals(EventResult.SUCCESS, invoke.verify(null, PLAYER));
            event.unregister(accept);
            assertEquals(EventResult.FAIL, invoke.verify(null, PLAYER));
            event.unregister(reject);
            assertEquals(EventResult.PASS, invoke.verify(null, PLAYER));
            assertEquals(List.of(PLAYER, PLAYER, PLAYER), seen);
        } finally {
            event.unregister(pass);
            event.unregister(accept);
            event.unregister(reject);
        }
    }

    @Test void serverRejectionTakesPrecedenceOverSubsequentListeners() {
        var event = ServerEmoteEvents.EMOTE_VERIFICATION;
        var invoke = event.invoker();
        ServerEmoteEvents.EmoteVerifier pass = (a, id) -> EventResult.PASS;
        ServerEmoteEvents.EmoteVerifier reject = (a, id) -> EventResult.FAIL;
        ServerEmoteEvents.EmoteVerifier accept = (a, id) -> EventResult.SUCCESS;
        try {
            assertThrows(NullPointerException.class, () -> event.register(null));
            event.register(pass);
            event.register(reject);
            event.register(accept);
            assertEquals(EventResult.FAIL, invoke.verify(null, PLAYER));
            event.unregister(reject);
            assertEquals(EventResult.SUCCESS, invoke.verify(null, PLAYER));
        } finally {
            event.unregister(pass);
            event.unregister(reject);
            event.unregister(accept);
        }
        assertEquals(EventResult.PASS, invoke.verify(null, PLAYER));
    }

    @Test void playbackCallbacksPreserveOrderFractionalTickAndIdentifiers() {
        var calls = new ArrayList<Object>();
        ClientEmoteEvents.EmotePlayEvent first = (a, t, p) -> calls.add(p);
        ClientEmoteEvents.EmotePlayEvent second = (a, t, p) -> calls.add(t);
        ClientEmoteEvents.EmoteStopEvent remote = (a, p) -> calls.addAll(List.of(a, p));
        ClientEmoteEvents.LocalEmoteStopEvent local = () -> calls.add("local");
        ServerEmoteEvents.EmotePlayEvent play = (a, t, p) -> calls.addAll(List.of(t, p));
        ServerEmoteEvents.EmoteStopEvent stop = (a, p) -> calls.addAll(List.of(a, p));
        try {
            ClientEmoteEvents.EMOTE_PLAY.register(first);
            ClientEmoteEvents.EMOTE_PLAY.register(second);
            ClientEmoteEvents.EMOTE_STOP.register(remote);
            ClientEmoteEvents.LOCAL_EMOTE_STOP.register(local);
            ServerEmoteEvents.EMOTE_PLAY.register(play);
            ServerEmoteEvents.EMOTE_STOP_BY_USER.register(stop);
            ClientEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(null, 3.75f, PLAYER);
            ServerEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(null, 4.25f, PLAYER);
            ClientEmoteEvents.LOCAL_EMOTE_STOP.invoker().onEmoteStop();
            ServerEmoteEvents.EMOTE_STOP_BY_USER.invoker().onStopEmote(CLIP, PLAYER);
            ClientEmoteEvents.EMOTE_STOP.invoker().onEmoteStop(CLIP, PLAYER);
            assertEquals(List.of(PLAYER, 3.75f, 4.25f, PLAYER, "local", CLIP, PLAYER, CLIP, PLAYER), calls);
        } finally {
            ClientEmoteEvents.EMOTE_PLAY.unregister(first);
            ClientEmoteEvents.EMOTE_PLAY.unregister(second);
            ClientEmoteEvents.EMOTE_STOP.unregister(remote);
            ClientEmoteEvents.LOCAL_EMOTE_STOP.unregister(local);
            ServerEmoteEvents.EMOTE_PLAY.unregister(play);
            ServerEmoteEvents.EMOTE_STOP_BY_USER.unregister(stop);
        }
    }
}
