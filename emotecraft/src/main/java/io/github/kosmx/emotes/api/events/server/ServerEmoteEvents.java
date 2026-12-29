package io.github.kosmx.emotes.api.events.server;

import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.event.Event;
import com.zigythebird.playeranimcore.event.EventResult;

import java.util.UUID;

public final class ServerEmoteEvents implements ClassicServerEvents {

    /**
     * Server verify emote if it can be streamed, or it has to be cancelled.
     * Return with {@link EventResult#PASS} if you allow it and {@link EventResult#FAIL} if you deny it.
     */
    public static final Event<EmoteVerifier> EMOTE_VERIFICATION = new Event<>(listeners -> (emote, userID) -> {
        for (EmoteVerifier listener : listeners) {
            EventResult result = listener.verify(emote, userID);
            if (result == EventResult.FAIL || result == EventResult.SUCCESS) {
                return result;
            }
        }
        return EventResult.PASS;
    });

    @FunctionalInterface
    public interface EmoteVerifier {

        /**
         * Verify an emote
         * possible results:
         * <p>
         * {@link EventResult#FAIL}:
         * verification failed, won't allow user to play the emote
         * <p>
         * {@link EventResult#PASS}}:
         * this callback allows the emote to be played. NOTE: other callbacks can refuse it
         * <p>
         * {@link EventResult#SUCCESS}:
         * Emote will be allowed BUT no other callbacks will be invoked. DO NOT DO THIS
         * I don't even know, why do I allow this
         *
         * @param emote
         * @param userID
         * @return
         */
        EventResult verify(Animation emote, UUID userID);

        default dev.kosmx.playerAnim.core.impl.event.EventResult verify(
                dev.kosmx.playerAnim.core.data.KeyframeAnimation clip, UUID userID) {
            return switch (verify(io.github.kosmx.emotes.compat.ClassicClip.source(clip).animation(), userID)) {
                case FAIL -> dev.kosmx.playerAnim.core.impl.event.EventResult.FAIL;
                case SUCCESS -> dev.kosmx.playerAnim.core.impl.event.EventResult.CONSUME;
                case PASS -> dev.kosmx.playerAnim.core.impl.event.EventResult.PASS;
            };
        }
    }


    /**
     * Invoked when someone is starting an emote
     * For checking and cancelling, use {@link ServerEmoteEvents#EMOTE_VERIFICATION}
     */
    public static final Event<EmotePlayEvent> EMOTE_PLAY = new Event<>(listeners -> (emote, tick, userID) -> {
        for (EmotePlayEvent listener : listeners) {
            listener.onEmotePlay(emote, tick, userID);
        }
    });

    @FunctionalInterface
    public interface EmotePlayEvent {

        /**
         * Used to create emote play side effects
         * @param emoteData The played emote data
         * @param tick Current tick
         * @param userID User ID
         */
        void onEmotePlay(Animation emoteData, float tick, UUID userID);

        // A 2.2.7 lambda implements this exact descriptor. The PAL SAM stays unchanged.
        default void onEmotePlay(dev.kosmx.playerAnim.core.data.KeyframeAnimation clip, UUID userID) {
            var view = io.github.kosmx.emotes.compat.ClassicClip.source(clip);
            onEmotePlay(view.animation(), view.tick(), userID);
        }
    }

    public static final Event<EmoteStopEvent> EMOTE_STOP_BY_USER = new Event<>(listeners -> (emoteID, userID) -> {
        for (EmoteStopEvent listener : listeners) {
            listener.onStopEmote(emoteID, userID);
        }
    });

    @FunctionalInterface
    public interface EmoteStopEvent {

        /**
         * Only used when a user stops an emote-play,
         * Finishing an emote will NOT invoke it
         * @param emoteID the ID of the emote
         * @param userID the ID of the user
         */
        void onStopEmote(UUID emoteID, UUID userID);
    }
}
