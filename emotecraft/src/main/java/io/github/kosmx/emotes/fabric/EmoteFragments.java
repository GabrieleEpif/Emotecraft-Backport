// Unofficial Fabric 1.19.2 transport extension by Vorian, 2026-12-22.
package io.github.kosmx.emotes.fabric;

import java.nio.ByteBuffer;

/** One ordered upload per connection. Only accessed from the server thread. */
public final class EmoteFragments {
    public static final int VANILLA = 32767;
    public static final int MAX = 256 * 1024;
    public static final int HEADER = 12;
    public static final int CHUNK = VANILLA - HEADER;
    private static final int TIMEOUT = 100;
    private byte[] pending;
    private int id, received, started;

    void clear() {
        pending = null;
        received = 0;
    }

    void expire(int tick) {
        if (pending != null && tick - started >= TIMEOUT) clear();
    }

    byte[] accept(byte[] frame, int tick) {
        expire(tick);
        if (frame.length <= HEADER || frame.length > VANILLA) {
            clear();
            return null;
        }
        ByteBuffer input = ByteBuffer.wrap(frame);
        int sequence = input.getInt();
        int total = input.getInt();
        int offset = input.getInt();
        if (total <= VANILLA || total > MAX || offset < 0 || offset >= total ||
                input.remaining() != Math.min(CHUNK, total - offset)) {
            clear();
            return null;
        }
        if (offset == 0) {
            clear();
            pending = new byte[total];
            id = sequence;
            started = tick;
        }
        if (pending == null || id != sequence || total != pending.length || received != offset) {
            clear();
            return null;
        }
        int count = input.remaining();
        input.get(pending, offset, count);
        received += count;
        if (received < total) return null;
        byte[] complete = pending;
        clear();
        return complete;
    }
}
