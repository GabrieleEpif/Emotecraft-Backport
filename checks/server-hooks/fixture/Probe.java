package compatcheck;

import com.mojang.brigadier.CommandDispatcher;
import io.github.kosmx.emotes.api.proxy.INetworkInstance;
import io.github.kosmx.emotes.common.network.objects.NetData;
import io.github.kosmx.emotes.server.network.AbstractServerEmotePlay;
import io.github.kosmx.emotes.server.network.IServerNetworkInstance;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.io.IOException;
import java.util.UUID;

/** Synthetic prelaunch test for a disposable Fabric server, without a world or clients. */
public final class Probe implements PreLaunchEntrypoint {
    public static int commands, requests, streams;

    static final class Server extends AbstractServerEmotePlay<IServerNetworkInstance> {
        @Override protected UUID getUUIDFromPlayer(IServerNetworkInstance peer) { throw new AssertionError(); }
        @Override protected IServerNetworkInstance getPlayerFromUUID(UUID player) { throw new AssertionError(); }
        @Override protected void sendForEveryoneElse(NetData data, IServerNetworkInstance peer) { throw new AssertionError(); }
        @Override protected IServerNetworkInstance getPlayerNetworkInstance(Object entity) {
            throw new AssertionError("Entity lookup reached after cancellation");
        }

        void exercise() throws IOException {
            Object entity = new Object();
            handleStreamEmote(new NetData(), entity, (INetworkInstance) null);
            streamEmote(new NetData(), entity, false, true);
        }
    }

    @Override public void onPreLaunch() {
        try {
            var dispatcher = new CommandDispatcher<>();
            var commandsClass = Class.forName("io.github.kosmx.emotes.arch.ServerCommands");
            var register = java.util.Arrays.stream(commandsClass.getDeclaredMethods())
                    .filter(m -> m.getName().equals("register") && m.getParameterCount() == 3)
                    .findFirst().orElseThrow();
            register.invoke(null, dispatcher, null, null);
            if (commands != 1 || !dispatcher.getRoot().getChildren().isEmpty())
                throw new AssertionError("Unexpected command registration");
            new Server().exercise();
            if (requests != 1 || streams != 1) throw new AssertionError("Expected one cancellation per hook");
            System.out.println("PASS synthetic command, request and stream cancellations");
        } catch (ReflectiveOperationException | IOException e) {
            throw new AssertionError(e);
        }
    }
}
