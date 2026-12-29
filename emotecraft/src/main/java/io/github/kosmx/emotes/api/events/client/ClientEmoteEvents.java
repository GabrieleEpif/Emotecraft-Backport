package io.github.kosmx.emotes.api.events.client;


import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.event.Event;
import com.zigythebird.playeranimcore.event.EventResult;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import io.github.kosmx.emotes.compat.ClassicClip;
import io.github.kosmx.emotes.compat.ClassicEvent;

import java.util.UUID;

/**
 * This API will be used on logical CLIENT SIDE
 * Server-side events are in {@link io.github.kosmx.emotes.api.events.server.ServerEmoteEvents}
 */
public final class ClientEmoteEvents implements ClassicClientEvents {

    @FunctionalInterface
    interface ClassicVerifier extends EmoteVerifier {
        @Override dev.kosmx.playerAnim.core.impl.event.EventResult verify(KeyframeAnimation clip, UUID id);
        @Override default EventResult verify(Animation animation, UUID id) {
            return ClassicEvent.result(verify(ClassicClip.view(animation, 0), id));
        }
    }

    @FunctionalInterface
    interface ClassicPlay extends EmotePlayEvent {
        @Override void onEmotePlay(KeyframeAnimation clip, UUID id);
        @Override default void onEmotePlay(Animation animation, float tick, UUID id) {
            onEmotePlay(ClassicClip.view(animation, tick), id);
        }
    }

    /**
     * Client verify emote if it can be played, or it has to be cancelled.<br>
     * Return with {@link EventResult#PASS} if you allow it and {@link EventResult#FAIL} if you deny it.<br>
     * Invoking this event does not mean the emote will be played even if the event wasn't cancelled.
     */
    public static final Event<EmoteVerifier> EMOTE_VERIFICATION = new Event<>(listeners -> (emote, userID) -> {
        KeyframeAnimation view = null;
        for (EmoteVerifier listener : listeners) {
            EventResult result;
            if (listener instanceof ClassicVerifier classic) {
                if (view == null) view = ClassicClip.view(emote, 0);
                result = ClassicEvent.result(classic.verify(view, userID));
            } else {
                result = listener.verify(emote, userID);
            }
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
         * {@link EventResult#PASS}:
         * this callback allows the emote to be played. NOTE: other callbacks can refuse it
         * <p>
         * {@link EventResult#SUCCESS}:
         * Emote will be allowed BUT no other callbacks will be invoked. DO NOT DO THIS
         * I don't even know, why do I allow this
         *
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
     * Invoked when someone is starting an emote (can be the main player)
     * For checking and cancelling, use {@link ClientEmoteEvents#EMOTE_VERIFICATION}
     */
    public static final Event<EmotePlayEvent> EMOTE_PLAY = new Event<>(listeners -> (emote, tick, userID) -> {
        KeyframeAnimation view = null;
        for (EmotePlayEvent listener : listeners) {
            if (listener instanceof ClassicPlay classic) {
                if (view == null) view = ClassicClip.view(emote, tick);
                classic.onEmotePlay(view, userID);
            } else {
                listener.onEmotePlay(emote, tick, userID);
            }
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

    /**
     * A player is stopping the played emote by command
     * <p>
     * NOTE: Emote ending won't trigger any events
     */
    public static final Event<EmoteStopEvent> EMOTE_STOP = new Event<>(listeners -> (emote, userID) -> {
        for (EmoteStopEvent listener : listeners) {
            listener.onEmoteStop(emote, userID);
        }
    });


    @FunctionalInterface
    public interface EmoteStopEvent {

        /**
         * Used to create emote stop side effects
         * @param userID User ID
         */
        void onEmoteStop(UUID emoteID, UUID userID);
    }


    /**
     * The client player is stopping its own emote
     * It will trigger only if the command is from the client
     */
    public static final Event<LocalEmoteStopEvent> LOCAL_EMOTE_STOP = new Event<>(listeners -> () -> {
        for (LocalEmoteStopEvent listener : listeners) {
            listener.onEmoteStop();
        }
    });


    @FunctionalInterface
    public interface LocalEmoteStopEvent {

        /**
         * Used to create emote stop side effects
         */
        void onEmoteStop();
    }
}
