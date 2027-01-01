package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType;
import cam72cam.immersiverailroading.entity.LocomotiveSteam;
import cam72cam.immersiverailroading.entity.Tender;
import cam72cam.immersiverailroading.items.ItemPlate;
import cam72cam.immersiverailroading.items.ItemRollingStockComponent;
import cam72cam.immersiverailroading.library.CraftingMachineMode;
import cam72cam.immersiverailroading.library.ItemComponentType;
import cam72cam.immersiverailroading.library.PlateType;
import cam72cam.immersiverailroading.multiblock.BoilerRollerMultiblock;
import cam72cam.immersiverailroading.multiblock.CastingMultiblock;
import cam72cam.immersiverailroading.multiblock.MultiblockRegistry;
import cam72cam.immersiverailroading.multiblock.RailRollerMultiblock;
import cam72cam.immersiverailroading.multiblock.SteamHammerMultiblock;
import cam72cam.immersiverailroading.tile.TileMultiblock;
import cam72cam.immersiverailroading.util.IRFuzzy;
import cam72cam.mod.energy.IEnergy;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.fluid.FluidStack;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.TransferContext;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import net.minecraft.util.math.BlockPos;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Machines that make parts, and locomotives that run on steam */
public class ProductionTests implements FabricGameTest {
    private static final String K4 = "rolling_stock/locomotives/k4_pacific.json";

    /** All parts of a machine which is supplied with power */
    private static List<TileMultiblock> machine(GameTestHelper helper, Site site, String name) {
        List<TileMultiblock> parts = new ArrayList<>();
        for (BlockPos pos : FeatureTests.machine(helper, site, MultiblockRegistry.get(name))) {
            parts.add(site.world.getBlockEntity(new Vec3i(pos), TileMultiblock.class));
        }
        helper.onEachTick(() -> {
            for (TileMultiblock part : parts) {
                IEnergy energy = part.getEnergy(null);
                if (energy != null) {
                    energy.receive(1000, TransferContext.EXECUTE);
                }
            }
        });
        return parts;
    }

    private static ItemStack find(List<TileMultiblock> parts, CustomItem item) {
        for (TileMultiblock part : parts) {
            for (int slot = 0; slot < part.getContainer().getSlotCount(); slot++) {
                if (part.getContainer().get(slot).is(item)) {
                    return part.getContainer().get(slot);
                }
            }
        }
        return ItemStack.EMPTY;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void railsAreRolled(GameTestHelper helper) {
        Site site = new Site(helper, 45, 45);
        List<TileMultiblock> parts = machine(helper, site, RailRollerMultiblock.NAME);
        site.use(new ItemStack(IRItems.ITEM_CAST_RAIL, 1), parts.get(0).getPos().internal());
        Site.check(!find(parts, IRItems.ITEM_CAST_RAIL).isEmpty(), "Cast rail is not accepted");
        helper.succeedWhen(() -> {
            ItemStack rails = find(parts, IRItems.ITEM_RAIL);
            Site.check(rails.getCount() == 20, "Rails: " + rails.getCount());
            Site.check(find(parts, IRItems.ITEM_CAST_RAIL).isEmpty(), "Cast rail is still there");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void boilersAreRolled(GameTestHelper helper) {
        Site site = new Site(helper, 45, 45);
        List<TileMultiblock> parts = machine(helper, site, BoilerRollerMultiblock.NAME);
        ItemStack plate = new ItemStack(IRItems.ITEM_PLATE, 1);
        ItemPlate.Data data = new ItemPlate.Data(plate);
        data.type = PlateType.BOILER;
        data.def = Site.definition(K4);
        data.write();
        site.use(plate, parts.get(0).getPos().internal());
        Site.check(!find(parts, IRItems.ITEM_PLATE).isEmpty(), "Plate is not accepted");
        helper.succeedWhen(() -> {
            ItemStack boiler = find(parts, IRItems.ITEM_ROLLING_STOCK_COMPONENT);
            Site.check(!boiler.isEmpty(), "No boiler");
            ItemRollingStockComponent.Data made = new ItemRollingStockComponent.Data(boiler);
            Site.check(made.componentType == ItemComponentType.BOILER_SEGMENT && made.def == Site.definition(K4), "Made " + made.componentType + " of " + made.def);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void partsAreHammered(GameTestHelper helper) {
        Site site = new Site(helper, 45, 45);
        List<TileMultiblock> parts = machine(helper, site, SteamHammerMultiblock.NAME);
        ItemStack cast = new ItemStack(IRItems.ITEM_ROLLING_STOCK_COMPONENT, 1);
        ItemRollingStockComponent.Data data = new ItemRollingStockComponent.Data(cast);
        data.def = Site.definition(K4);
        data.componentType = ItemComponentType.PISTON_ROD;
        data.rawCast = true;
        data.write();
        TileMultiblock center = parts.stream().filter(part -> part.getContainer().getSlotCount() == 2).findFirst().orElseThrow();
        ItemStack rest = center.getContainer().insert(0, cast, TransferContext.EXECUTE);
        Site.check(rest.isEmpty(), "Raw part is not accepted");
        helper.succeedWhen(() -> {
            ItemStack made = center.getContainer().get(1);
            Site.check(!made.isEmpty(), "Nothing made, progress " + center.getCraftProgress());
            Site.check(!new ItemRollingStockComponent.Data(made).rawCast, "Still raw");
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
    public void steelIsCast(GameTestHelper helper) {
        Site site = new Site(helper, 45, 45);
        List<TileMultiblock> parts = machine(helper, site, CastingMultiblock.NAME);
        // The instance of the machine knows which part is which
        TileMultiblock[] melt = new TileMultiblock[1];
        helper.runAfterDelay(20, () -> {
            for (TileMultiblock part : parts) {
                part.setCraftItem(new ItemStack(IRItems.ITEM_CAST_RAIL, 1));
                part.setCraftMode(CraftingMachineMode.SINGLE);
            }
            // Falls into the top of the furnace
            ItemStack steel = IRFuzzy.steelBlockOrFallback().example();
            steel.setCount(3);
            double x = parts.stream().filter(part -> part.getEnergy(null) != null).mapToDouble(part -> part.getPos().x).average().orElseThrow();
            double z = parts.stream().filter(part -> part.getEnergy(null) != null).mapToDouble(part -> part.getPos().z).average().orElseThrow();
            Vec3d drop = top(parts, x, z);
            site.world.dropItem(steel, drop);
        });
        helper.succeedWhen(() -> {
            for (TileMultiblock part : parts) {
                if (part.getCraftProgress() > 0 && melt[0] == null) {
                    melt[0] = part;
                }
            }
            StringBuilder progress = new StringBuilder();
            parts.stream().filter(part -> part.getCraftProgress() > 0).forEach(part -> progress.append(part.getPos()).append("=").append(part.getCraftProgress()).append(" "));
            Site.check(!find(parts, IRItems.ITEM_CAST_RAIL).isEmpty(), "Nothing cast, molten: " + progress);
        });
    }

    /** Middle of the furnace, which is the 7x7 end with the energy input in the middle of its outer wall */
    private static Vec3d top(List<TileMultiblock> parts, double x, double z) {
        int high = parts.stream().mapToInt(part -> part.getPos().y).max().orElseThrow();
        List<Vec3i> rim = parts.stream().map(TileMultiblock::getPos).filter(pos -> pos.y == high).toList();
        double middleX = rim.stream().mapToInt(pos -> pos.x).average().orElseThrow();
        double middleZ = rim.stream().mapToInt(pos -> pos.z).average().orElseThrow();
        return new Vec3d(middleX + 0.5, high - 2.5, middleZ + 0.5);
    }

    private static void steamUp(GameTestHelper helper, LocomotiveSteam loco) {
        loco.theTank.fill(new FluidStack(Fluid.WATER, loco.getTankCapacity().MilliBuckets() / 2), TransferContext.EXECUTE);
        ItemStack coal = new ItemStack(new net.minecraft.item.ItemStack(net.minecraft.block.Blocks.COAL_BLOCK));
        coal.setCount(64);
        for (int slot = 3; slot < loco.cargoItems.getSlotCount(); slot++) {
            loco.cargoItems.set(slot, coal.copy());
        }
        // Would take minutes
        loco.setBoilerTemperature(100);
        loco.setBoilerPressureBar(8);
    }

    private static void drive(LocomotiveSteam loco, float reverser) {
        loco.setTrainBrake(0);
        loco.setIndependentBrake(0);
        loco.setHandBrake(0);
        loco.setReverser(reverser);
        loco.setThrottle(0.8f);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void steamLocomotiveDrives(GameTestHelper helper) {
        Site site = new Site(helper, 140, 5);
        site.track(0, 0, s -> s.length = 130);
        LocomotiveSteam loco = site.stock(IRItems.ITEM_ROLLING_STOCK, K4, LocomotiveSteam.class, 25, 0);
        double start = loco.getPosition().x;
        helper.runAfterDelay(10, () -> steamUp(helper, loco));
        helper.runAfterDelay(20, () -> drive(loco, 1));
        helper.succeedWhen(() -> {
            Site.check(loco.getChestPressureBar() > 0, "No steam in the cylinders, boiler " + loco.getBoilerPressureBar());
            Site.check(loco.getPosition().x - start > 20, "Moved " + (loco.getPosition().x - start) + ", boiler " + loco.getBoilerPressureBar() + " bar, cylinders " + loco.getChestPressureBar()
                    + ", hit " + loco.getWorld().blocksInBounds(loco.getCollision()).stream().map(pos -> site.level.getBlockState(pos.internal()) + "@" + pos).limit(5).toList());
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
    public void tenderSuppliesLocomotive(GameTestHelper helper) {
        Site site = new Site(helper, 140, 5);
        site.track(0, 0, s -> s.length = 130);
        LocomotiveSteam loco = site.stock(IRItems.ITEM_ROLLING_STOCK, K4, LocomotiveSteam.class, 80, 0);
        int distance = (int) ((loco.getDefinition().getLength(loco.gauge) + Site.definition("rolling_stock/tender/k4_tender.json").getLength(loco.gauge)) / 2) + 3;
        Tender tender = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/tender/k4_tender.json", Tender.class, 80 - distance, 0);
        tender.theTank.fill(new FluidStack(Fluid.WATER, 20000), TransferContext.EXECUTE);
        helper.runAfterDelay(10, () -> steamUp(helper, loco));
        helper.runAfterDelay(20, () -> drive(loco, -0.5f));
        helper.succeedWhen(() -> {
            Site.check(loco.isCoupled(CouplerType.BACK), "Not coupled, distance " + (loco.getPosition().x - tender.getPosition().x));
            Site.check(tender.theTank.getContents().getAmount() < 20000 - 500, "Tender keeps its water: " + tender.theTank.getContents().getAmount());
        });
    }
}
