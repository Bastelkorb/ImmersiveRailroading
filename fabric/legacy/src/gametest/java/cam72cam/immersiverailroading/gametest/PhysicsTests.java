package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.EntityMoveableRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.mod.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Compares how trains drive with what is known about real ones */
public class PhysicsTests implements FabricGameTest {
    /** A locomotive at the front and cars behind it, all of them touching */
    private static LocomotiveDiesel train(Site site, int cars, int x) {
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, x, 0);
        double end = loco.getPosition().x - loco.getDefinition().getLength(loco.gauge) / 2;
        for (int i = 0; i < cars; i++) {
            double length = Site.definition(StockTests.BOXCAR).getLength(loco.gauge);
            EntityCoupleableRollingStock car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityCoupleableRollingStock.class, (int) Math.floor(end - length / 2 - 0.5), 0);
            end = car.getPosition().x - length / 2;
        }
        return loco;
    }

    private static void control(LocomotiveDiesel loco, float reverser, float throttle, float brake) {
        Config.ConfigBalance.FuelRequired = false;
        loco.setTurnedOn(true);
        loco.setHandBrake(0);
        loco.setIndependentBrake(0);
        loco.setReverser(reverser);
        loco.setThrottle(throttle);
        loco.setTrainBrake(brake);
    }

    private static double speed(EntityMoveableRollingStock stock) {
        return Math.abs(stock.getCurrentSpeed().metric());
    }

    /** Full throttle, then full brake. The train has to stop, stay there, and a heavy one is slower */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1500)
    public void brakesStopTrains(GameTestHelper helper) {
        int[] cars = {0, 6};
        List<LocomotiveDiesel> locos = new ArrayList<>();
        double[] reached = new double[2];
        double[] braked = new double[2];
        double[] stopped = new double[2];
        for (int count : cars) {
            Site site = new Site(helper, 720, 5);
            site.track(0, 0, s -> s.length = 700);
            LocomotiveDiesel loco = train(site, count, 130);
            locos.add(loco);
            // Back into the cars, so that all of them are coupled
            helper.runAfterDelay(20, () -> control(loco, -1, 0.3f, 0));
            helper.runAfterDelay(160, () -> control(loco, 0, 0, 1));
            helper.runAfterDelay(300, () -> control(loco, 1, 1, 0));
        }
        helper.runAfterDelay(290, () -> {
            for (int i = 0; i < 2; i++) {
                Site.check(locos.get(i).getTrain().size() == cars[i] + 1, "Train of " + locos.get(i).getTrain().size() + " instead of " + (cars[i] + 1));
            }
        });
        helper.runAfterDelay(500, () -> {
            for (int i = 0; i < 2; i++) {
                reached[i] = speed(locos.get(i));
                braked[i] = locos.get(i).getPosition().x;
                control(locos.get(i), 1, 0, 1);
            }
        });
        helper.runAfterDelay(1200, () -> {
            for (int i = 0; i < 2; i++) {
                stopped[i] = locos.get(i).getPosition().x;
            }
        });
        helper.runAfterDelay(1300, () -> {
            String result = "Alone: " + reached[0] + " km/h, stops in " + (stopped[0] - braked[0]) + " m. With cars: " + reached[1] + " km/h, stops in " + (stopped[1] - braked[1]) + " m";
            org.apache.logging.log4j.LogManager.getLogger("PhysicsTests").info(result);
            for (int i = 0; i < 2; i++) {
                Site.check(speed(locos.get(i)) < 0.01 && Math.abs(locos.get(i).getPosition().x - stopped[i]) < 0.01, "Still moves. " + result);
                // The cylinders need 16 s to fill, so this is less than what the brakes are able to do
                double deceleration = Math.pow(reached[i] / 3.6, 2) / 2 / (stopped[i] - braked[i]);
                Site.check(deceleration > 0.15 && deceleration < 1.5, deceleration + " m/s^2. " + result);
            }
            Site.check(reached[1] > 3 && reached[0] > reached[1], result);
            helper.succeed();
        });
    }

    /** Without brakes cars roll down, with them they stay */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
    public void carsRollDown(GameTestHelper helper) {
        List<EntityCoupleableRollingStock> stock = new ArrayList<>();
        List<Double> starts = new ArrayList<>();
        for (boolean brake : new boolean[]{false, true}) {
            Site site = new Site(helper, 130, 5);
            site.track(0, 0, s -> s.length = 60);
            site.track(60, 0, s -> {
                s.type = TrackItems.SLOPE;
                s.length = 30;
                s.railBedFill = new ItemStack(new net.minecraft.item.ItemStack(net.minecraft.block.Blocks.DIRT));
            });
            EntityCoupleableRollingStock car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityCoupleableRollingStock.class, 74, 0);
            stock.add(car);
            starts.add(car.getPosition().x);
            car.setHandBrake(brake ? 1 : 0);
            car.setIndependentBrake(brake ? 1 : 0);
        }
        double[] before = new double[1];
        helper.runAfterDelay(350, () -> before[0] = stock.get(1).getPosition().x);
        helper.runAfterDelay(400, () -> {
            double free = stock.get(0).getPosition().x - starts.get(0);
            double held = stock.get(1).getPosition().x - starts.get(1);
            org.apache.logging.log4j.LogManager.getLogger("PhysicsTests").info("Without brake {} m, with brake {} m", free, held);
            Site.check(free < -2, "Does not roll down: " + free);
            // May roll a little until the brake cylinders are full
            Site.check(Math.abs(held) < 2.5 && before[0] == stock.get(1).getPosition().x, "The brake does not hold: " + held);
            helper.succeed();
        });
    }
}
