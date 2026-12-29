package io.github.kosmx.emotes.server.network;

import io.github.kosmx.emotes.common.network.objects.NetData;
import java.io.IOException;

/**
 * Keep the Legacy.8 peer descriptors available through normal JVM method
 * resolution. Name-only mixin selectors on AbstractServerEmotePlay must still
 * see just the original entity-based target for each method.
 */
abstract class StreamHooks<P extends IServerNetworkInstance> extends ClassicLookup<P> {
    protected void handleStreamEmote(NetData data, P peer) throws IOException {
        validateAndStream(data, peer);
    }

    protected void streamEmote(NetData data, P peer, boolean forced, boolean fromPlayer) {
        publishStream(data, peer, forced, fromPlayer);
    }

    abstract void validateAndStream(NetData data, P peer) throws IOException;
    abstract void publishStream(NetData data, P peer, boolean forced, boolean fromPlayer);
}
