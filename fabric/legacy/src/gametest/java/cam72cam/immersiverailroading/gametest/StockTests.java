package cam72cam.immersiverailroading.gametest;

import net.minecraft.entity.EntityType;
import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.model.part.Door;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.mod.math.Vec3d;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.List;

/** Placing, driving, coupling and saving of rolling stock */
public class StockTests implements FabricGameTest {
    static final String DIESEL = "rolling_stock/locomotives/ge_b40_8.json";
    static final String BOXCAR = "rolling_stock/freight/boxcar_x26.json";

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void allStockCanBePlaced(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        for (EntityRollingStockDefinition definition : DefinitionManager.getDefinitions()) {
            EntityRollingStock stock = site.stock(IRItems.ITEM_ROLLING_STOCK, definition.defID, EntityRollingStock.class, 45, 0);
            Site.check(stock.getDefinition() == definition, "Wrong definition of " + definition.defID);
            stock.internal.remove();
        }
        helper.succeed();
    }

    /** Walks around in everything, no matter what the model looks like */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void passengersStayInside(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        for (EntityRollingStockDefinition definition : DefinitionManager.getDefinitions()) {
            EntityRollingStock stock = site.stock(IRItems.ITEM_ROLLING_STOCK, definition.defID, EntityRollingStock.class, 45, 0);
            double length = definition.getLength(stock.gauge);
            java.util.Random random = new java.util.Random(0);
            Vec3d place = definition.getStandingPlace(stock.gauge, Vec3d.ZERO);
            double angle = 0;
            for (int i = 0; i < 400; i++) {
                if (i % 20 == 0) {
                    angle = random.nextDouble() * Math.PI * 2;
                }
                Vec3d next = definition.walk(stock, stock.gauge, place, new Vec3d(Math.sin(angle) * 0.4, 0, Math.cos(angle) * 0.4));
                String where = definition.defID + " from " + place + " to " + next;
                Site.check(Math.hypot(next.x - place.x, next.z - place.z) < 0.6 && Math.abs(next.y - place.y) < 2.5, "Jumped in " + where);
                Site.check(Math.abs(next.x) < 3 && Math.abs(next.z) < length && next.y > -1 && next.y < 6, "Left " + where);
                place = next;
            }
            stock.internal.remove();
        }
        helper.succeed();
    }

    /** With all doors open, nobody gets stuck between the two ends of a coach, and a closed door stops people */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void openDoorsAreFree(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        int checked = 0;
        for (EntityRollingStockDefinition definition : DefinitionManager.getDefinitions()) {
            EntityRollingStock stock = site.stock(IRItems.ITEM_ROLLING_STOCK, definition.defID, EntityRollingStock.class, 45, 0);
            List<? extends Door<?>> doors = definition.getModel().getDoors();
            boolean connected = doors.stream().anyMatch(d -> d.type == Door.Types.CONNECTING);
            if (connected) {
                checked++;
            }
            for (boolean open : connected ? new boolean[]{true, false} : new boolean[]{true}) {
                for (Door<?> door : doors) {
                    stock.setControlPosition(door, open ? 1 : 0);
                }
                for (int direction : new int[]{1, -1}) {
                    Vec3d place = definition.getStandingPlace(stock.gauge, Vec3d.ZERO);
                    for (int i = 0; i < 400; i++) {
                        place = definition.walk(stock, stock.gauge, place, new Vec3d(0, 0, 0.2 * direction));
                    }
                    boolean atEnd = direction > 0 ? definition.isAtFront(stock.gauge, place) : definition.isAtRear(stock.gauge, place);
                    if (open && connected) {
                        Site.check(atEnd, "Stuck in " + definition.defID + " at " + place);
                    }
                }
            }
            stock.internal.remove();
        }
        Site.check(checked > 0, "No vehicle has doors to the next one");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void dieselDrives(GameTestHelper helper) {
        Site site = new Site(helper, 220, 5);
        site.track(0, 0, s -> s.length = 200);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, DIESEL, LocomotiveDiesel.class, 30, 0);
        Vec3d start = loco.getPosition();
        drive(helper, loco, 1);
        helper.succeedWhen(() -> {
            double distance = loco.getPosition().x - start.x;
            Site.check(Math.abs(distance) > 5, "Moved " + distance + " m, " + loco.getCurrentSpeed().metric() + " km/h, running " + loco.isRunning());
            Site.check(Math.abs(loco.getPosition().z - start.z) < 0.1, "Left the track");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void staysWhereItIs(GameTestHelper helper) {
        List<EntityCoupleableRollingStock> cars = new ArrayList<>();
        List<Vec3d> positions = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Site site = new Site(helper, 80, 5);
            site.track(0, 0, s -> s.length = 60);
            // Close to each other, but not touching
            for (int x : new int[]{20, 35}) {
                EntityCoupleableRollingStock car = site.stock(IRItems.ITEM_ROLLING_STOCK, BOXCAR, EntityCoupleableRollingStock.class, x, 0);
                cars.add(car);
                positions.add(car.getPosition());
            }
        }
        helper.runAfterDelay(100, () -> {
            for (int i = 0; i < cars.size(); i++) {
                double distance = cars.get(i).getPosition().distanceTo(positions.get(i));
                Site.check(distance < 0.01, "Car " + i + " moved by " + distance + ", " + couplers(cars.get(i)));
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void locomotiveCouplesToCar(GameTestHelper helper) {
        List<LocomotiveDiesel> locos = new ArrayList<>();
        List<EntityCoupleableRollingStock> cars = new ArrayList<>();
        List<Vec3d> starts = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            Site site = new Site(helper, 130, 5);
            site.track(0, 0, s -> s.length = 110);
            LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, DIESEL, LocomotiveDiesel.class, 10, 0);
            int next = 10 + (int) Math.ceil(loco.getDefinition().getLength(loco.gauge)) + 3;
            EntityCoupleableRollingStock car = site.stock(IRItems.ITEM_ROLLING_STOCK, BOXCAR, EntityCoupleableRollingStock.class, next, 0);
            locos.add(loco);
            cars.add(car);
            starts.add(car.getPosition());
            drive(helper, loco, 0.4f);
        }
        helper.runAfterDelay(200, () -> {
            for (int i = 0; i < locos.size(); i++) {
                LocomotiveDiesel loco = locos.get(i);
                EntityCoupleableRollingStock car = cars.get(i);
                Site.check(loco.isCoupled(CouplerType.FRONT) && car.isCoupled(CouplerType.BACK), "Not coupled #" + i + ", loco " + couplers(loco) + ", car " + couplers(car));
                Site.check(loco.getTrain().size() == 2, "Train of " + loco.getTrain().size());
                Site.check(car.getPosition().x - starts.get(i).x > 3, "Car is not pushed");
            }
            helper.succeed();
        });
    }

    static void drive(GameTestHelper helper, LocomotiveDiesel loco, float throttle) {
        // There is no fuel without other mods
        Config.ConfigBalance.FuelRequired = false;
        helper.runAfterDelay(20, () -> {
            loco.setTurnedOn(true);
            loco.setTrainBrake(0);
            loco.setIndependentBrake(0);
            loco.setHandBrake(0);
            loco.setReverser(1);
            loco.setThrottle(throttle);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void survivesSaving(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, DIESEL, LocomotiveDiesel.class, 25, 0);
        loco.setTurnedOn(true);
        loco.setReverser(-1);

        LocomotiveDiesel again = reload(helper, site, loco, LocomotiveDiesel.class);
        Site.check(again != loco && again.isTurnedOn() && again.getReverser() == -1, "State is lost, on: " + again.isTurnedOn() + ", reverser: " + again.getReverser());
        Site.check(again.getDefinition() == loco.getDefinition(), "Definition is lost");
        helper.succeed();
    }

    /** Like unloading and loading its chunk */
    static <T extends EntityRollingStock> T reload(GameTestHelper helper, Site site, T stock, Class<T> type) {
        NbtCompound data = new NbtCompound();
        Site.check(stock.internal.saveToNbt(data), "Not saved");
        stock.internal.remove();
        site.level.method_3700(stock.internal);
        Entity loaded = EntityType.createInstanceFromNbt(data, site.level);
        Site.check(loaded != null && site.level.spawnEntity(loaded), "Not loaded");
        T again = site.world.getEntity(loaded.getUuid(), type);
        Site.check(again != null && again != stock, "Not known to the world");
        return again;
    }

    private static String couplers(EntityCoupleableRollingStock stock) {
        return stock.getCouplerPosition(CouplerType.BACK).x + " to " + stock.getCouplerPosition(CouplerType.FRONT).x + " yaw " + stock.getRotationYaw() + " length " + stock.getDefinition().getLength(stock.gauge);
    }
}
