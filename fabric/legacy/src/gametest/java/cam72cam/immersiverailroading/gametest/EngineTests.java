package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.entity.LocomotiveSteam;
import cam72cam.immersiverailroading.entity.Tender;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.ModelComponentType;
import cam72cam.immersiverailroading.model.part.Control;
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
}
