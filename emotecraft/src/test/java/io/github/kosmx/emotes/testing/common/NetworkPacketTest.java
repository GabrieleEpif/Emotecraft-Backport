package io.github.kosmx.emotes.testing.common;

import com.zigythebird.playeranimcore.animation.Animation;
import io.github.kosmx.emotes.common.network.EmotePacket;
import io.github.kosmx.emotes.common.network.PacketBound;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.Pair;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.UUID;

/**
 * Test network data sending and receiving
 */
public class NetworkPacketTest {
    @Test
    void unknownOptionalSongDoesNotCreateAnEmptyTrack() throws IOException {
        var packet = new io.github.kosmx.emotes.common.network.objects.SongPacket();
        NetData data = new NetData();
        data.emoteData = RandomEmoteData.generateEmotes().left();
        data.versions.put(packet.getID(), (byte) 2);
        packet.read(Unpooled.EMPTY_BUFFER, data, (byte) 3);
        data.prepareAndValidate();
        Assertions.assertFalse(data.emoteData.data().has("song"));
        Assertions.assertTrue(data.skippedPackets.contains(packet.getID()));
        data.emoteData.data().put("song", "invalid");
        Assertions.assertFalse(packet.doWrite(data));
        data.emoteData.data().put("song", new net.raphimc.noteblocklib.format.nbs.model.NbsSong());
        Assertions.assertTrue(packet.doWrite(data));
        data.versions.put(packet.getID(), (byte) 1);
        Assertions.assertTrue(packet.doWrite(data));
        data.versions.put(packet.getID(), (byte) 3);
        Assertions.assertEquals(2, packet.getVer(data.versions));
        Assertions.assertTrue(packet.doWrite(data));
        data.versions.put(packet.getID(), (byte) 0);
        Assertions.assertFalse(packet.doWrite(data));
    }

    @Test
    @DisplayName("Network protocol test")
    public void netTest() throws IOException {
        Pair<Animation, Animation> pair = RandomEmoteData.generateEmotes();
        {
            EmotePacket.Builder builder = new EmotePacket.Builder();
            builder.setVersion(EmotePacket.defaultVersions);
            builder.configureToStreamEmote(pair.left());
            ByteBuf buf = Unpooled.buffer();
            builder.build().write(buf, PacketBound.CLIENT);

            //The array has been sent, hope, it will arrive correctly.
            //Assume it has happened, create a new ByteBuffer and read it.

            NetData data = new EmotePacket(buf, PacketBound.CLIENT).data; //That read expression is kinda funny
            Assertions.assertNotNull(data, "Data should be not null");
            Assertions.assertEquals(pair.left().boneAnimations(), data.emoteData.boneAnimations(), "The received data should contain the same emote");
            Assertions.assertEquals(pair.left().boneAnimations().hashCode(), data.emoteData.boneAnimations().hashCode(), "The received data should contain the same emote");
            buf.release();
        }

        {
            UUID randID = UUID.randomUUID();
            EmotePacket.Builder builder = new EmotePacket.Builder();
            builder.configureToSendStop(randID);
            ByteBuf buf = Unpooled.buffer();
            builder.build().write(buf, PacketBound.CLIENT);

            //The array has been sent, hope, it will arrive correctly.
            //Assume it has happened, create a new ByteBuffer and read it.

            NetData data = new EmotePacket(buf, PacketBound.CLIENT).data;
            Assertions.assertEquals(randID, data.stopEmoteID);
        }

        boolean shouldRemainFalse = false;
        try {
            UUID randID = UUID.randomUUID();
            EmotePacket.Builder builder = new EmotePacket.Builder();
            builder.configureToSendStop(randID);
            builder.configureToStreamEmote(pair.left());
            ByteBuf buf = Unpooled.buffer();
            builder.build().write(buf, PacketBound.CLIENT);

            //The array has been sent, hope, it will arrive correctly.
            //Assume it has happened, create a new ByteBuffer and read it.

            NetData data = new EmotePacket(buf, PacketBound.CLIENT).data;
            shouldRemainFalse = true; //That line should not bu used
        }catch (Exception ignored){

        }
        Assertions.assertFalse(shouldRemainFalse, "Writer didn't thrown exception");
    }

    @Test
    @DisplayName("PacketBound directional filtering")
    public void boundTest() {
        Animation emote = RandomEmoteData.generateEmotes().left();

        // A FILE emote carries the header sub-packet, which is bound TO_CLIENT only.
        EmotePacket packet = new EmotePacket.Builder()
                .strictSizeLimit(false).configureToSaveEmote(emote).build();

        ByteBuf client = Unpooled.buffer();
        packet.write(client, PacketBound.CLIENT);
        ByteBuf server = Unpooled.buffer();
        packet.write(server, PacketBound.SERVER);

        // Write side: the TO_CLIENT header is emitted only towards the client.
        Assertions.assertTrue(client.readableBytes() > server.readableBytes(),
                "Client-bound packet must include the TO_CLIENT header sub-packet");

        // Read side: both directions decode to a valid emote, and reading a client-bound
        // packet as the server skips the header sub-packet instead of choking on it.
        Assertions.assertNotNull(new EmotePacket(client.duplicate(), PacketBound.CLIENT).data.emoteData);
        Assertions.assertNotNull(new EmotePacket(client.duplicate(), PacketBound.SERVER).data.emoteData);
        Assertions.assertNotNull(new EmotePacket(server.duplicate(), PacketBound.SERVER).data.emoteData);

        client.release();
        server.release();
    }
}
