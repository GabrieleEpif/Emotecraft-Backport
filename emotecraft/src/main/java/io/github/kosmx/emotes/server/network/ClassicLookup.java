// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.server.network;

import io.github.kosmx.emotes.api.events.server.ServerEmoteAPI;
import java.util.UUID;

/** The covariant override generates the (UUID)Object bridge used by older mixin shadows. */
abstract class ClassicLookup<P> extends ServerEmoteAPI {
    protected abstract P getPlayerFromUUID(UUID player);
}
