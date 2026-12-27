package io.github.kosmx.emotes.fabric;

import java.nio.ByteBuffer;
import java.util.Random;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static io.github.kosmx.emotes.fabric.EmoteFragments.*;

class EmoteFragmentsTest {
    private final EmoteFragments upload = new EmoteFragments();
    private static byte[] frame(byte[] body, int offset, int id) {
        int count = Math.min(CHUNK,body.length-offset);
        return ByteBuffer.allocate(HEADER+count).putInt(id).putInt(body.length).putInt(offset)
                .put(body,offset,count).array();
    }

    @Test void roundTrip() {
        for (int length : new int[]{VANILLA+1, 2*CHUNK, MAX}) {
            byte[] data = new byte[length];
            new Random(length).nextBytes(data);
            for (int offset=0;offset<length;offset+=CHUNK) {
                byte[] result=upload.accept(frame(data,offset,10),1);
                if (offset+CHUNK<length) assertNull(result);
                else assertArrayEquals(data,result);
            }
            assertNull(upload.accept(frame(data,CHUNK,10),2));
        }
    }

    @Test void noCrossTransferOrExpiredCompletion() {
        byte[] body = new byte[VANILLA+1];
        upload.accept(frame(body,0,1),0);
        assertNull(upload.accept(frame(body,CHUNK,2),1));
        assertNull(upload.accept(frame(body,CHUNK,1),2));
        upload.accept(frame(body,0,3),3);
        assertNull(upload.accept(frame(body,CHUNK,3),103));
        upload.accept(frame(body,0,4),104);
        upload.clear();
        assertNull(upload.accept(frame(body,CHUNK,4),105));
    }

    @Test void rejectsBadLengthsAndGaps() {
        for (int length : new int[]{0,HEADER,VANILLA+1}) assertNull(upload.accept(new byte[length],0));
        for (int length : new int[]{VANILLA,MAX+1}) {
            byte[] data=new byte[length];
            for(int offset=0;offset<length;offset+=CHUNK) assertNull(upload.accept(frame(data,offset,1),0));
        }
        byte[] data = new byte[3*CHUNK];
        upload.accept(frame(data,0,1),1);
        assertNull(upload.accept(frame(data,2*CHUNK,1),2));
        assertNull(upload.accept(frame(data,CHUNK,1),3));
    }
}
