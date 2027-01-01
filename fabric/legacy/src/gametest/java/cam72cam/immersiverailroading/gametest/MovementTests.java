package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType;
import cam72cam.immersiverailroading.entity.EntityMoveableRollingStock;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.FreightTank;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.items.ItemRailAugment;
import cam72cam.immersiverailroading.library.Augment;
import cam72cam.immersiverailroading.library.Gauge;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.immersiverailroading.tile.TileRail;
import cam72cam.immersiverailroading.tile.TileRailBase;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.fluid.FluidStack;
import cam72cam.mod.fluid.ITank;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.TransferContext;
import cam72cam.mod.util.Facing;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import net.minecraft.util.math.BlockPos;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;

import java.util.ArrayList;
import java.util.List;

/** Hills, crashes, moving and switched track, loading */
public class MovementTests implements FabricGameTest {
    private static final String TANK = "rolling_stock/tank/tank_us2.json";

    private static LocomotiveDiesel diesel(Site site, int x, int z) {
        return site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, x, z);
    }

    private static EntityCoupleableRollingStock boxcar(Site site, int x, int z) {
        return site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityCoupleableRollingStock.class, x, z);
    }

    /** Position along the track, as the numbers that the track was made with */
    private static double at(Site site, EntityCoupleableRollingStock stock) {
        return stock.getPosition().x - site.ground.getX();
    }

    private static double speed(EntityMoveableRollingStock stock) {
        return Math.abs(stock.getCurrentSpeed().metric());
    }

    private static void stop(LocomotiveDiesel loco) {
        loco.setThrottle(0);
        loco.setTrainBrake(1);
        loco.setIndependentBrake(1);
    }

    /** The area of a test may need some time until it is loaded, and engines do nothing in their first ticks */
    static void whenTicking(GameTestHelper helper, EntityRollingStock stock, Runnable action) {
        boolean[] done = new boolean[1];
        helper.onEachTick(() -> {
            if (!done[0] && stock.getTickCount() >= 5) {
                done[0] = true;
                action.run();
            }
        });
    }

    /** Places the stock with its center here, as close as this is possible */
    static <T extends EntityCoupleableRollingStock> T centered(Site site, String id, Class<T> type, double center, int z) {
        double offset = Site.definition(id).getCouplerPosition(CouplerType.BACK, Gauge.standard()) - Config.ConfigDebug.couplerRange;
        return site.stock(IRItems.ITEM_ROLLING_STOCK, id, type, (int) Math.floor(center - offset), z);
    }

    /** Overlaps by less than a block, as if it had been pushed against the other one, so that both are coupled */
    static <T extends EntityCoupleableRollingStock> T behind(Site site, EntityCoupleableRollingStock front, String id, Class<T> type) {
        double distance = (front.getDefinition().getLength(front.gauge) + Site.definition(id).getLength(front.gauge)) / 2;
        return centered(site, id, type, at(site, front) - distance + 0.95, 0);
    }

    /** The same locomotive is slower on a hill than on level track, but gets to the top */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900)
    public void locomotiveClimbs(GameTestHelper helper) {
        List<LocomotiveDiesel> locos = new ArrayList<>();
        List<Vec3d> starts = new ArrayList<>();
        for (boolean hill : new boolean[]{true, false}) {
            Site site = new Site(helper, 130, 5);
            site.track(0, 0, s -> s.length = 40);
            site.track(40, 0, s -> {
                s.type = hill ? TrackItems.SLOPE : TrackItems.STRAIGHT;
                s.length = 20;
                s.railBedFill = new ItemStack(new net.minecraft.item.ItemStack(net.minecraft.block.Blocks.DIRT));
            });
            // The end of the hill
            for (int x = 60; x < 125; x++) {
                site.level.setBlockState(site.ground.add(x, 1, 0), hill ? Blocks.STONE.getDefaultState() : Blocks.AIR.getDefaultState());
                for (int z = -2; hill && z <= 2; z++) {
                    site.level.setBlockState(site.ground.add(x, 1, z), Blocks.STONE.getDefaultState());
                }
            }
            if (hill) {
                Site top = new Site(site.level, site.ground.add(0, 1, 0), site.player);
                top.track(60, 0, s -> s.length = 60);
            } else {
                site.track(60, 0, s -> s.length = 60);
            }
            LocomotiveDiesel loco = diesel(site, 25, 0);
            locos.add(loco);
            starts.add(loco.getPosition());
            StockTests.drive(helper, loco, 0.4f);
        }
        double[] fastest = new double[2];
        double[] ticks = {-1, -1};
        // Both start at different times if the chunks of one take longer to load
        int[] time = new int[2];
        helper.onEachTick(() -> {
            for (int i = 0; i < 2; i++) {
                if (locos.get(i).getPosition().x - starts.get(i).x > 1) {
                    time[i]++;
                }
                fastest[i] = Math.max(fastest[i], speed(locos.get(i)));
                if (ticks[i] < 0 && locos.get(i).getPosition().x - starts.get(i).x > 60) {
                    ticks[i] = time[i];
                    stop(locos.get(i));
                }
            }
        });
        helper.succeedWhen(() -> {
            double climbed = locos.get(0).getPosition().y - starts.get(0).y;
            String result = "Hill: " + ticks[0] + " ticks, " + climbed + " m up, at " + (locos.get(0).getPosition().x - starts.get(0).x) + ". Level: " + ticks[1] + " ticks, " + (locos.get(1).getPosition().y - starts.get(1).y) + " m up";
            Site.check(ticks[0] > 0 && ticks[1] > 0, result);
            Site.check(Math.abs(climbed - 1) < 0.05, result);
            Site.check(ticks[0] > ticks[1] + 5, result);
        });
    }

    /** Fifteen cars, all of them move and none of them gets lost */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1500)
    public void longTrainStaysTogether(GameTestHelper helper) {
        Site site = new Site(helper, 480, 5);
        for (int x = 0; x < 480; x += 60) {
            site.track(x, 0, s -> s.length = 60);
        }
        LocomotiveDiesel loco = diesel(site, 290, 0);
        List<EntityCoupleableRollingStock> train = new ArrayList<>();
        train.add(loco);
        for (int i = 0; i < 15; i++) {
            train.add(behind(site, train.get(i), StockTests.BOXCAR, EntityCoupleableRollingStock.class));
        }
        List<Double> before = new ArrayList<>();
        helper.runAfterDelay(100, () -> {
            Site.check(loco.getTrain().size() == 16, "Train of " + loco.getTrain().size());
            train.forEach(car -> {
                car.setHandBrake(0);
                car.setIndependentBrake(0);
                before.add(car.getPosition().x);
            });
            Config.ConfigBalance.FuelRequired = false;
            loco.setTurnedOn(true);
            loco.setTrainBrake(0);
            loco.setReverser(1);
            loco.setThrottle(1);
        });
        double[] moved = new double[1];
        helper.onEachTick(() -> {
            if (before.isEmpty() || loco.getPosition().x - before.get(0) < 100) {
                return;
            }
            // Pulled apart as far as the couplers allow
            Site.check(loco.getTrain().size() == 16, "Only " + loco.getTrain().size() + " are left");
            for (int i = 1; i < train.size(); i++) {
                double distance = train.get(i).getPosition().x - before.get(i);
                Site.check(distance > 80, "Car " + i + " has only moved " + distance);
                double gap = train.get(i - 1).getPosition().x - train.get(i).getPosition().x
                        - (train.get(i - 1).getDefinition().getLength(loco.gauge) + train.get(i).getDefinition().getLength(loco.gauge)) / 2;
                Site.check(Math.abs(gap) < 1, "Gap of " + gap + " in front of car " + i);
            }
            moved[0] = loco.getPosition().x;
        });
        helper.succeedWhen(() -> Site.check(moved[0] > 0, "Only at " + at(site, loco)));
    }

    /** Without couplers a car is pushed away, and no energy comes from nowhere */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900)
    public void carsCollide(GameTestHelper helper) {
        Site site = new Site(helper, 210, 5);
        for (int x = 0; x < 180; x += 60) {
            site.track(x, 0, s -> s.length = 60);
        }
        LocomotiveDiesel loco = diesel(site, 20, 0);
        EntityCoupleableRollingStock car = boxcar(site, 80, 0);
        for (CouplerType coupler : CouplerType.values()) {
            loco.setCouplerEngaged(coupler, false);
            car.setCouplerEngaged(coupler, false);
        }
        car.setHandBrake(0);
        car.setIndependentBrake(0);
        // In the way of the locomotive
        BlockPos obstacle = site.ground.add(45, 2, 0);
        site.level.setBlockState(obstacle, Blocks.DIRT.getDefaultState());
        double start = car.getPosition().x;
        double touching = (loco.getDefinition().getLength(loco.gauge) + car.getDefinition().getLength(car.gauge)) / 2;
        StockTests.drive(helper, loco, 0.6f);
        double[] before = new double[1];
        double[] after = new double[1];
        double[] closest = {1000};
        helper.onEachTick(() -> {
            closest[0] = Math.min(closest[0], car.getPosition().x - loco.getPosition().x);
            if (Math.abs(car.getPosition().x - start) < 0.01) {
                before[0] = Math.max(before[0], speed(loco));
            } else {
                if (after[0] == 0) {
                    stop(loco);
                }
                after[0] = Math.max(after[0], speed(car));
            }
        });
        helper.runAfterDelay(800, () -> {
            String result = "Locomotive " + before[0] + " km/h, car " + after[0] + " km/h, moved " + (car.getPosition().x - start) + ", closest " + closest[0] + " instead of " + touching;
            org.apache.logging.log4j.LogManager.getLogger("MovementTests").info(result);
            Site.check(before[0] > 5 && car.getPosition().x - start > 2, result);
            // 25 % of the difference in speed stays
            Site.check(after[0] > 1 && after[0] < before[0] * 1.3, result);
            Site.check(closest[0] > touching - 1.5, result);
            Site.check(!loco.isCoupled() || loco.getTrain().size() == 1, "Coupled although the couplers are open");
            Site.check(site.level.getBlockState(obstacle).getBlock() != Blocks.DIRT, "The block is still there");
            helper.succeed();
        });
    }

    private static TileRail table(Site site, TrackItems type, int x, int length) {
        site.track(x, 0, s -> {
            s.type = type;
            s.length = length;
            s.railBedFill = new ItemStack(new net.minecraft.item.ItemStack(net.minecraft.block.Blocks.DIRT));
            s.transfertableEntryCount = 4;
            s.transfertableEntrySpacing = 5;
        });
        for (BlockPos pos : BlockPos.iterate(site.ground.add(x - 2, 0, -40), site.ground.add(x + 50, 3, 40))) {
            TileRail table = site.world.getBlockEntity(new Vec3i(pos), TileRail.class);
            if (table != null && table.info.settings.type == type) {
                return table;
            }
        }
        throw Site.failure("No " + type);
    }

    /** Turns a locomotive, which then leaves with the other end first */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1500)
    public void turntableTurnsStock(GameTestHelper helper) {
        Site site = new Site(helper, 90, 30);
        site.track(0, 0, s -> s.length = 40);
        TileRail table = table(site, TrackItems.TURNTABLE, 40, 14);
        Vec3d center = new Vec3d(table.getPos()).add(0.5, 0, 0.5);
        LocomotiveDiesel loco = centered(site, StockTests.DIESEL, LocomotiveDiesel.class, center.x - site.ground.getX(), 0);
        // StockTests.drive can not be used later on
        Config.ConfigBalance.FuelRequired = false;
        double[] yaw = new double[1];
        boolean[] leaving = new boolean[1];
        helper.runAfterDelay(20, () -> {
            Site.check(Math.abs(loco.getPosition().x - center.x) < 2, "Stands at " + loco.getPosition().x + " instead of " + center.x);
            yaw[0] = loco.getRotationYaw();
            table.setTurnTablePosition(90);
        });
        helper.runAfterDelay(320, () -> {
            double turned = Math.abs(((loco.getRotationYaw() - yaw[0]) % 180 + 180) % 180 - 90);
            Site.check(table.info.tablePos == 90 || table.info.tablePos == 270, "Table at " + table.info.tablePos);
            Site.check(turned < 1, "Turned from " + yaw[0] + " to " + loco.getRotationYaw());
            Site.check(Math.abs(loco.getPosition().x - center.x) < 0.1 && Math.abs(loco.getPosition().z - center.z) < 6, "Not on the table: " + loco.getPosition() + ", center " + center);
            // The shorter way would be back
            table.setTurnTablePosition(table.info.tablePos == 90 ? 180 : 0);
        });
        helper.runAfterDelay(620, () -> {
            double turned = Math.abs(((loco.getRotationYaw() - yaw[0]) % 180 + 180) % 180);
            Site.check(Math.min(turned, 180 - turned) < 1 && Math.abs(loco.getPosition().z - center.z) < 0.1, "At " + loco.getPosition() + ", yaw " + loco.getRotationYaw());
            loco.setTurnedOn(true);
            loco.setHandBrake(0);
            loco.setTrainBrake(0);
            loco.setIndependentBrake(0);
            boolean west = Math.cos(Math.toRadians(loco.getRotationYaw() - yaw[0])) < 0;
            loco.setReverser(west ? 1 : -1);
            loco.setThrottle(0.4f);
            leaving[0] = true;
        });
        helper.succeedWhen(() -> Site.check(leaving[0] && at(site, loco) < 30, "Does not leave the table: " + loco.getPosition()));
    }

    /** Moves a car to another track */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1500)
    public void transferTableMovesStock(GameTestHelper helper) {
        Site site = new Site(helper, 90, 40);
        TileRail table = table(site, TrackItems.TRANSFERTABLE, 40, 24);
        LocomotiveDiesel loco = centered(site, StockTests.DIESEL, LocomotiveDiesel.class, 52, 0);
        // StockTests.drive can not be used later on
        Config.ConfigBalance.FuelRequired = false;
        boolean[] leaving = new boolean[1];
        double x = loco.getPosition().x;
        double z = loco.getPosition().z;
        helper.runAfterDelay(20, () -> {
            // Two tracks further, whichever side that is
            for (int side : new int[]{-10, 10}) {
                if (site.rail(52, 2, side) != null || site.rail(52, 1, side) != null) {
                    site.use(new ItemStack(IRItems.ITEM_LARGE_WRENCH, 1), site.ground.add(52, site.rail(52, 2, side) != null ? 2 : 1, side));
                }
            }
        });
        helper.runAfterDelay(500, () -> {
            double moved = Math.abs(loco.getPosition().z - z);
            Site.check(table.info.tablePos == 10, "Table at " + table.info.tablePos);
            Site.check(Math.abs(moved - 10) < 0.1 && Math.abs(loco.getPosition().x - x) < 0.2, "Moved " + moved + " to the side, " + (loco.getPosition().x - x) + " along the track");
            site.track(0, (int) Math.round(loco.getPosition().z - z), s -> s.length = 40);
            loco.setTurnedOn(true);
            loco.setTrainBrake(0);
            loco.setIndependentBrake(0);
            loco.setHandBrake(0);
            loco.setReverser(-1);
            loco.setThrottle(0.4f);
            leaving[0] = true;
        });
        helper.succeedWhen(() -> {
            Site.check(leaving[0] && at(site, loco) < 30, "Does not leave the table: " + loco.getPosition());
            Site.check(Math.abs(Math.abs(loco.getPosition().z - z) - 10) < 0.1, "On another track: " + loco.getPosition());
        });
    }

    /** A signal next to the start of the switch sends trains to the side */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void redstoneSetsSwitches(GameTestHelper helper) {
        for (boolean powered : new boolean[]{false, true}) {
            Site site = new Site(helper, 140, 60);
            site.track(0, 0, s -> s.length = 40);
            site.track(40, 0, s -> {
                s.type = TrackItems.SWITCH;
                s.length = 40;
                s.degrees = 45;
            });
            if (powered) {
                site.level.setBlockState(site.ground.add(40, 0, 0), Blocks.REDSTONE_BLOCK.getDefaultState());
            }
            LocomotiveDiesel loco = diesel(site, 10, 0);
            StockTests.drive(helper, loco, 0.6f);
            double z = loco.getPosition().z;
            helper.onEachTick(() -> {
                if (at(site, loco) > 62) {
                    stop(loco);
                }
            });
            helper.runAfterDelay(500, () -> {
                double side = Math.abs(loco.getPosition().z - z);
                Site.check(at(site, loco) > 55, "Powered " + powered + ": only at " + at(site, loco));
                Site.check(powered ? side > 1 : side < 0.1, "Powered " + powered + ": " + side + " m to the side");
            });
        }
        helper.runAfterDelay(501, helper::succeed);
    }

    private static int water(ITank tank) {
        return tank.getContents().getAmount();
    }

    /** Pipes fill the track, and the track fills the car above */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void waterIsLoaded(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        ItemStack stack = new ItemStack(IRItems.ITEM_AUGMENT, 1);
        ItemRailAugment.Data data = new ItemRailAugment.Data(stack);
        data.augment = Augment.FLUID_LOADER;
        data.gauge = Gauge.standard();
        data.write();
        site.move(25, 0);
        site.use(stack, site.ground.add(25, 1, 0));
        TileRailBase rail = site.rail(25, 1, 0);
        Site.check(rail.getAugment() == Augment.FLUID_LOADER, "No loader");
        // What pipes of other mods find
        ITank pipe = rail.getTank(Facing.DOWN);
        Site.check(pipe != null && pipe.fill(new FluidStack(Fluid.WATER, 5000), TransferContext.EXECUTE) == 1000, "The track does not take a bucket");

        int[] filled = {1000};
        FreightTank[] cars = new FreightTank[2];
        helper.runAfterDelay(20, () -> {
            Site.check(water(rail.getTank(Facing.DOWN)) == 1000, "Water is gone without a car");
            cars[0] = site.stock(IRItems.ITEM_ROLLING_STOCK, TANK, FreightTank.class, 25, 0);
            cars[1] = site.stock(IRItems.ITEM_ROLLING_STOCK, TANK, FreightTank.class, 5, 0);
        });
        helper.onEachTick(() -> {
            if (cars[0] != null && filled[0] < 6000) {
                filled[0] += rail.getTank(Facing.DOWN).fill(new FluidStack(Fluid.WATER, 100), TransferContext.EXECUTE);
            }
        });
        helper.runAfterDelay(220, () -> {
            int loaded = water(cars[0].theTank);
            Site.check(filled[0] >= 6000 && loaded + water(rail.getTank(Facing.DOWN)) == filled[0], "Loaded " + loaded + " of " + filled[0] + ", " + water(rail.getTank(Facing.DOWN)) + " are left in the track");
            Site.check(water(cars[1].theTank) == 0, "Loads another car");
            // Another one that is full takes nothing
            cars[0].theTank.fill(new FluidStack(Fluid.WATER, cars[0].getTankCapacity().MilliBuckets()), TransferContext.EXECUTE);
            rail.getTank(Facing.DOWN).fill(new FluidStack(Fluid.WATER, 1000), TransferContext.EXECUTE);
        });
        helper.runAfterDelay(240, () -> {
            Site.check(water(rail.getTank(Facing.DOWN)) == 1000, "The full car takes water");
            helper.succeed();
        });
    }
}
