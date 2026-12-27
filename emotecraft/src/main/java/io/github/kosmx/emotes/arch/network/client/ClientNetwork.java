package io.github.kosmx.emotes.arch.network.client;

import io.github.kosmx.emotes.PlatformTools;
import io.github.kosmx.emotes.api.proxy.AbstractNetworkInstance;
import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.common.network.*;
import io.github.kosmx.emotes.main.network.ClientPacketManager;
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import java.util.UUID;
import io.github.kosmx.emotes.fabric.EmoteFragments;
import static io.github.kosmx.emotes.fabric.EmotecraftFabricMod.CHANNEL;
import static io.github.kosmx.emotes.fabric.EmotecraftFabricMod.FRAGMENTS;

public final class ClientNetwork extends AbstractNetworkInstance {
    public static final ClientNetwork INSTANCE = new ClientNetwork();
    private boolean sentConfig;
    private boolean ready;
    private boolean upgraded;
    private int age;
    private int uploadId;

    public void init() {
        ClientPacketManager.init();
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (client.player != null) {
                var emote = io.github.kosmx.emotes.main.network.ClientEmotePlay.of(client.player);
                if (emote != null) emote.stop();
            }
            sentConfig = ready = upgraded = false;
            age = 0;
            setVersions(EmotePacket.defaultVersions);
            disconnect();
        });
        ClientPlayNetworking.registerGlobalReceiver(CHANNEL, (client, handler, input, sender) -> {
            byte[] data = new byte[input.readableBytes()];
            input.readBytes(data);
            client.execute(() -> {
                if (client.getNetworkHandler() != handler) return;
                var buf = Unpooled.wrappedBuffer(data);
                try {
                    EmotePacket packet = new EmotePacket(buf, PacketBound.CLIENT);
                    receiveMessage(packet);
                } catch (RuntimeException e) {
                    CommonData.LOGGER.warn("Invalid Emotecraft payload", e);
                } finally {
                    buf.release();
                }
            });
        });
    }

    public void tick() {
        if (!sentConfig && age++ % 10 == 0 && ClientPlayNetworking.canSend(CHANNEL)) {
            sentConfig = true;
            // Build 50 echoes the client map in its CONFIG reply. Start with capabilities
            // that its decoder actually understands. Only a PAL peer will advertise 0x99.
            var hello = new EmotePacket.Builder().configureToConfigExchange().build();
            hello.data.versions.remove(PacketConfig.NEW_ANIMATION_FORMAT);
            hello.data.versions.put(PacketConfig.LEGACY_ANIMATION_FORMAT, (byte) 2);
            hello.data.versions.put(PacketConfig.HEADER_PACKET, (byte) 1);
            hello.data.versions.put(PacketConfig.NBS_CONFIG, (byte) 1);
            sendMessage(hello, null);
        }
    }

    public void configured() {
        // The compatibility handshake can deliver the same map more than once.
        if (!ready && ClientPacketManager.isInstanceOutdatedForStreaming(this)) {
            PlatformTools.addToast(Text.translatable("emotecraft.different_server").formatted(net.minecraft.util.Formatting.RED));
        }
        ready = true;
        if (!upgraded && getRemoteVersions().containsKey(PacketConfig.NEW_ANIMATION_FORMAT)) {
            upgraded = true;
            sendMessage(new EmotePacket.Builder().configureToConfigExchange().build(), null);
        }
    }
    @Override public int maxDataSize() {
        return upgraded && ClientPlayNetworking.canSend(FRAGMENTS) ? EmoteFragments.MAX : EmoteFragments.VANILLA;
    }
    @Override public boolean isActive() { return ready; }

    // Build 50 adds PlayerData (6-byte header, UUID and forced flag) and
    // Player Animator 1.0.2 recreates missing standard bones before forwarding.
    private static final String[] CLASSIC_BONES = {"head","body","right_arm","right_leg",
            "left_arm","left_leg","left_item","right_item","torso"};

    private int uploadBudget(EmotePacket packet) {
        int limit = maxDataSize();
        var data = packet.data;
        if (data.emoteData == null || data.versions.containsKey(PacketConfig.NEW_ANIMATION_FORMAT)
                || data.versions.getOrDefault(PacketConfig.LEGACY_ANIMATION_FORMAT,(byte)0) != 2) return limit;
        if (data.player == null) limit -= 23;
        for (String name : CLASSIC_BONES) {
            if (data.emoteData.boneAnimations().containsKey(name)) continue;
            // Each empty v2 channel has one enabled flag and a four-byte count.
            int channels = com.zigythebird.playeranimcore.network.LegacyAnimationBinary.BEND_BONE.test(name) ? 8 : 6;
            limit -= 4 + com.zigythebird.playeranimcore.loading.UniversalAnimLoader.restorePlayerBoneName(name).length()
                    + channels * 5;
        }
        return limit;
    }

    @Override public void sendMessage(EmotePacket.Builder builder, UUID target) throws java.io.IOException {
        EmotePacket packet = builder.build();
        sendMessage(packet, target);
        if (packet.data.emoteData != null && packet.data.emoteData.data().has("song")
                && packet.data.skippedPackets.contains(PacketConfig.NBS_CONFIG)) {
            PlatformTools.addToast(Text.translatable("emotecraft.song_too_big_to_send"));
        }
    }

    @Override public void sendMessage(EmotePacket packet, UUID target) {
        if (target != null) packet.data.player = target;
        var buf = PacketByteBufs.create();
        try {
            packet.data.sizeLimit = uploadBudget(packet);
            packet.data.strictSizeLimit = true;
            packet.write(buf, PacketBound.SERVER);
            int total = buf.readableBytes();
            if (total <= EmoteFragments.VANILLA) {
                ClientPlayNetworking.send(CHANNEL, buf);
                return;
            }
            int id = ++uploadId;
            for (int offset = 0; offset < total; offset += EmoteFragments.CHUNK) {
                var chunk = PacketByteBufs.create();
                try {
                    chunk.writeInt(id).writeInt(total).writeInt(offset);
                    chunk.writeBytes(buf, Math.min(EmoteFragments.CHUNK, total-offset));
                    ClientPlayNetworking.send(FRAGMENTS, chunk);
                } catch (RuntimeException error) {
                    if (chunk.refCnt() > 0) chunk.release();
                    throw error;
                }
            }
            buf.release();
        } catch (RuntimeException e) {
            if (buf.refCnt() > 0) buf.release();
            CommonData.LOGGER.warn("Emote could not be sent: {}", e.toString());
            MinecraftClient.getInstance().inGameHud.setOverlayMessage(Text.translatable("legacy.local_only"), false);
        }
    }
}
