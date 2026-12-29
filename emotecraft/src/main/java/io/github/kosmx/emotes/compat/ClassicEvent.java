// 2.2.7 compatibility variant, Vorian, 2026-12-29.
package io.github.kosmx.emotes.compat;

import dev.kosmx.playerAnim.core.impl.event.Event;
import java.util.ArrayList;
import java.util.Objects;
import java.util.function.Function;

/**
 * Mirror each 2.2.7 registration in PAL at the point it occurs. Initializing
 * another field must never change where a verifier runs or which veto wins.
 * Keep the original event's own invoker restricted to legacy registrations.
 */
public final class ClassicEvent<T> extends Event<T> {
    private record Entry<T>(T listener, T adapter) {}
    private final ArrayList<Entry<T>> entries = new ArrayList<>();
    private final com.zigythebird.playeranimcore.event.Event<T> modern;
    private final Function<T, T> adapt;

    public ClassicEvent(Class<T> type, Invoker<T> invoker,
                        com.zigythebird.playeranimcore.event.Event<T> modern, Function<T, T> adapt) {
        super(type, invoker);
        this.modern = modern;
        this.adapt = adapt;
    }

    @Override public void register(T listener) {
        T adapter = adapt.apply(Objects.requireNonNull(listener, "listener can not be null"));
        super.register(listener);
        entries.add(new Entry<>(listener, adapter));
        modern.register(adapter);
    }

    @Override public void unregister(T listener) {
        // Player Animator permits duplicate registrations and removes the first equal listener.
        for (int i = 0; i < entries.size(); i++) {
            if (Objects.equals(listener, entries.get(i).listener())) {
                super.unregister(listener);
                modern.unregister(entries.remove(i).adapter());
                return;
            }
        }
    }

    public static com.zigythebird.playeranimcore.event.EventResult result(
            dev.kosmx.playerAnim.core.impl.event.EventResult old) {
        if (old == dev.kosmx.playerAnim.core.impl.event.EventResult.FAIL)
            return com.zigythebird.playeranimcore.event.EventResult.FAIL;
        if (old == dev.kosmx.playerAnim.core.impl.event.EventResult.CONSUME)
            return com.zigythebird.playeranimcore.event.EventResult.SUCCESS;
        return com.zigythebird.playeranimcore.event.EventResult.PASS;
    }
}
