package cam72cam.immersiverailroading.entity.physics.chrono;

import cam72cam.immersiverailroading.ImmersiveRailroading;
import cam72cam.immersiverailroading.util.MathUtil;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.world.World;

import java.util.HashMap;
import java.util.Map;

public class ClientChronoState implements ChronoState {
    private final static Map<World, ClientChronoState> states = new HashMap<>();

    /** Further apart than this would take too long to be smoothed */
    private static final double MAX_DELTA = 80;
    /**
     * The server sends its clock every 5 ticks, and a few more positions of the stock in advance. Without news from the
     * server the clock has to stop before these run out. It would be far ahead of the server otherwise when that
     * continues after a lag, and the stock would jump back.
     */
    private static final double MAX_AHEAD = 6;

    protected World world;
    private double tickID;
    private double tickSkew;
    private double lastServerTickID;

    private ClientChronoState(ServerChronoState server) {
        this.world = server.world;
        this.tickID = server.tickID;
        this.tickSkew = server.ticksPerSecond / 20;
        this.lastServerTickID = server.tickID;
    }

    private void tick() {
        tickID = advance(tickID, tickSkew, lastServerTickID);
    }

    static double advance(double tickID, double tickSkew, double serverTickID) {
        return Math.max(tickID, Math.min(tickID + tickSkew, serverTickID + MAX_AHEAD));
    }

    /**
     * How much faster or slower the client has to be until the next message of the server, which comes after 5 ticks.
     * A quarter of the distance is gone by then, unless that were too fast to look right. Less than a tick is most likely only the time that packets need.
     */
    static double correction(double delta) {
        return Math.abs(delta) < 1 ? delta / 100 : MathUtil.clamp(delta, -10, 10) / 20;
    }

    @Override
    public double getTickID() {
        return tickID;
    }

    @Override
    public double getTickSkew() {
        return tickSkew;
    }

    public static ClientChronoState getState(World world) {
        return states.get(world);
    }

    public static void updated(ServerChronoState server) {
        if (server.world == null) {
            // Client is not in this world
            return;
        }

        if (!states.containsKey(server.world)) {
            states.put(server.world, new ClientChronoState(server));
            return;
        }

        ClientChronoState client = getState(server.world);

        // Update tickSkew based on reported value
        client.tickSkew = server.ticksPerSecond / 20;

        client.lastServerTickID = server.tickID;

        double delta = server.tickID - client.tickID;

        if (Math.abs(delta) > MAX_DELTA) {
            // We default to server time and assume something strange has happened
            ImmersiveRailroading.warn("Server/Client desync, skipping from %s to %s",  client.tickID, server.tickID);
            client.tickID = server.tickID;
        } else {
            // Standard skew assumption
            client.tickSkew = Math.max(0, client.tickSkew + correction(delta));
        }
    }

    private static long lastWorldTickId = -1;
    static {
        ClientEvents.TICK.subscribe(() -> {
            if (MinecraftClient.isReady()) {
                long currWorldTickId = MinecraftClient.getPlayer().getWorld().getTicks();
                if (currWorldTickId != lastWorldTickId) { // Handles paused singleplayer vs multiplayer
                    lastWorldTickId = currWorldTickId;
                    ClientChronoState state = getState(MinecraftClient.getPlayer().getWorld());
                    if (state != null) {
                        state.tick();
                    }
                }
            }
        });
    }
}
