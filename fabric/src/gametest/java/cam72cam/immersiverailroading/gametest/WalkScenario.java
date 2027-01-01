package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.entity.physics.chrono.ChronoState;
import cam72cam.immersiverailroading.library.TrackDirection;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.render.GlobalRender;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Walks through a train and measures in every frame where the player is drawn relative to the vehicle.
 * Anything but a smooth path is what players see as being set back.
 */
class WalkScenario {
    private static final Logger LOGGER = LogManager.getLogger("WalkScenario");
    private static final String COACH = "rolling_stock/passenger/p70coach1.json";
    /** More than this between two frames is a jump, sprinting is 0.4 m per tick */
    private static final double JUMP = 0.45;

    private final ClientScenario game;
    private final Minecraft mc = Minecraft.getInstance();
    private final EntityRollingStock[] stock;
    /** Only used by the render thread */
    private final List<Frame> frames = new ArrayList<>();
    private boolean recording;

    /** What one frame shows */
    private static class Frame {
        long time;
        UUID vehicle;
        /** Player relative to the vehicle, Z is its front */
        Vec3d local;
        /** Of the vehicle in the world */
        double x;
        float yaw;
        /** Where the player looks to */
        float look;
        /** What time it is for the stock on the client, in ticks */
        double clock;
    }

    WalkScenario(ClientScenario game, EntityRollingStock[] stock) {
        this.game = game;
        this.stock = stock;
        GlobalRender.registerRender((state, partialTicks) -> {
            if (recording && mc.player != null) {
                record(partialTicks);
            }
        });
    }

    private void record(float partial) {
        cam72cam.mod.entity.Entity riding = new Player(mc.player).getRiding();
        if (riding == null || !(riding.internal instanceof ModdedEntity)) {
            return;
        }
        Entity vehicle = riding.internal;
        Vec3d at = between(partial, vehicle.xOld, vehicle.yOld, vehicle.zOld, riding.getPosition());
        Vec3d player = between(partial, mc.player.xo, mc.player.yo, mc.player.zo, new Player(mc.player).getPosition());
        Frame frame = new Frame();
        frame.time = System.nanoTime();
        frame.vehicle = riding.getUUID();
        frame.local = player.subtract(at).rotateYaw(riding.getRotationYaw(partial));
        frame.x = at.x;
        frame.yaw = riding.getRotationYaw(partial);
        frame.look = new Player(mc.player).getRotationYawHead();
        frame.clock = ChronoState.getState(riding.getWorld()) == null ? 0 : ChronoState.getState(riding.getWorld()).getTickID();
        frames.add(frame);
    }

    private static Vec3d between(float partial, double x, double y, double z, Vec3d to) {
        Vec3d from = new Vec3d(x, y, z);
        return from.add(to.subtract(from).scale(partial));
    }

    private List<Frame> record(int millis) throws InterruptedException {
        game.client(() -> {
            frames.clear();
            return recording = true;
        });
        ClientScenario.sleep(millis);
        return game.client(() -> {
            recording = false;
            return new ArrayList<>(frames);
        });
    }

    /** Largest distance between two frames of the player in the vehicle, and how far the vehicle itself goes back */
    private double[] report(String name, List<Frame> frames) {
        ClientScenario.check(frames.size() > 10, "Only " + frames.size() + " frames");
        dump(name, frames);
        double jump = 0;
        double spread = 0;
        double back = 0;
        double step = 0;
        double driven = 0;
        int jumps = 0;
        long changed = Long.MIN_VALUE;
        double direction = Math.signum(frames.get(frames.size() - 1).x - frames.get(0).x);
        double furthest = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < frames.size(); i++) {
            Frame frame = frames.get(i);
            furthest = Math.max(furthest, frame.x * direction);
            back = Math.max(back, furthest - frame.x * direction);
            spread = Math.max(spread, frame.local.distanceTo(frames.get(0).local));
            if (i > 0 && !frame.vehicle.equals(frames.get(i - 1).vehicle)) {
                changed = frame.time;
            }
            // Between two cars is a gap without a floor, the player gets over it within two ticks
            if (i > 0 && (changed == Long.MIN_VALUE || frame.time - changed > 120_000_000)) {
                double moved = frame.local.distanceTo(frames.get(i - 1).local);
                jump = Math.max(jump, moved);
                // A slow frame shows more of a walk at once
                jumps += moved > JUMP + 4.5 * (frame.time - frames.get(i - 1).time) / 1e9 ? 1 : 0;
                step = Math.max(step, Math.abs(frame.x - frames.get(i - 1).x));
                driven += Math.abs(frame.x - frames.get(i - 1).x);
            }
        }
        LOGGER.info(String.format(Locale.ROOT, "SCENARIO WALK %s: %d frames, player %s to %s, largest jump %.3f m, %d jumps, spread %.3f m, vehicle drove %.1f m, largest step %.3f m, back %.3f m",
                name, frames.size(), text(frames.get(0).local), text(frames.get(frames.size() - 1).local), jump, jumps, spread,
                Math.abs(frames.get(frames.size() - 1).x - frames.get(0).x), step, back));
        double speed = driven / Math.max(0.001, (frames.get(frames.size() - 1).time - frames.get(0).time) / 1e9);
        return new double[]{jump, spread, back, jumps, speed};
    }

    /** For a closer look at what was measured */
    private void dump(String name, List<Frame> frames) {
        StringBuilder out = new StringBuilder("ms,vehicle_x,yaw,clock,right,up,front,look\n");
        for (Frame frame : frames) {
            out.append(String.format(Locale.ROOT, "%.2f,%.4f,%.4f,%.3f,%.4f,%.4f,%.4f,%.1f\n", (frame.time - frames.get(0).time) / 1e6, frame.x, frame.yaw, frame.clock, frame.local.x, frame.local.y, frame.local.z, frame.look));
        }
        try {
            java.nio.file.Files.writeString(mc.gameDirectory.toPath().resolve("walk " + name + ".csv"), out);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private static String text(Vec3d pos) {
        return String.format(Locale.ROOT, "(%.2f %.2f %.2f)", pos.x, pos.y, pos.z);
    }

    private void forward(boolean down) {
        game.client(() -> {
            ClientScenario.press(mc.options.keyUp, down);
            return null;
        });
    }

    private void turn(float yaw) {
        game.client(() -> {
            // The real mouse would turn the player as well
            mc.mouseHandler.releaseMouse();
            mc.player./*? if >=1.17 {*/setYRot(yaw)/*?} else {*//*yRot = yaw*//*?}*/;
            mc.player.setYHeadRot(yaw);
            return null;
        });
        // The server hears about it with the next tick
        sleep(200);
    }

    private static void sleep(int millis) {
        try {
            ClientScenario.sleep(millis);
        } catch (InterruptedException e) {
            throw new IllegalStateException(e);
        }
    }

    private Vec3d local() throws InterruptedException {
        List<Frame> frames = record(300);
        ClientScenario.check(!frames.isEmpty(), "Not riding");
        return frames.get(frames.size() - 1).local;
    }

    private UUID riding() {
        return game.client(() -> {
            cam72cam.mod.entity.Entity riding = new Player(mc.player).getRiding();
            return riding == null ? null : riding.getUUID();
        });
    }

    /** Backwards with a throttle below zero */
    private void drive(int index, float throttle, float brake) {
        game.server(site -> {
            LocomotiveDiesel loco = (LocomotiveDiesel) stock[index];
            loco.setTurnedOn(true);
            loco.setReverser(throttle < 0 ? -1 : 1);
            loco.setHandBrake(0);
            loco.setIndependentBrake(0);
            loco.setTrainBrake(brake);
            loco.setThrottle(Math.abs(throttle));
            return null;
        });
    }

    /** Close to one end of a coach, so that the middle of the vehicle is somewhere else */
    private void board(int index, double along) throws Exception {
        game.server(site -> {
            site.player.stopRiding();
            return null;
        });
        // The client puts itself next to the vehicle
        sleep(500);
        Vec3d middle = game.server(site -> stock[index].getPosition());
        game.look(middle.x + along - 0.5, 1, middle.z - 0.5, Site.EAST, 0);
        game.server(site -> {
            site.player.startRiding(stock[index].internal, true/*? if >=1.21.11 {*//*, true*//*?}*/);
            return null;
        });
        game.waitFor("riding", 10, () -> mc.player.getVehicle() != null);
        sleep(1000);
    }

    /** Second player of a server, walks through the coach while the first one drives */
    void guest() throws Exception {
        game.waitFor("seat in the coach", 120, () -> new Player(mc.player).getRiding() instanceof EntityCoupleableRollingStock);
        sleep(1000);
        for (float yaw : new float[]{Site.EAST, -Site.EAST}) {
            turn(yaw);
            List<Frame> standing = record(4000);
            forward(true);
            List<Frame> walked = record(1500);
            forward(false);
            double[] stood = report("passenger stands", standing);
            double[] result = report("passenger walks", walked);
            ClientScenario.check(stood[0] < 0.1 && stood[2] < 0.1, "Jumps of " + stood[0] + ", back by " + stood[2]);
            ClientScenario.check(result[3] == 0, "Jumps of " + result[0]);
            ClientScenario.check(result[1] > 3, "Only walked " + result[1]);
        }
        game.shot("passenger_walks");
    }

    void run() throws Exception {
        // The world may have started somewhere else
        game.look(60, 3, -4, Site.EAST, 0);
        sleep(2000);
        game.server(site -> {
            Site.setTime(site.level, 6000);
            Config.ConfigBalance.FuelRequired = false;
            site.track(0, 0, s -> s.length = 800);
            stock[0] = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 30, 0);
            double end = stock[0].getPosition().x + stock[0].getDefinition().getLength(stock[0].gauge) / 2;
            for (int i = 1; i <= 2; i++) {
                double length = Site.definition(COACH).getLength(stock[0].gauge);
                stock[i] = site.stock(IRItems.ITEM_ROLLING_STOCK, COACH, EntityCoupleableRollingStock.class, (int) Math.ceil(end + length / 2 + 1), 0);
                end = stock[i].getPosition().x + length / 2;
            }
            return null;
        });
        // Pushes them together
        drive(0, 0.3f, 0);
        game.step("coupling", () -> {
            game.waitFor("couplers", 40, () -> game.server(site -> ((EntityCoupleableRollingStock) stock[1]).isCoupled(CouplerType.FRONT)
                    && ((EntityCoupleableRollingStock) stock[1]).isCoupled(CouplerType.BACK)));
        });
        drive(0, 0, 1);
        sleep(6000);

        game.step("walk while standing", () -> {
            board(1, -7);
            turn(Site.EAST);
            Vec3d start = local();
            forward(true);
            List<Frame> walked = record(1500);
            forward(false);
            double[] result = report("standing", walked);
            double distance = local().distanceTo(start);
            LOGGER.info("SCENARIO walked {} m", distance);
            game.shot("walk_standing");
            ClientScenario.check(distance > 4 && distance < 9, "Walked " + distance + " m");
            ClientScenario.check(result[3] == 0, "Jumps of " + result[0]);
        });

        game.step("stand while driving", () -> {
            board(1, -7);
            drive(0, 1, 0);
            double[] starting = report("accelerating", record(8000));
            double[] fast = report("constant", record(8000));
            game.shot("walk_driving");
            for (double[] result : new double[][]{starting, fast}) {
                ClientScenario.check(result[1] < 0.05, "Moved in the car by " + result[1]);
                ClientScenario.check(result[2] < 0.01, "Vehicle went back by " + result[2]);
            }
        });

        game.step("walk while driving", () -> {
            turn(Site.EAST);
            Vec3d start = local();
            forward(true);
            List<Frame> walked = record(1500);
            forward(false);
            double[] result = report("walking at speed", walked);
            double distance = local().distanceTo(start);
            LOGGER.info("SCENARIO walked {} m", distance);
            ClientScenario.check(distance > 4 && distance < 9, "Walked " + distance + " m");
            ClientScenario.check(result[3] == 0, "Jumps of " + result[0]);
        });

        game.step("lag of the server", () -> {
            mc.getSingleplayerServer().execute(() -> {
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
            double[] result = report("lag", record(8000));
            ClientScenario.check(result[1] < 0.05, "Moved in the car by " + result[1]);
            ClientScenario.check(result[2] < 0.05, "Vehicle went back by " + result[2]);
        });

        game.step("braking", () -> {
            drive(0, 0, 1);
            double[] result = report("braking", record(6000));
            ClientScenario.check(result[1] < 0.05, "Moved in the car by " + result[1]);
            ClientScenario.check(result[2] < 0.05, "Vehicle went back by " + result[2]);
        });

        game.step("walls", () -> {
            board(1, 0);
            for (float yaw : new float[]{0, 180}) {
                turn(yaw);
                forward(true);
                sleep(1500);
                forward(false);
                Vec3d end = local();
                LOGGER.info("SCENARIO in front of the wall at {}", text(end));
                // The coach is 3 m wide
                ClientScenario.check(Math.abs(end.x) < 1.4, "Walked through the wall");
            }
        });

        game.step("closed doors", () -> {
            board(1, 6);
            UUID before = riding();
            turn(Site.EAST);
            forward(true);
            sleep(4000);
            forward(false);
            LOGGER.info("SCENARIO in front of the door at {}", text(local()));
            ClientScenario.check(before.equals(riding()), "Went through a closed door");
        });

        game.step("next car", () -> {
            board(1, 6);
            // All doors on the way
            game.server(site -> {
                for (int i = 1; i <= 2; i++) {
                    for (var door : stock[i].getDefinition().getModel().getDoors()) {
                        stock[i].setControlPosition(door, 1);
                    }
                }
                return null;
            });
            sleep(500);
            UUID before = riding();
            turn(Site.EAST);
            forward(true);
            double[] result = report("next car", record(5000));
            forward(false);
            game.shot("walk_next_car");
            UUID after = riding();
            ClientScenario.check(after != null && !after.equals(before), "Still in the same car at " + text(local()));
            ClientScenario.check(after.equals(stock[2].getUUID()), "In the wrong car");
            ClientScenario.check(result[3] == 0, "Jumps of " + result[0]);
        });

        game.step("through the moving train", () -> {
            board(1, 6);
            // The end of the track is not far ahead
            drive(0, -0.7f, 0);
            sleep(14000);
            turn(Site.EAST);
            forward(true);
            double[] there = report("next car while driving", record(5000));
            forward(false);
            ClientScenario.check(stock[2].getUUID().equals(riding()), "Not in the next car, at " + text(local()));
            sleep(1000);
            turn(-Site.EAST);
            forward(true);
            double[] back = report("back again while driving", record(8000));
            forward(false);
            ClientScenario.check(stock[1].getUUID().equals(riding()), "Not back in the first car, at " + text(local()));
            ClientScenario.check(there[4] > 2, "The train only drove " + there[4] + " m/s");
            ClientScenario.check(there[3] + back[3] == 0, "Jumps of " + there[0] + ", " + back[0]);
            drive(0, 0, 1);
            sleep(15000);
        });

        game.step("get off", () -> {
            game.server(site -> {
                site.player.stopRiding();
                return null;
            });
            game.waitFor("not riding", 10, () -> mc.player.getVehicle() == null);
            sleep(500);
            double side = game.client(() -> Math.abs(new Player(mc.player).getPosition().z - 0.5));
            ClientScenario.check(side > 1.5 && side < 5, "Next to the track by " + side);
        });

        game.step("hill and curve", this::hill);
    }

    /** The locomotive pulls a coach up a slope and around a wide curve */
    void hill() throws Exception {
        game.server(site -> {
            Site.setTime(site.level, 6000);
            Config.ConfigBalance.FuelRequired = false;
            return null;
        });
        game.look(40, 3, -56, Site.EAST, 0);
        sleep(2000);
        game.server(site -> {
            site.track(-10, -60, s -> s.length = 70);
            site.track(60, -60, s -> {
                s.type = TrackItems.SLOPE;
                s.length = 40;
                s.railBedFill = new ItemStack(net.minecraft.world.item.Items.DIRT.getDefaultInstance());
            });
            return null;
        });
        game.look(120, 5, -90, Site.EAST, 0);
        sleep(3000);
        game.server(site -> {
            for (int x = 90; x <= 175; x++) {
                for (int z = -135; z <= -54; z++) {
                    if (site.rail(x, 1, z) == null) {
                        site.level.setBlock(site.ground.offset(x, 1, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 2);
                    }
                }
            }
            new Site(site.level, site.ground.above(), site.player).track(100, -60, s -> {
                s.type = TrackItems.TURN;
                s.length = 70;
                s.degrees = 90;
                // To the north, seen from the east
                s.direction = TrackDirection.RIGHT;
            });
            return null;
        });
        game.look(30, 3, -56, Site.EAST, 0);
        sleep(2000);
        game.server(site -> {
            stock[4] = site.stock(IRItems.ITEM_ROLLING_STOCK, COACH, EntityCoupleableRollingStock.class, 30, -60);
            double length = stock[4].getDefinition().getLength(stock[4].gauge) / 2 + Site.definition(StockTests.DIESEL).getLength(stock[4].gauge) / 2;
            stock[3] = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, (int) Math.ceil(stock[4].getPosition().x + length + 1), -60);
            return null;
        });
        // Back against the coach first
        drive(3, 0.3f, 0);
        game.server(site -> {
            ((LocomotiveDiesel) stock[3]).setReverser(-1);
            return null;
        });
        try {
            game.waitFor("coupler", 30, () -> game.server(site -> ((EntityCoupleableRollingStock) stock[4]).isCoupled(CouplerType.FRONT)));
        } finally {
            LOGGER.info("SCENARIO locomotive at {}, coach at {}", game.server(site -> text(stock[3].getPosition())), game.server(site -> text(stock[4].getPosition())));
        }
        drive(3, 0, 1);
        board(4, 7);
        drive(3, 1, 0);
        double[] driven = report("hill and curve", record(14000));
        game.shot("walk_curve");
        float yaw = game.client(() -> new Player(mc.player).getRiding().getRotationYaw());
        turn(yaw + 180);
        forward(true);
        double[] walked = report("walking in the curve", record(1500));
        forward(false);
        drive(3, 0, 1);
        double[] braking = report("braking in the curve", record(5000));
        Vec3d end = game.server(site -> stock[4].getPosition());
        LOGGER.info("SCENARIO coach came to {} from yaw {} to {}", text(end), yaw, game.server(site -> stock[4].getRotationYaw()));
        ClientScenario.check(end.z < -62, "Has not reached the curve");
        for (double[] result : new double[][]{driven, braking}) {
            ClientScenario.check(result[0] < 0.1, "Jumps of " + result[0]);
            // The end of the car is higher or lower than its middle on the slope
            ClientScenario.check(result[1] < 0.5, "Moved in the car by " + result[1]);
        }
        ClientScenario.check(walked[3] == 0, "Jumps of " + walked[0]);
    }
}
