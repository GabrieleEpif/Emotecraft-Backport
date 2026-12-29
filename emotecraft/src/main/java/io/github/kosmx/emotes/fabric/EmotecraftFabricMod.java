package io.github.kosmx.emotes.fabric;

import io.github.kosmx.emotes.api.proxy.AbstractNetworkInstance;
import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.common.SerializableConfig;
import io.github.kosmx.emotes.common.network.*;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.server.config.*;
import io.github.kosmx.emotes.server.network.*;
import io.github.kosmx.emotes.server.serializer.UniversalEmoteSerializer;
import io.netty.buffer.Unpooled;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.*;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import java.io.IOException;
import java.util.*;

public final class EmotecraftFabricMod implements ModInitializer {
    public static final Identifier CHANNEL = new Identifier(CommonData.MOD_ID, CommonData.playEmoteID);

    public static final Identifier FRAGMENTS = new Identifier(CommonData.MOD_ID, "upload_v1");

    private static java.util.concurrent.ExecutorService reader;
    private static volatile long revision;
    private static boolean reading;

    static int reloadLibrary(net.minecraft.server.MinecraftServer mc) {
        revision++;
        if (!reading) startRead(mc);
        return 1;
    }

    private static void startRead(net.minecraft.server.MinecraftServer mc) {
        var executor = reader;
        var config = Serializer.getConfig();
        boolean builtin = config.loadBuiltinEmotes.get();
        boolean shared = config.loadEmotesServerSide.get();
        var root = config.permitsExternalFiles()
                ? io.github.kosmx.emotes.server.services.InstanceService.INSTANCE.getExternalEmoteDir() : null;
        long ticket = revision;
        reading = true;
        java.util.concurrent.CompletableFuture.supplyAsync(() ->
                UniversalEmoteSerializer.readLibrary(builtin, shared, root, () -> ticket != revision), executor)
                .whenCompleteAsync((library, error) -> {
                    if (reader != executor) return;
                    reading = false;
                    if (ticket != revision) {
                        startRead(mc);
                        return;
                    }
                    if (error != null) {
                        CommonData.LOGGER.error("Server library reload failed", error);
                        UniversalEmoteSerializer.install(UniversalEmoteSerializer.readLibrary(false, false, null, () -> false));
                    } else UniversalEmoteSerializer.install(library);
                    ((Server) AbstractServerEmotePlay.getInstance()).refreshPeers();
                    CommonData.LOGGER.info("Server library ready: {} shared emotes", UniversalEmoteSerializer.SERVER_EMOTES.size());
                }, mc);
    }

    static boolean connected(UUID id) {
        var peer = ((Server) AbstractServerEmotePlay.getInstance()).connections.get(id);
        return peer != null && peer.isActive();
    }

    @Override public void onInitialize() {
        EmoteCommands.register();
        Serializer.INSTANCE = new Serializer<>(new ConfigSerializer<>(SerializableConfig::new), SerializableConfig.class);
        if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER) Serializer.getConfig();
        Server server = (Server) AbstractServerEmotePlay.getInstance();
        ServerLifecycleEvents.SERVER_STARTING.register(mc -> {
            reader = java.util.concurrent.Executors.newSingleThreadExecutor(task -> {
                Thread thread = new Thread(task, "Emotecraft server library");
                thread.setDaemon(true);
                return thread;
            });
            reloadLibrary(mc);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(mc -> {
            revision++;
            reader.shutdownNow();
            reader = null;
            reading = false;
            server.connections.clear();
            UniversalEmoteSerializer.install(UniversalEmoteSerializer.readLibrary(false, false, null, () -> false));
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, mc) -> server.connections.remove(handler.player.getUuid()));
        ServerPlayerEvents.AFTER_RESPAWN.register((before, after, alive) -> {
            Peer peer = server.connections.get(after.getUuid());
            if (peer != null) {
                peer.upload.clear();
                peer.player = after;
                peer.tracker.setPlayedEmote(null, false, 0);
            }
        });
        EntityTrackingEvents.START_TRACKING.register((entity, observer) -> {
            if (entity instanceof ServerPlayerEntity player)
                server.playerStartTracking(server.connections.get(player.getUuid()), server.connections.get(observer.getUuid()));
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(mc -> {
            int tick = mc.getTicks();
            if (tick % 20 == 0) server.connections.values().forEach(peer -> peer.upload.expire(tick));
        });
        registerReceiver(server, CHANNEL, false);
        registerReceiver(server, FRAGMENTS, true);
    }

    private static void registerReceiver(Server server, Identifier channel, boolean fragment) {
        ServerPlayNetworking.registerGlobalReceiver(channel, (mc, player, handler, buf, sender) -> {
            if (buf.readableBytes() > EmoteFragments.VANILLA) return;
            byte[] data = new byte[buf.readableBytes()];
            buf.readBytes(data);
            mc.execute(() -> {
                if (mc.getPlayerManager().getPlayer(handler.player.getUuid()) == handler.player) server.receive(handler.player, data, fragment);
            });
        });
    }

    public static final class Server extends AbstractServerEmotePlay<Peer> {
        private final Map<UUID, Peer> connections = new HashMap<>();

        @Override protected boolean libraryReady() { return !reading; }

        private void refreshPeers() {
            for (Peer peer : connections.values()) {
                if (!peer.isActive()) continue;
                if (Serializer.getConfig().restrictToServerEmotes.get() && !peer.getEmoteTracker().isForced())
                    stopEmote(peer, null);
                presenceResponse(peer, true);
            }
        }

        private void receive(ServerPlayerEntity player, byte[] bytes, boolean fragment) {
            Peer peer = connections.computeIfAbsent(player.getUuid(), id -> new Peer(player));
            int now = player.getServer().getTicks();
            if (now - peer.start >= 20) {
                peer.start = now;
                peer.messages = 0;
            }
            if (++peer.messages > 40) {
                peer.upload.clear();
                return;
            }
            if (fragment) {
                if (!peer.ready || !peer.getRemoteVersions().containsKey(PacketConfig.NEW_ANIMATION_FORMAT)) return;
                bytes = peer.upload.accept(bytes, now);
                if (bytes == null) return;
                CommonData.LOGGER.debug("Reassembled Emotecraft upload of {} bytes", bytes.length);
            } else peer.upload.clear();
            var buf = Unpooled.wrappedBuffer(bytes);
            try {
                EmotePacket packet = new EmotePacket(buf, PacketBound.SERVER);
                if (packet.data.purpose != PacketTask.CONFIG && !peer.ready) return;
                receiveMessage(packet, peer);
                if (packet.data.purpose == PacketTask.CONFIG) {
                    for (var other : player.getServer().getPlayerManager().getPlayerList()) {
                        if (other != player && PlayerLookup.tracking(other).contains(player))
                            playerStartTracking(connections.get(other.getUuid()), peer);
                    }
                }
            } catch (IOException | RuntimeException e) {
                CommonData.LOGGER.warn("Rejected emote packet from {}: {}", player.getUuid(), e.toString());
            } finally {
                buf.release();
            }
        }

        // Always cross the cancellable 2.2.7 hooks with a real entity. A
        // connection in its place would skip mount and effect restrictions.
        @Override protected void handleStreamEmote(NetData data, Peer peer) throws IOException {
            super.handleStreamEmote(data, peer.player, peer);
        }

        @Override protected void streamEmote(NetData data, Peer peer, boolean forced, boolean fromPlayer) {
            super.streamEmote(data, peer.player, forced, fromPlayer);
        }

        @Override protected Peer getPlayerNetworkInstance(Object player) {
            if (!(player instanceof ServerPlayerEntity entity)) return null;
            Peer peer = connections.get(entity.getUuid());
            return peer != null && peer.player == entity ? peer : null;
        }

        @Override protected UUID getUUIDFromPlayer(Peer peer) { return peer.player.getUuid(); }
        @Override protected Peer getPlayerFromUUID(UUID id) { return connections.get(id); }

        @Override protected void sendForEveryoneElse(NetData data, Peer source) {
            for (var viewer : PlayerLookup.tracking(source.player)) {
                Peer target = connections.get(viewer.getUuid());
                if (target != null && target != source) sendForPlayer(data, source, target);
            }
        }
    }

    public static final class Peer extends AbstractNetworkInstance implements IServerNetworkInstance {
        private ServerPlayerEntity player;
        private final EmotePlayTracker tracker = new EmotePlayTracker();
        private boolean ready;
        private int messages;
        private int start;
        private final EmoteFragments upload = new EmoteFragments();

        Peer(ServerPlayerEntity player) { this.player = player; }
        @Override public boolean isActive() { return ready && ServerPlayNetworking.canSend(player, CHANNEL); }
        @Override public EmotePlayTracker getEmoteTracker() { return tracker; }

        @Override public void presenceResponse() {
            ready = true;
            CommonData.LOGGER.info("Emotecraft handshake {} {}", player.getName().getString(), getRemoteVersions());
            AbstractServerEmotePlay.getInstance().presenceResponse(this, true);
        }

        @Override public void sendMessage(EmotePacket packet, UUID target) {
            PacketByteBuf out = PacketByteBufs.create();
            try {
                packet.write(out, PacketBound.CLIENT);
                if (out.readableBytes() > CommonData.MAX_PACKET_SIZE) throw new IllegalArgumentException("Payload too large");
                ServerPlayNetworking.send(player, CHANNEL, out);
            } catch (RuntimeException e) {
                if (out.refCnt() > 0) out.release();
                CommonData.LOGGER.warn("Cannot send emote to {}: {}", player.getUuid(), e.toString());
            }
        }
    }
}
