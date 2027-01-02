package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.HandCar;
import cam72cam.immersiverailroading.entity.Locomotive;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.entity.LocomotiveSteam;
import cam72cam.immersiverailroading.entity.Tender;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.ModelComponentType;
import cam72cam.immersiverailroading.model.part.Control;
import cam72cam.immersiverailroading.registry.LocomotiveDieselDefinition;
import cam72cam.mod.entity.Player;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.fluid.FluidStack;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.TransferContext;
import cam72cam.immersiverailroading.util.Speed;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.item.Items;

/** Engines, their fuel and what depends on it */
public class EngineTests implements FabricGameTest {
    private static final String K4 = "rolling_stock/locomotives/k4_pacific.json";
    private static final String K4_TENDER = "rolling_stock/tender/k4_tender.json";

    /**
     * Other tests switch the fuel off for all locomotives, so everything that needs it happens at once.
     * The game itself has no fuel for diesel locomotives, this allows lava.
     */
    private static void withFuel(Runnable action) {
        boolean required = Config.ConfigBalance.FuelRequired;
        Config.ConfigBalance.FuelRequired = true;
        Config.ConfigBalance.dieselFuels.put("lava", 200);
        try {
            action.run();
        } finally {
            Config.ConfigBalance.FuelRequired = required;
            Config.ConfigBalance.dieselFuels.remove("lava");
        }
    }

    private static Site site(GameTestHelper helper, int length) {
        Site site = new Site(helper, length + 10, 5);
        site.track(0, 0, s -> s.length = length);
        return site;
    }

    private static LocomotiveSteam steam(Site site, int x) {
        return site.stock(IRItems.ITEM_ROLLING_STOCK, K4, LocomotiveSteam.class, x, 0);
    }

    private static ItemStack coal(int count) {
        ItemStack coal = new ItemStack(new net.minecraft.item.ItemStack(Items.COAL));
        coal.setCount(count);
        return coal;
    }

    private static void fill(LocomotiveSteam loco, double water, int coal) {
        loco.theTank.drain(new FluidStack(Fluid.WATER, loco.getTankCapacity().MilliBuckets()), TransferContext.EXECUTE);
        loco.theTank.fill(new FluidStack(Fluid.WATER, (int) (loco.getTankCapacity().MilliBuckets() * water)), TransferContext.EXECUTE);
        for (int slot = LocomotiveSteam.SPECIAL_SLOTS; slot < loco.cargoItems.getSlotCount(); slot++) {
            loco.cargoItems.set(slot, coal(coal));
        }
    }

    private static void tick(LocomotiveSteam loco) {
        loco.onTick();
        double effort = loco.getTractiveEffortNewtons(Speed.ZERO);
        Site.check(!Double.isNaN(effort) && !Double.isInfinite(effort), "Tractive effort " + effort + ", boiler " + loco.getBoilerPressureBar() + ", cylinders " + loco.getChestPressureBar());
        Site.check(loco.getBoilerPressureBar() >= 0, "Boiler pressure " + loco.getBoilerPressureBar());
    }

    private static void release(cam72cam.immersiverailroading.entity.Locomotive loco) {
        loco.setTrainBrake(0);
        loco.setIndependentBrake(0);
        loco.setHandBrake(0);
    }

    /** With an open regulator all the time, which needs the little steam there is at once */
    @GameTest(template = EMPTY_STRUCTURE)
    public void steamLocomotiveStartsCold(GameTestHelper helper) {
        Site site = site(helper, 60);
        LocomotiveSteam loco = steam(site, 20);
        MovementTests.whenTicking(helper, loco, () -> withFuel(() -> {
            fill(loco, 0.5, 64);
            release(loco);
            loco.setReverser(1);
            loco.setThrottle(1);
            Site.check(loco.getBoilerPressureBar() == 0 && loco.getBoilerTemperature() < 50, "Not cold: " + loco.getBoilerTemperature());
            int ticks = 0;
            while (loco.getBoilerTemperature() < 100 && ticks++ < 100000) {
                tick(loco);
            }
            Site.check(loco.getBoilerTemperature() >= 100, "Only " + loco.getBoilerTemperature() + " degrees");
            for (int i = 0; i < 200; i++) {
                tick(loco);
            }
            // Now with a closed one
            loco.setThrottle(0);
            int pressure = 0;
            while (loco.getBoilerPressureBar() < 6 && pressure++ < 100000) {
                tick(loco);
            }
            Site.check(loco.getBoilerPressureBar() >= 6, "Only " + loco.getBoilerPressureBar() + " bar");
            org.apache.logging.log4j.LogManager.getLogger("EngineTests").info("Boils after {} s, 6 bar {} s later", ticks / 20, pressure / 20);
            loco.setThrottle(1);
            for (int i = 0; i < 100; i++) {
                tick(loco);
            }
            double effort = loco.getTractiveEffortNewtons(Speed.ZERO);
            Site.check(loco.getChestPressureBar() > 1 && effort > 0, "Cylinders " + loco.getChestPressureBar() + " bar, tractive effort " + effort);
            helper.succeed();
        }));
    }

    /** What happens when coal and steam are used up */
    @GameTest(template = EMPTY_STRUCTURE)
    public void steamRunsOut(GameTestHelper helper) {
        Site site = site(helper, 30);
        LocomotiveSteam loco = steam(site, 15);
        MovementTests.whenTicking(helper, loco, () -> withFuel(() -> {
            fill(loco, 0.5, 0);
            loco.setBoilerTemperature(100);
            loco.setBoilerPressureBar(2);
            loco.setReverser(1);
            loco.setThrottle(1);
            int ticks = 0;
            while ((loco.getBoilerPressureBar() > 0 || loco.getChestPressureBar() > 0) && ticks++ < 20000) {
                tick(loco);
            }
            Site.check(loco.getBoilerPressureBar() == 0 && loco.getChestPressureBar() == 0, "Steam is left: boiler " + loco.getBoilerPressureBar() + ", cylinders " + loco.getChestPressureBar());
            Site.check(loco.getTractiveEffortNewtons(Speed.ZERO) == 0, "Pulls without steam");
            helper.succeed();
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void tenderSuppliesCoal(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        LocomotiveSteam loco = site.stock(IRItems.ITEM_ROLLING_STOCK, K4, LocomotiveSteam.class, 50, 0);
        Tender tender = MovementTests.behind(site, loco, K4_TENDER, Tender.class);
        int first = LocomotiveSteam.SPECIAL_SLOTS;
        helper.runAfterDelay(5, () -> {
            loco.cargoItems.set(first, coal(10));
            tender.cargoItems.set(tender.cargoItems.getSlotCount() - 1, coal(40));
            Site.check(tender.cargoItems.get(tender.cargoItems.getSlotCount() - 1).getCount() == 40, "The tender takes no coal");
            loco.setAutoFeed(false);
        });
        helper.runAfterDelay(50, () -> {
            if (!loco.isAutoFeedEnabled()) {
                Site.check(loco.cargoItems.get(first).getCount() == 10, "Takes coal although it is switched off: " + loco.cargoItems.get(first).getCount());
            }
            loco.setAutoFeed(true);
            Site.check(loco.isAutoFeedEnabled(), "Can not be switched on");
        });
        helper.runAfterDelay(300, () -> {
            int burning = loco.cargoItems.get(first).getCount();
            int left = tender.cargoItems.get(tender.cargoItems.getSlotCount() - 1).getCount();
            // Nothing burns without water
            Site.check(burning > 15 && burning + left == 50, burning + " in the locomotive, " + left + " in the tender");
            helper.succeed();
        });
    }

    /** Too little water, too much fire */
    @GameTest(template = EMPTY_STRUCTURE)
    public void boilerExplodes(GameTestHelper helper) {
        int[] finished = new int[1];
        for (int variant = 0; variant < 4; variant++) {
            boolean explosions = variant != 1;
            boolean environment = variant != 2;
            boolean parts = variant == 3;
            Site site = site(helper, 30);
            LocomotiveSteam loco = steam(site, 15);
            String name = "Explosions " + explosions + ", environment " + environment + ", parts " + parts;
            MovementTests.whenTicking(helper, loco, () -> withFuel(() -> {
                int before = blocks(site);
                // With more of it the safety valve lets off all the water in time
                fill(loco, 20.0 / loco.getTankCapacity().MilliBuckets(), 64);
                loco.setBoilerTemperature(100);
                boolean[] old = {Config.ConfigDamage.explosionsEnabled, Config.ConfigDamage.explosionEnvDamageEnabled, Config.ConfigDamage.advancedStockDamage};
                try {
                    Config.ConfigDamage.explosionsEnabled = explosions;
                    Config.ConfigDamage.explosionEnvDamageEnabled = environment;
                    Config.ConfigDamage.advancedStockDamage = parts;
                    int ticks = 0;
                    while (!loco.isDead() && loco.isBuilt() && ticks++ < 100000) {
                        loco.onTick();
                    }
                } finally {
                    Config.ConfigDamage.explosionsEnabled = old[0];
                    Config.ConfigDamage.explosionEnvDamageEnabled = old[1];
                    Config.ConfigDamage.advancedStockDamage = old[2];
                }
                // Parts stay on the rails, unless the explosion itself destroys the vehicle
                Site.check(loco.isDead() || !loco.isBuilt(), name + ": nothing happens at " + loco.getBoilerPressureBar() + " bar and " + loco.getBoilerTemperature() + " degrees, water " + loco.getLiquidAmount() + ", age " + loco.getTickCount());
                int lost = before - blocks(site);
                Site.check(explosions && environment ? lost > 0 : lost == 0, name + ": " + lost + " blocks are gone");
                finished[0]++;
            }));
        }
        helper.succeedWhen(() -> Site.check(finished[0] == 4, "Only " + finished[0] + " locomotives are ticked"));
    }

    private static int blocks(Site site) {
        int count = 0;
        for (int x = 0; x < 30; x++) {
            for (int z = -5; z <= 5; z++) {
                if (!site.world.isAir(new Vec3i(site.ground.add(x, 0, z)))) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Steam leaves the cylinders faster while the cocks are open */
    @GameTest(template = EMPTY_STRUCTURE)
    public void cylinderCocksReleaseSteam(GameTestHelper helper) {
        Site site = site(helper, 30);
        LocomotiveSteam loco = steam(site, 15);
        MovementTests.whenTicking(helper, loco, () -> withFuel(() -> {
            boolean hasLever = !loco.getDefinition().getModel().getControls(ModelComponentType.CYLINDER_DRAIN_CONTROL_X).isEmpty();
            for (boolean open : hasLever ? new boolean[]{true, false} : new boolean[]{true}) {
                fill(loco, 0.5, 0);
                loco.setBoilerTemperature(100);
                loco.setBoilerPressureBar(8);
                loco.setReverser(0);
                loco.setCylinderDrains(open);
                // They are open below 20 km/h without a lever
                Site.check(loco.cylinderDrainsEnabled() == open, "Cocks are open: " + !open);
                loco.setThrottle(1);
                for (int i = 0; i < 20; i++) {
                    tick(loco);
                }
                float full = loco.getChestPressureBar();
                Site.check(full > 1, "Only " + full + " bar");
                loco.setThrottle(0);
                for (int i = 0; i < 10; i++) {
                    tick(loco);
                }
                float perTick = (full - loco.getChestPressureBar()) / 10;
                Site.check(Math.abs(perTick - (open ? 0.055 : 0.005)) < 0.001, perTick + " bar per tick, open: " + open);
            }
            helper.succeed();
        }));
    }

    private static LocomotiveDiesel diesel(Site site, int x) {
        return site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, x, 0);
    }

    private static int fuelFor(LocomotiveDiesel loco, float throttle, int ticks) {
        loco.setThrottle(throttle);
        int before = loco.getLiquidAmount();
        for (int i = 0; i < ticks; i++) {
            loco.onTick();
        }
        return before - loco.getLiquidAmount();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void dieselUsesFuel(GameTestHelper helper) {
        Site site = site(helper, 30);
        LocomotiveDiesel loco = diesel(site, 15);
        MovementTests.whenTicking(helper, loco, () -> withFuel(() -> {
            loco.setTurnedOn(true);
            loco.setReverser(0);
            Site.check(!loco.isRunning() && !loco.providesElectricalPower(), "Runs without fuel");
            loco.theTank.fill(new FluidStack(Fluid.WATER, 1000), TransferContext.EXECUTE);
            Site.check(loco.getLiquidAmount() == 0, "Takes water");
            loco.theTank.fill(new FluidStack(Fluid.LAVA, loco.getTankCapacity().MilliBuckets()), TransferContext.EXECUTE);
            Site.check(loco.getLiquidAmount() == loco.getTankCapacity().MilliBuckets() && loco.isRunning() && loco.providesElectricalPower(), "Does not run with fuel");

            // 100 units each tick at full power, a millibucket holds 2000 of them
            int ticks = 1000;
            double scale = ticks * 100 * loco.gauge.scale() / (200 * 10 * loco.getDefinition().getFuelEfficiency() / 100.0 * Config.ConfigBalance.locoDieselFuelEfficiency / 100.0);
            // Less than it takes to overheat
            int idle = fuelFor(loco, 0, ticks);
            Site.check(Math.abs(idle - scale * 0.05) <= 2, "Uses " + idle + " instead of " + scale * 0.05 + " while idle");
            int full = fuelFor(loco, 1, ticks);
            Site.check(Math.abs(full - scale * 1.05) <= 2, "Uses " + full + " instead of " + scale * 1.05 + " at full power");
            loco.setTurnedOn(false);
            Site.check(fuelFor(loco, 1, 1000) == 0, "Uses fuel although it is off");

            // Stops with an empty tank
            loco.setTurnedOn(true);
            loco.theTank.drain(new FluidStack(Fluid.LAVA, loco.getLiquidAmount()), TransferContext.EXECUTE);
            Site.check(!loco.isRunning() && loco.getAppliedTractiveEffort(Speed.ZERO) == 0, "Runs with an empty tank");
            helper.succeed();
        }));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void dieselOverheats(GameTestHelper helper) {
        Site site = site(helper, 30);
        LocomotiveDiesel loco = diesel(site, 15);
        MovementTests.whenTicking(helper, loco, () -> withFuel(() -> {
            loco.theTank.fill(new FluidStack(Fluid.LAVA, loco.getTankCapacity().MilliBuckets()), TransferContext.EXECUTE);
            loco.setTurnedOn(true);
            loco.setReverser(1);
            loco.setThrottle(1);
            Site.check(loco.getEngineTemperature() < 75, "Starts with " + loco.getEngineTemperature());
            int ticks = 0;
            while (!loco.isEngineOverheated() && ticks++ < 200000) {
                boolean cold = loco.getEngineTemperature() <= 75;
                Site.check((loco.getAppliedTractiveEffort(Speed.ZERO) == 0) == (cold || loco.getRelativeRPM() == 0), "Traction " + loco.getAppliedTractiveEffort(Speed.ZERO) + " at " + loco.getEngineTemperature() + " degrees");
                loco.onTick();
            }
            Site.check(loco.isEngineOverheated() && loco.getEngineTemperature() == 150, "Does not overheat at " + loco.getEngineTemperature());
            Site.check(!loco.isRunning() && loco.getAppliedTractiveEffort(Speed.ZERO) == 0, "Still runs");

            // It works again below 100 degrees
            int cooling = 0;
            while (loco.isEngineOverheated() && cooling++ < 200000) {
                loco.onTick();
            }
            Site.check(loco.isRunning() && loco.getEngineTemperature() < 100 && loco.getEngineTemperature() > 90, "Runs: " + loco.isRunning() + " at " + loco.getEngineTemperature());
            org.apache.logging.log4j.LogManager.getLogger("EngineTests").info("Overheats after {} s, cools down in {} s", ticks / 20, cooling / 20);

            Config.ConfigBalance.canDieselEnginesOverheat = false;
            try {
                loco.setEngineOverheated(true);
                Site.check(loco.isRunning(), "Overheats although it is switched off");
            } finally {
                Config.ConfigBalance.canDieselEnginesOverheat = true;
            }
            helper.succeed();
        }));
    }

    /** One driver controls all diesel locomotives of a train, also those that look the other way */
    @GameTest(template = EMPTY_STRUCTURE)
    public void multipleUnitsFollowTheFirst(GameTestHelper helper) {
        Site site = new Site(helper, 110, 5);
        site.track(0, 0, s -> s.length = 100);
        LocomotiveDiesel first = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 75, 0);
        EntityCoupleableRollingStock car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityCoupleableRollingStock.class, 50, 0);
        LocomotiveDiesel last = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 25, 0);
        LocomotiveDiesel apart = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 5, 0);
        TextFieldTests.couple(car, first);
        // Turned round in the train
        last.setCoupledUUID(EntityCoupleableRollingStock.CouplerType.BACK, car.getUUID());
        car.setCoupledUUID(car.getCoupledUUID(EntityCoupleableRollingStock.CouplerType.FRONT) == null ? EntityCoupleableRollingStock.CouplerType.FRONT : EntityCoupleableRollingStock.CouplerType.BACK, last.getUUID());
        Site.check(first.getTrain().size() == 3 && first.getDefinition().muliUnitCapable, "Train of " + first.getTrain().size());

        Player player = new Player(site.player);
        first.handleKeyPress(player, KeyTypes.REVERSER_UP, false);
        first.handleKeyPress(player, KeyTypes.THROTTLE_UP, false);
        Site.check(first.getReverser() == 1 && first.getThrottle() > 0, "Keys do nothing: " + first.getReverser() + " " + first.getThrottle());
        Site.check(last.getThrottle() == first.getThrottle() && last.getReverser() == -1, "Last one has " + last.getThrottle() + " " + last.getReverser());
        first.setTrainBrake(0.5f);
        Site.check(last.getTrainBrakePos() == first.getTrainBrakePos() && last.getTrainBrakePos() > 0, "Last one brakes with " + last.getTrainBrakePos());
        Site.check(apart.getThrottle() == 0 && apart.getReverser() == 0, "Another train follows");

        // Each of them has its own engine
        first.setTurnedOn(true);
        Site.check(!last.isTurnedOn(), "Turned on as well");
        last.setThrottle(0);
        Site.check(first.getThrottle() == 0, "Does not follow the last one");
        helper.succeed();
    }

    /** Cars get their light from a running locomotive */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void locomotivePowersTheTrain(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 30, 0);
        EntityCoupleableRollingStock car = MovementTests.behind(site, loco, StockTests.BOXCAR, EntityCoupleableRollingStock.class);
        EntityCoupleableRollingStock apart = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityCoupleableRollingStock.class, 70, 0);
        int[] lit = new int[2];
        helper.runAfterDelay(20, () -> {
            Site.check(!car.hasElectricalPower(), "Power without an engine");
            withFuel(() -> loco.theTank.fill(new FluidStack(Fluid.LAVA, loco.getTankCapacity().MilliBuckets()), TransferContext.EXECUTE));
            loco.setTurnedOn(true);
        });
        helper.onEachTick(() -> {
            lit[0] += car.hasElectricalPower() ? 1 : 0;
            lit[1] += apart.hasElectricalPower() ? 1 : 0;
        });
        helper.runAfterDelay(200, () -> {
            Site.check(loco.getTrain().size() == 2 && lit[0] > 50, "Power for " + lit[0] + " ticks, train of " + loco.getTrain().size());
            Site.check(lit[1] == 0, "Power without a connection");
            loco.setTurnedOn(false);
        });
        helper.runAfterDelay(300, () -> {
            Site.check(!car.hasElectricalPower(), "Power without the engine");
            helper.succeed();
        });
    }

    /** With sand the wheels hold three times as much. Handcars have none. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void sandHelpsTheWheels(GameTestHelper helper) {
        Site site = site(helper, 60);
        LocomotiveDiesel loco = diesel(site, 15);
        HandCar handCar = site.stock(IRItems.ITEM_ROLLING_STOCK, BuildingTests.HAND_CAR, HandCar.class, 45, 0);
        MovementTests.whenTicking(helper, loco, () -> {
            Player player = new Player(site.player);
            for (Locomotive stock : new Locomotive[]{loco, handCar}) {
                float without = stock.adhesionCoefficient();
                // A held key comes again each tick
                stock.handleKeyPress(player, KeyTypes.SANDING, false);
                stock.handleKeyPress(player, KeyTypes.SANDING, false);
                ticks(stock, 10);
                float factor = stock.adhesionCoefficient() / without;
                Site.check(stock.isSanding == (stock == loco) && Math.abs(factor - (stock == loco ? 3 : 1)) < 0.001, stock.getDefinitionID() + " sands: " + stock.isSanding + ", holds " + factor + " times as much");
                stock.handleKeyPress(player, KeyTypes.SANDING, false);
                ticks(stock, 10);
                Site.check(!stock.isSanding && stock.adhesionCoefficient() == without, stock.getDefinitionID() + " does not stop sanding");
            }
            helper.succeed();
        });
    }

    private static void ticks(Locomotive stock, int count) {
        for (int i = 0; i < count; i++) {
            stock.onTick();
        }
    }

    private static void drive(LocomotiveDiesel loco, float throttle) {
        Config.ConfigBalance.FuelRequired = false;
        release(loco);
        loco.setTurnedOn(true);
        loco.setReverser(1);
        loco.setThrottle(throttle);
    }

    private static double speed(Locomotive loco) {
        return Math.abs(loco.getRealSpeed().metric());
    }

    /** Two locomotives lose their drivers, only the one with the switch stops */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900)
    public void deadMansSwitchStopsTheTrain(GameTestHelper helper) {
        Site[] sites = new Site[2];
        LocomotiveDiesel[] locos = new LocomotiveDiesel[2];
        for (int i = 0; i < 2; i++) {
            sites[i] = site(helper, 700);
            locos[i] = diesel(sites[i], 15);
        }
        helper.runAfterDelay(20, () -> {
            for (int i = 0; i < 2; i++) {
                sites[i].player.startRiding(locos[i].internal, true);
                drive(locos[i], 0.5f);
            }
            locos[0].handleKeyPress(new Player(sites[0].player), KeyTypes.DEAD_MANS_SWITCH, false);
            locos[0].handleKeyPress(new Player(sites[0].player), KeyTypes.DEAD_MANS_SWITCH, false);
        });
        helper.runAfterDelay(200, () -> {
            for (int i = 0; i < 2; i++) {
                Site.check(speed(locos[i]) > 3 && locos[i].getThrottle() == 0.5f && locos[i].getTrainBrakePos() == 0, i + " drives with " + speed(locos[i]) + " km/h, throttle " + locos[i].getThrottle() + ", brake " + locos[i].getTrainBrakePos());
                sites[i].player.stopRiding();
            }
        });
        helper.runAfterDelay(220, () -> {
            Site.check(locos[0].getThrottle() == 0 && locos[0].getTrainBrakePos() == 1, "Throttle " + locos[0].getThrottle() + ", brake " + locos[0].getTrainBrakePos() + " without a driver");
            Site.check(locos[1].getThrottle() == 0.5f && locos[1].getTrainBrakePos() == 0, "Brakes without the switch");
        });
        helper.runAfterDelay(800, () -> {
            Site.check(speed(locos[0]) < 0.01 && speed(locos[1]) > 3, "With the switch " + speed(locos[0]) + " km/h, without it " + speed(locos[1]));
            helper.succeed();
        });
    }

    /** None of the included locomotives has one, packs do */
    private static void dynamicBrake(LocomotiveDiesel loco, String name, Object value) {
        try {
            java.lang.reflect.Field field = LocomotiveDieselDefinition.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(loco.getDefinition(), value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void dynamicBrakeKey(Site site, LocomotiveDiesel loco, KeyTypes key, int count, double expected) {
        for (int i = 0; i < count; i++) {
            loco.brakeCooldown = 0;
            loco.handleKeyPress(new Player(site.player), key, false);
        }
        Site.check(Math.abs(loco.getDynamicBrake() - expected) < 0.001, count + " times " + key + " gives " + loco.getDynamicBrake() + " instead of " + expected);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
    public void dynamicBrakeSlowsDown(GameTestHelper helper) {
        Site[] sites = new Site[2];
        LocomotiveDiesel[] locos = new LocomotiveDiesel[2];
        for (int i = 0; i < 2; i++) {
            sites[i] = site(helper, 400);
            locos[i] = diesel(sites[i], 15);
        }
        LocomotiveDiesel loco = locos[0];
        helper.runAfterDelay(20, () -> {
            dynamicBrakeKey(sites[0], loco, KeyTypes.DYNAMIC_BRAKE_UP, 3, 0);
            dynamicBrake(loco, "dynamicBrake", 200000);
            loco.setDynamicBrake(0);
            dynamicBrakeKey(sites[0], loco, KeyTypes.DYNAMIC_BRAKE_UP, 3, 0.12);
            dynamicBrakeKey(sites[0], loco, KeyTypes.DYNAMIC_BRAKE_DOWN, 1, 0.08);
            dynamicBrakeKey(sites[0], loco, KeyTypes.DYNAMIC_BRAKE_UP, 30, 1);
            dynamicBrakeKey(sites[0], loco, KeyTypes.THROTTLE_DOWN, 1, 1);
            dynamicBrakeKey(sites[0], loco, KeyTypes.DYNAMIC_BRAKE_ZERO, 1, 0);
            // Some locomotives have one lever for both
            dynamicBrake(loco, "isLinkedDynBrakeThrottle", true);
            try {
                dynamicBrakeKey(sites[0], loco, KeyTypes.THROTTLE_DOWN, 2, 0.08);
                dynamicBrakeKey(sites[0], loco, KeyTypes.THROTTLE_UP, 1, 0.04);
                dynamicBrakeKey(sites[0], loco, KeyTypes.THROTTLE_ZERO, 1, 0);
            } finally {
                dynamicBrake(loco, "isLinkedDynBrakeThrottle", false);
            }
            for (LocomotiveDiesel each : locos) {
                drive(each, 1);
            }
        });
        double[] before = new double[2];
        helper.runAfterDelay(220, () -> {
            for (int i = 0; i < 2; i++) {
                before[i] = speed(locos[i]);
                locos[i].setThrottle(0);
            }
            loco.setDynamicBrake(1);
            Site.check(loco.getDynamicBrakeMultiplier() > 0 && locos[1].getDynamicBrakeMultiplier() == 0, "Brakes with " + loco.getDynamicBrakeMultiplier() + " and " + locos[1].getDynamicBrakeMultiplier());
            loco.setTurnedOn(false);
            Site.check(loco.getDynamicBrakeMultiplier() == 0, "Brakes without the engine");
            loco.setTurnedOn(true);
        });
        helper.runAfterDelay(320, () -> {
            double[] after = {speed(locos[0]), speed(locos[1])};
            dynamicBrake(loco, "dynamicBrake", 0);
            String result = "With the brake from " + before[0] + " to " + after[0] + " km/h, without it from " + before[1] + " to " + after[1];
            org.apache.logging.log4j.LogManager.getLogger("EngineTests").info(result);
            Site.check(before[0] > 3 && after[0] < before[0] - 3 && after[0] < after[1] - 3, result);
            helper.succeed();
        });
    }
}
