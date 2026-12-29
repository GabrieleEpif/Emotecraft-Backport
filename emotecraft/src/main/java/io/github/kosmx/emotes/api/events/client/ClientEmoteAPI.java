package io.github.kosmx.emotes.api.events.client;

import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.api.services.IEmotecraftService;
import io.github.kosmx.emotes.common.tools.ServiceLoaderUtil;
import io.github.kosmx.emotes.compat.ClassicCatalog;
import org.jetbrains.annotations.Nullable;
import java.util.Collection;

public abstract class ClientEmoteAPI implements IEmotecraftService {
    private static final StackWalker CALLERS = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);
    /**
     * Stop play an emote.
     */
    public static boolean stopEmote() {
        return ClientEmoteAPI.playEmote(null, 0);
    }

    /** Legacy stop calls pass a null clip. */
    public static boolean playEmote(@Nullable dev.kosmx.playerAnim.core.data.KeyframeAnimation clip) {
        if (clip == null) return stopEmote();
        var view = io.github.kosmx.emotes.compat.ClassicClip.source(clip);
        return playEmote(view.animation(), view.tick());
    }

    /**
     * Start playing an emote.
     * @param animation animation, <code>null</code> to stop playing.
     * @return          Can the emote be played: this doesn't check server-side verification
     */
    public static boolean playEmote(@Nullable Animation animation) {
        return ClientEmoteAPI.playEmote(animation, 0);
    }

    /**
     * Start playing an emote.
     * @param animation animation, <code>null</code> to stop playing.
     * @param tick First tick
     * @return          Can the emote be played: this doesn't check server-side verification
     */
    public static boolean playEmote(@Nullable Animation animation, float tick) {
        return INSTANCE.playEmoteImpl(animation, tick);
    }

    /**
     * A list of client-side active emotes.
     * You can not modify the list.
     * @return Client-side active emotes
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Collection<Animation> clientEmoteList() {
        return ClassicCatalog.expectsLegacy(CALLERS.getCallerClass())
                ? (Collection) classicEmoteList() : clientAnimations();
    }

    public static Collection<dev.kosmx.playerAnim.core.data.KeyframeAnimation> classicEmoteList() {
        return ClassicCatalog.views(clientAnimations());
    }

    public static Collection<Animation> clientAnimations() {
        return INSTANCE.clientEmoteListImpl();
    }

    // ---- IMPLEMENTATION ---- //

    protected static final ClientEmoteAPI INSTANCE = ServiceLoaderUtil.loadService(ClientEmoteAPI.class);

    protected abstract boolean playEmoteImpl(Animation animation, float tick);

    protected abstract Collection<Animation> clientEmoteListImpl();

    @Override
    public boolean isActive() {
        return true;
    }
}
