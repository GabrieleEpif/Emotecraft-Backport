// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Vorian. Independent implementation for the unofficial backport.
package org.redlance.mocha.parser.util.network;

import io.netty.buffer.ByteBuf;

/** The low seven bits of each octet carry successive groups of the 32-bit pattern. */
public class VarIntUtils {
    public static int readVarInt(ByteBuf buf) {
        int result = 0;
        for (int shift = 0; shift < Integer.SIZE && buf.isReadable(); shift += 7) {
            int octet = buf.readUnsignedByte();
            result |= (octet % 128) << shift;
            if (octet < 128) return result;
        }
        throw new IllegalStateException("Bad VarInt decoded");
    }

    public static void writeVarInt(ByteBuf buf, int value) {
        // Preserve the existing ByteBuf contract, even on a swapped view. The first
        // four octets form one write at most. A fifth octet is always separate.
        int bits = Integer.SIZE - Integer.numberOfLeadingZeros(value);
        int size = Math.max(1, (bits + 6) / 7);
        int block = Math.min(size, Integer.BYTES);
        int word = 0;
        for (int group = 1; group <= block; ++group) {
            int payload = value & 127;
            value >>>= 7;
            word = (word << 8) | payload | (group < size ? 128 : 0);
        }
        switch (block) {
            case 1 -> buf.writeByte(word);
            case 2 -> buf.writeShort(word);
            case 3 -> buf.writeMedium(word);
            case 4 -> buf.writeInt(word);
        }
        if (size > block) buf.writeByte(value);
    }
}
