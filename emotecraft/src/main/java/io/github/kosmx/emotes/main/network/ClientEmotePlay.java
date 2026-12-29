package io.github.kosmx.emotes.main.network;

import com.zigythebird.playeranim.api.PlayerAnimationAccess;
import com.zigythebird.playeranimcore.animation.Animation;
import com.zigythebird.playeranimcore.event.EventResult;
import io.github.kosmx.emotes.api.events.client.*;
import io.github.kosmx.emotes.api.proxy.INetworkInstance;
import io.github.kosmx.emotes.arch.network.client.ClientNetwork;
import io.github.kosmx.emotes.common.CommonData;
import io.github.kosmx.emotes.common.network.EmotePacket;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.fabric.EmotecraftClientFabricMod;
import io.github.kosmx.emotes.main.emotePlay.EmotePlayer;
import net.minecraft.client.MinecraftClient;
import io.github.kosmx.emotes.PlatformTools;
import net.minecraft.text.Text;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import java.util.*;

public final class ClientEmotePlay extends ClientEmoteAPI {
    public static final Identifier LAYER = new Identifier("emotecraft", "emote");
    public static final Map<UUID, Animation> local = new LinkedHashMap<>();
    private static final Map<INetworkInstance, Map<UUID, Animation>> remote = new IdentityHashMap<>();
    private static final Map<UUID, Pending> waiting = new HashMap<>();
    private static int clock;
    private static int revision;
    public static int revision() { return revision; }
    private record Observer(UUID id, int loaded) {}
    private static final Deque<Observer> observers = new ArrayDeque<>();

    public static void observerLoaded(PlayerEntity observer) {
        observers.addLast(new Observer(observer.getUuid(), clock));
    }

    // Build 176 repeats the current position when a remote player first appears.
    // ClientPacketManager skips each transport that tracks playback on the server.
    public static void clientRepeatLocalEmote(Animation animation, float tick, UUID target) {
        var localPlayer = MinecraftClient.getInstance().player;
        if (localPlayer == null || animation == null || target == null || tick < 0 || !Float.isFinite(tick)) return;
        ClientPacketManager.send(new EmotePacket.Builder()
                .configureToStreamEmote(animation, localPlayer.getUuid()).configureEmoteTick(tick), target);
    }
    private record Pending(NetData data, int received) {}

    public static void reload() { LibraryIO.reload(); }

    static void discardPersonal() {
        if (local.values().removeIf(a -> !Boolean.TRUE.equals(a.data().getRaw(
                io.github.kosmx.emotes.server.serializer.EmoteSerializer.BUILT_IN_KEY)))) revision++;
    }

    static void publish(Map<UUID, Animation> result) {
        local.clear();
        local.putAll(result);
        revision++;
    }

    public static void clear(INetworkInstance network) {
        waiting.clear();
        observers.clear();
        if (remote.remove(network) != null) revision++;
    }

    public static EmotePlayer of(PlayerEntity entity) {
        return (EmotePlayer) PlayerAnimationAccess.getPlayerAnimationLayer(entity, LAYER);
    }

    public static Animation find(UUID id) {
        if (id == null) return null;
        var main = remote.get(ClientNetwork.INSTANCE);
        if (main != null && main.containsKey(id)) return main.get(id);
        for (var map : remote.values()) if (map.containsKey(id)) return map.get(id);
        return local.get(id);
    }

    @Override protected Collection<Animation> clientEmoteListImpl() {
        Map<UUID, Animation> shared = new LinkedHashMap<>();
        remote.values().forEach(shared::putAll);
        var main = remote.get(ClientNetwork.INSTANCE);
        if (main != null) shared.putAll(main);
        return entries(local, shared);
    }

    static List<Animation> entries(Map<UUID, Animation> personal, Map<UUID, Animation> shared) {
        // EmoteHolder.findIfPresent in build 176 also compares by animation content.
        // Keep UUID lookups intact for saved slots. Server permissions are per UUID.
        var seen = new HashSet<Animation>();
        List<Animation> visible = new ArrayList<>();
        personal.forEach((id, animation) -> {
            if (!shared.containsKey(id) && seen.add(animation)) visible.add(animation);
        });
        visible.addAll(shared.values());
        return List.copyOf(visible);
    }

    @Override protected boolean playEmoteImpl(Animation animation, float tick) {
        return animation == null ? clientStopLocalEmote() : clientStartLocalEmote(animation, tick);
    }

    private static boolean canMove(PlayerEntity player) {
        var config = EmotecraftClientFabricMod.config();
        return Movement.within(player.getX()-player.prevX, player.getY(), player.prevY,
                player.getZ()-player.prevZ, config.stopThreshold.get(), config.yRatio.get());
    }

    // Like EmoteHolder.playEmote in build 176, this guard is limited to human input.
    public static boolean playFromInput(Animation animation) {
        var player = MinecraftClient.getInstance().player;
        return animation != null && player != null && canMove(player) && ClientEmoteAPI.playEmote(animation);
    }

    public static boolean clientStartLocalEmote(Animation animation) {
        return clientStartLocalEmote(animation, 0);
    }

    public static boolean clientStartLocalEmote(Animation animation, float tick) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || animation == null || tick < 0 || !Float.isFinite(tick) || isForcedEmote()) return false;
        var main = remote.get(ClientNetwork.INSTANCE);
        if (main != null) animation = main.getOrDefault(animation.uuid(), animation);
        ClientPacketManager.send(new EmotePacket.Builder().configureToStreamEmote(animation, player.getUuid())
                .configureEmoteTick(tick), null);
        play(player, animation, tick, false);
        return true;
    }

    public static boolean isForcedEmote() {
        var player = MinecraftClient.getInstance().player;
        if (player == null) return false;
        var controller = of(player);
        return controller != null && controller.forced && controller.isActive();
    }

    // Only set during synchronous local play callbacks on the client thread.
    private static Animation startingLocal;

    public static boolean clientStopLocalEmote() {
        var player = MinecraftClient.getInstance().player;
        if (player == null) return false;
        if (startingLocal != null) return clientStopLocalEmote(startingLocal);
        var controller = of(player);
        return EmotePlayer.isRunningEmote(controller) && clientStopLocalEmote(controller.getCurrentAnimationInstance());
    }

    public static boolean clientStopLocalEmote(Animation animation) {
        var player = MinecraftClient.getInstance().player;
        if (player == null || animation == null || isForcedEmote()) return false;
        if (startingLocal == animation) startingLocal = null;
        ClientPacketManager.send(new EmotePacket.Builder().configureToSendStop(animation.uuid(), player.getUuid()), null);
        of(player).stop();
        ClientEmoteEvents.LOCAL_EMOTE_STOP.invoker().onEmoteStop();
        return true;
    }

    public static boolean isEmoteAllowed(Animation animation, UUID player) {
        return !EmotecraftClientFabricMod.config().enablePlayerSafety.get()
                || !MinecraftClient.getInstance().shouldBlockMessages(player);
    }

    private static void play(PlayerEntity player, Animation animation, float tick, boolean forced) {
        // Build 176 notifies listeners before replacing the current animation.
        var client = MinecraftClient.getInstance();
        boolean local = player == client.player && !forced;
        if (local) startingLocal = animation;
        try {
            ClientEmoteEvents.EMOTE_PLAY.invoker().onEmotePlay(animation, tick, player.getUuid());
            if (local && startingLocal != animation) return;
        } finally {
            if (local) startingLocal = null;
        }
        var controller = of(player);
        controller.stop();
        controller.forced = forced;
        controller.triggerAnimation(animation, tick);
        if (player == client.player && PlatformTools.getCameraType().isFirstPerson()) {
            var perspective = EmotecraftClientFabricMod.config().cameraType.get();
            if (!perspective.isFirstPerson()) {
                controller.perspective = true;
                PlatformTools.setCameraType(perspective);
            }
        }
    }

    static void executeMessage(NetData data, INetworkInstance network) {
        MinecraftClient client = MinecraftClient.getInstance();
        switch (data.purpose) {
            case CONFIG -> {
                if (network == ClientNetwork.INSTANCE && remote.remove(network) != null) revision++;
                network.setVersions(data.versions);
                if (network instanceof ClientNetwork main) main.configured();
                CommonData.LOGGER.info("Emotecraft negotiated {}", data.versions);
            }
            case FILE -> {
                var files = remote.computeIfAbsent(network, key -> new LinkedHashMap<>());
                if (data.emoteData != null && (files.size() < 512 || files.containsKey(data.emoteData.uuid()))) {
                    files.put(data.emoteData.uuid(), data.emoteData);
                    revision++;
                }
            }
            case STOP -> {
                waiting.remove(data.player);
                var entity = PlatformTools.getAvatarFromUUID(data.player);
                if (entity == null) return;
                ClientEmoteEvents.EMOTE_STOP.invoker().onEmoteStop(data.stopEmoteID, data.player);
                var controller = of(entity);
                var current = controller.getCurrentAnimationInstance();
                if (current != null && current.uuid().equals(data.stopEmoteID)) controller.stop();
                if (entity == client.player && !data.isForced) {
                    PlatformTools.addToast(Text.translatable("emotecraft.blockedEmote"));
                }
            }
            case STREAM -> {
                if (!data.valid && EmotecraftClientFabricMod.config().alwaysValidate.get()) return;
                if (data.player == null || data.emoteData == null || !Float.isFinite(data.tick) || data.tick < 0) return;
                if (!isEmoteAllowed(data.emoteData, data.player)) return;
                if (ClientEmoteEvents.EMOTE_VERIFICATION.invoker().verify(data.emoteData, data.player) == EventResult.FAIL) return;
                var player = PlatformTools.getAvatarFromUUID(data.player);
                if (player != null) {
                    waiting.remove(data.player);
                    play(player, data.emoteData, data.tick, data.isForced);
                }
                else if (waiting.size() < 256 || waiting.containsKey(data.player)) waiting.put(data.player, new Pending(data, clock));
            }
            default -> CommonData.LOGGER.warn("Unknown packet task {}", data.purpose);
        }
    }

    private static boolean expired(Pending pending) {
        int age = clock - pending.received;
        return age > 2400 || !pending.data.emoteData.isPlayingAt(pending.data.tick + age);
    }

    public static it.unimi.dsi.fastutil.Pair<Animation, Float> getEmoteForUUID(UUID uuid) {
        Pending pending = waiting.remove(uuid);
        if (pending == null || expired(pending)) return null;
        return it.unimi.dsi.fastutil.Pair.of(pending.data.emoteData, pending.data.tick + (clock - pending.received));
    }

    public static void checkQueue() {
        waiting.values().removeIf(ClientEmotePlay::expired);
    }

    public static void tick(MinecraftClient client) {
        clock++;
        if (client.world == null || client.player == null) {
            observers.clear();
            return;
        }
        ClientNetwork.INSTANCE.tick();
        if (!waiting.isEmpty() && clock % 20 == 0) checkQueue();
        var player = client.player;
        var controller = of(player);
        while (!observers.isEmpty() && clock - observers.peekFirst().loaded() >= 2) {
            UUID target = observers.removeFirst().id();
            var observer = client.world.getPlayerByUuid(target);
            if (observer == null || target.equals(player.getUuid())) continue;
            var pending = waiting.get(target);
            if (pending != null) {
                var queued = getEmoteForUUID(target);
                if (queued != null) play(observer, queued.left(), queued.right(), pending.data.isForced);
            }
            if (controller.isActive())
                clientRepeatLocalEmote(controller.getCurrentAnimationInstance(), controller.getAnimationTicks(), target);
        }
        if (!controller.isActive()) return;
        var config = EmotecraftClientFabricMod.config();
        if (controller.perspective && PlatformTools.getCameraType() != config.cameraType.get()) controller.perspective = false;
        if (Movement.shouldStop(player.getPose(), config.checkPose.get(), controller.forced, canMove(player)))
            stopEmote();
    }
}
