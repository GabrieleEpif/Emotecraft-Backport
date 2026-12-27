// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Vorian.
package org.redlance.mocha.parser.util.network;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.nio.ByteOrder;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class VarIntWireTest {
    @Test void boundaryOctets() {
        int[] values = {0, 1, 127, 128, 300, 16383, 16384, 2097151, 2097152, 268435455,
                268435456, Integer.MAX_VALUE, Integer.MIN_VALUE, -1};
        String[] vectors = {"00", "01", "7f", "8001", "ac02", "ff7f", "808001", "ffff7f",
                "80808001", "ffffff7f", "8080808001", "ffffffff07", "8080808008", "ffffffff0f"};
        ByteBuf b = Unpooled.buffer();
        try {
            for (int i = 0; i < values.length; i++) {
                b.clear().writeByte(77).readByte();
                VarIntUtils.writeVarInt(b, values[i]);
                assertEquals(vectors[i], ByteBufUtil.hexDump(b));
                b.writeByte(65);
                assertEquals(values[i], VarIntUtils.readVarInt(b));
                assertEquals(65, b.readUnsignedByte());
            }
        } finally { b.release(); }
    }

    @Test void preservesPositionOnMalformedInput() {
        ByteBuf b = Unpooled.buffer();
        try {
            for (int n = 0; n <= 6; n++) {
                b.clear();
                for (int i = 0; i < n; i++) b.writeByte(128);
                assertThrows(IllegalStateException.class, () -> VarIntUtils.readVarInt(b));
                assertEquals(Math.min(n, 5), b.readerIndex());
            }
            b.clear().writeBytes(ByteBufUtil.decodeHexDump("808080807f12"));
            assertEquals(0xf0000000, VarIntUtils.readVarInt(b));
            assertEquals(18, b.readUnsignedByte());
        } finally { b.release(); }
    }

    @Test void streamRoundTrip() {
        ByteBuf b = Unpooled.buffer();
        try {
            int[] values = new Random(176).ints(4096).toArray();
            for (int v : values) VarIntUtils.writeVarInt(b, v);
            for (int v : values) assertEquals(v, VarIntUtils.readVarInt(b));
            assertFalse(b.isReadable());
        } finally { b.release(); }
    }

    @SuppressWarnings("deprecation")
    @Test void preservesSwappedWrites() {
        ByteBuf b = Unpooled.buffer().order(ByteOrder.LITTLE_ENDIAN);
        try {
            VarIntUtils.writeVarInt(b, 300);
            VarIntUtils.writeVarInt(b, 0x10000001);
            assertEquals("02ac8080808101", ByteBufUtil.hexDump(b));
        } finally { b.release(); }
    }
}
