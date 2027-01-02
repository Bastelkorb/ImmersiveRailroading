package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.library.Augment;
import cam72cam.mod.world.World;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.legacyfabric.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.world.GameMode;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Dedicated server for the players of runGuestTest and runWatcherTest, see the task runFinishedServer.
 * When it is started again with the same world, it checks that the locomotive is still there.
 */
public class ServerScenario implements DedicatedServerModInitializer {
    private static final Logger LOGGER = LogManager.getLogger("ServerScenario");
    private MinecraftServer server;

    @Override
    public void onInitializeServer() {
        if (!"server".equals(System.getProperty("immersiverailroading.scenario"))) {
            return;
        }
        ServerLifecycleEvents.SERVER_STARTED.register(started -> {
            server = started;
            Thread thread = new Thread(this::run, "Scenario");
            thread.setDaemon(true);
            thread.start();
        });
    }

    private void run() {
        int failures = 0;
        try {
            Path saved = server.getWorld(0).getSaveHandler().getWorldFolder().toPath().resolve("scenario.txt");
            if (Files.exists(saved)) {
                restarted(Files.readString(saved).split(" "));
            } else {
                play(saved);
            }
        } catch (Throwable e) {
            failures++;
            LOGGER.error("SCENARIO failed", e);
        }
        LOGGER.info("SCENARIO finished with {} failures", failures);
        Site.failProcessAtExit(failures);
        server.stopRunning();
    }

    private void play(Path saved) throws Exception {
        // The server has no language files of its own
        check(Augment.DETECTOR.toString().equals("Detector"), "The server calls it " + Augment.DETECTOR);
        LOGGER.info("SCENARIO waiting for players");
        waitFor("two players", 240, () -> player("Driver") != null && player("Watcher") != null);
        // The stock needs loaded chunks around it
        call(() -> {
            put("Driver", 60, Site.GRASS + 2, -40, 0, 0);
            return null;
        });
        Thread.sleep(8000);
        LocomotiveDiesel loco = call(() -> {
            Config.ConfigBalance.FuelRequired = false;
            Site.setTime(server.getWorld(0), 6000);
            Site site = site("Driver");
            site.track(0, 0, s -> s.length = 600);
            LocomotiveDiesel placed = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 60, 0);
            placed.setTrainBrake(0);
            placed.setIndependentBrake(0);
            placed.setHandBrake(0);
            placed.setReverser(1);
            put("Watcher", 68, Site.GRASS + 5, -18, 0, 10);
            return placed;
        });
        EntityCoupleableRollingStock coach = call(() -> site("Driver").stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/passenger/p70coach1.json", EntityCoupleableRollingStock.class,
                (int) (loco.getPosition().x - loco.getDefinition().getLength(loco.gauge) / 2 - Site.definition("rolling_stock/passenger/p70coach1.json").getLength(loco.gauge) / 2 - 2), 0));
        // Back to the coach, then wait for the driver
        call(() -> {
            loco.setTurnedOn(true);
            loco.setReverser(-1);
            loco.setThrottle(0.3f);
            return null;
        });
        waitFor("coupler", 60, () -> coach.isCoupled(EntityCoupleableRollingStock.CouplerType.FRONT));
        call(() -> {
            loco.setThrottle(0);
            loco.setTrainBrake(1);
            return null;
        });
        Thread.sleep(3000);
        call(() -> {
            loco.setTrainBrake(0);
            loco.setReverser(1);
            loco.setTurnedOn(false);
            put("Driver", loco.getPosition().x, Site.GRASS + 2, -3.5, 0, 0);
            return null;
        });
        double start = loco.getPosition().x;
        waitFor("driver in the cab", 60, () -> loco.getPassengerCount() == 1);
        for (int i = 0; i < 8; i++) {
            Thread.sleep(500);
            LOGGER.info("SCENARIO locomotive on: {}, throttle {}, reverser {}, brakes {} {} {}, emergency {}, at {}", loco.isTurnedOn(), loco.getThrottle(), loco.getReverser(),
                    loco.getBrakePressure(), loco.getIndependentBrake(), loco.getHandBrake(), loco.getEmergency(), loco.getPosition().x);
        }
        waitFor("movement", 60, () -> loco.getPosition().x - start > 10);
        LOGGER.info("SCENARIO driven from {} to {}", start, loco.getPosition().x);
        call(() -> {
            site("Watcher").track(40, 12, s -> s.length = 20);
            put("Watcher", coach.getPosition().x, coach.getPosition().y + 1, coach.getPosition().z, 0, 10);
            return null;
        });
        call(() -> {
            player("Watcher").abilities.flying = false;
            player("Watcher").sendAbilitiesUpdate();
            player("Watcher").startRiding(coach.internal, true);
            return null;
        });
        waitFor("players leave", 180, () -> server.getCurrentPlayerCount() == 0);
        // The seat goes away some ticks later
        waitFor("empty seats", 10, () -> loco.getPassengerCount() == 0);
        call(() -> {
            check(loco.internal.isAlive() && loco.getPassengerCount() == 0, "Locomotive is gone or still has a passenger at " + loco.getPosition() + ": " + loco.getPassengerCount());
            loco.setThrottle(0);
            loco.setTrainBrake(1);
            Site.forceLoaded(server.getWorld(0), loco.getBlockPosition().internal().getX());
            return null;
        });
        Thread.sleep(8000);
        Files.writeString(saved, call(() -> loco.getUUID() + " " + loco.getPosition().x + " " + loco.getCurrentSpeed().metric()));
    }

    private void restarted(String[] saved) throws Exception {
        call(() -> Site.forceLoaded(server.getWorld(0), (int) Double.parseDouble(saved[1])));
        waitFor("saved locomotive", 30, () -> find(saved[0]) != null);
        LocomotiveDiesel loco = call(() -> find(saved[0]));
        double moved = Math.abs(loco.getPosition().x - Double.parseDouble(saved[1]));
        double speed = Math.abs(loco.getCurrentSpeed().metric());
        double before = Math.abs(Double.parseDouble(saved[2]));
        LOGGER.info("SCENARIO after restart at {}, moved {}, {} km/h, before {} km/h", loco.getPosition().x, moved, speed, before);
        // It still rolls and the level is saved some ticks after the position has been read
        double tick = Math.max(speed, before) / 3.6 / 20;
        check(moved <= 4 * tick + 0.05, "Moved " + moved + " with " + tick + " per tick");
        check(Math.abs(speed - before) < 2, "Was " + before + " km/h fast, now " + speed);
    }

    private LocomotiveDiesel find(String id) {
        return World.get(server.getWorld(0)).getEntity(UUID.fromString(id), LocomotiveDiesel.class);
    }

    private ServerPlayerEntity player(String name) {
        return server.getPlayerManager().getPlayer(name);
    }

    /** Grass of the flat world */
    private Site site(String name) {
        return new Site(server.getWorld(0), new BlockPos(0, Site.GRASS, 0), player(name));
    }

    private void put(String name, double x, double y, double z, float yaw, float pitch) {
        ServerPlayerEntity player = player(name);
        player.method_3170(GameMode.CREATIVE);
        player.abilities.flying = true;
        player.sendAbilitiesUpdate();
        player.inventory.clear();
        player.networkHandler.requestTeleport(x, y, z, yaw, pitch);
    }

    private <T> T call(Supplier<T> action) {
        return com.google.common.util.concurrent.Futures.getUnchecked(server.method_10815(action::get));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private void waitFor(String what, int seconds, Supplier<Boolean> condition) throws InterruptedException {
        long end = System.currentTimeMillis() + seconds * 1000L;
        while (!call(condition)) {
            check(System.currentTimeMillis() < end, "Timeout: " + what);
            Thread.sleep(100);
        }
    }
}
