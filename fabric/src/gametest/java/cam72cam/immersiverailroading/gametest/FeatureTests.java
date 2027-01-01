package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityScriptableRollingStock;
import cam72cam.immersiverailroading.entity.Freight;
import cam72cam.immersiverailroading.entity.FreightTank;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.entity.LocomotiveSteam;
import cam72cam.immersiverailroading.gui.overlay.GuiBuilder;
import cam72cam.immersiverailroading.gui.overlay.Readouts;
import cam72cam.immersiverailroading.items.ItemManual;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.Permissions;
import cam72cam.immersiverailroading.library.SwitchState;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.immersiverailroading.library.unit.PressureDisplayType;
import cam72cam.immersiverailroading.multiblock.Multiblock;
import cam72cam.immersiverailroading.multiblock.MultiblockRegistry;
import cam72cam.immersiverailroading.multiblock.PlateRollerMultiblock;
import cam72cam.immersiverailroading.net.KeyPressPacket;
import cam72cam.immersiverailroading.registry.CarFreightDefinition;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.registry.HandCarDefinition;
import cam72cam.immersiverailroading.registry.LocomotiveDefinition;
import cam72cam.immersiverailroading.registry.LocomotiveSteamDefinition;
import cam72cam.immersiverailroading.textfield.TextFieldConfig;
import cam72cam.immersiverailroading.textfield.library.RGBA;
import cam72cam.immersiverailroading.textfield.library.TextFieldPacket;
import cam72cam.immersiverailroading.tile.TileMultiblock;
import cam72cam.immersiverailroading.tile.TileRail;
import cam72cam.immersiverailroading.util.DataBlock;
import cam72cam.immersiverailroading.util.IRFuzzy;
import cam72cam.immersiverailroading.util.JSON;
import cam72cam.immersiverailroading.util.MergedBlocks;
import cam72cam.mod.entity.Player;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.fluid.FluidStack;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Plane;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.net.PacketCalls;
import cam72cam.mod.render.cutter.ClipVertex;
import cam72cam.mod.render.cutter.MeshPlaneCutter;
import cam72cam.mod.render.cutter.Polygon;
import cam72cam.mod.render.cutter.PrimitiveAdapter;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.resource.TransferContext;
import cam72cam.mod.sound.ISound;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
//? if >=1.16 {
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
//?}
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import org.luaj.vm2.Globals;
//? if >=1.17
import team.reborn.energy.api.EnergyStorage;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Machines, switches, tables, steam, inventories and scripts */
public class FeatureTests implements FabricGameTest {
    private static List<BlockPos> machineParts(Site site) {
        List<BlockPos> parts = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(site.ground.offset(-40, 1, -40), site.ground.offset(40, 12, 40))) {
            if (site.world.getBlockEntity(new Vec3i(pos), TileMultiblock.class) != null) {
                parts.add(pos.immutable());
            }
        }
        return parts;
    }

    /** The manual places the blocks, the wrench turns them into the machine */
    static List<BlockPos> machine(GameTestHelper helper, Site site, Multiblock multiblock) {
        ItemStack manual = new ItemStack(IRItems.ITEM_MANUAL, 1);
        ItemManual.Data data = new ItemManual.Data(manual);
        data.multiblock = multiblock;
        data.write();
        site.move(0, 0);
        site.use(manual, site.ground);
        BlockPos start = null;
        for (BlockPos pos : BlockPos.betweenClosed(site.ground.offset(-40, 1, -40), site.ground.offset(40, 12, 40))) {
            if (!site.level.getBlockState(pos).isAir()) {
                start = pos.immutable();
                break;
            }
        }
        Site.check(start != null, multiblock.getName() + " has not been placed");
        site.use(new ItemStack(IRItems.ITEM_LARGE_WRENCH, 1), start);
        List<BlockPos> parts = machineParts(site);
        Site.check(parts.size() == multiblock.blueprint().size(), multiblock.getName() + ": " + parts.size() + " parts instead of " + multiblock.blueprint().size()
                + ", needs " + multiblock.blueprint().values().stream().map(ItemStack::toString).distinct().toList()
                + ", clicked on " + site.level.getBlockState(start) + " = " + site.world.getItemStack(new Vec3i(start)));
        return parts;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void allMachinesCanBeBuilt(GameTestHelper helper) {
        for (Multiblock multiblock : MultiblockRegistry.registered()) {
            Site site = new Site(helper, 45, 45);
            List<BlockPos> parts = machine(helper, site, multiblock);
            Site.check(site.player.gameMode.destroyBlock(parts.getFirst()), "Not broken");
            int left = machineParts(site).size();
            Site.check(left == 0, multiblock.getName() + ": " + left + " parts are left");
        }
        helper.succeed();
    }

    /** Insert one item from above, the way other mods and hoppers do it */
    private static int insert(Site site, BlockPos pos, net.minecraft.world.item.ItemStack stack) {
        //? if >=1.16 {
        Storage<ItemVariant> items = ItemStorage.SIDED.find(site.level, pos, Direction.UP);
        if (items == null) {
            return 0;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            int inserted = (int) items.insert(ItemVariant.of(stack), 1, transaction);
            transaction.commit();
            return inserted;
        }
        //?} else {
        /*net.minecraft.world.Container container = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(site.level, pos);
        if (container == null) {
            return 0;
        }
        net.minecraft.world.item.ItemStack one = stack.copy();
        one.setCount(1);
        return net.minecraft.world.level.block.entity.HopperBlockEntity.addItem(null, container, one, Direction.UP).isEmpty() ? 1 : 0;
        *///?}
    }

    /** How many of these items could be taken from above */
    private static long extractable(Site site, BlockPos pos, net.minecraft.world.item.Item item) {
        //? if >=1.16 {
        Storage<ItemVariant> items = ItemStorage.SIDED.find(site.level, pos, Direction.UP);
        if (items == null) {
            return 0;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            return items.extract(ItemVariant.of(item), 64, transaction);
        }
        //?} else {
        /*net.minecraft.world.Container container = net.minecraft.world.level.block.entity.HopperBlockEntity.getContainerAt(site.level, pos);
        long found = 0;
        if (container instanceof net.minecraft.world.WorldlyContainer sided) {
            for (int slot : sided.getSlotsForFace(Direction.UP)) {
                net.minecraft.world.item.ItemStack stack = sided.getItem(slot);
                if (stack.getItem() == item && sided.canTakeItemThroughFace(slot, stack, Direction.UP)) {
                    found += stack.getCount();
                }
            }
        }
        return found;
        *///?}
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void plateRollerWorks(GameTestHelper helper) {
        Site site = new Site(helper, 45, 45);
        List<BlockPos> parts = machine(helper, site, MultiblockRegistry.get(PlateRollerMultiblock.NAME));
        ItemStack result = new ItemStack(Items.IRON_INGOT.getDefaultInstance());
        int inserted = 0;
        for (BlockPos pos : parts) {
            site.world.getBlockEntity(new Vec3i(pos), TileMultiblock.class).setCraftItem(result);
            inserted += insert(site, pos, IRFuzzy.steelBlockOrFallback().example().internal());
        }
        Site.check(inserted == 1, "Inserted " + inserted);
        helper.onEachTick(() -> {
            for (BlockPos pos : parts) {
                //? if >=1.17 {
                EnergyStorage energy = EnergyStorage.SIDED.find(site.level, pos, Direction.UP);
                if (energy != null) {
                    try (Transaction transaction = Transaction.openOuter()) {
                        energy.insert(1000, transaction);
                        transaction.commit();
                    }
                }
                //?} else {
                /*net.minecraft.world.level.block.entity.BlockEntity energy = site.level.getBlockEntity(pos);
                if (team.reborn.energy.Energy.valid(energy)) {
                    team.reborn.energy.Energy.of(energy).side(team.reborn.energy.EnergySide.UP).insert(1000);
                }
                *///?}
            }
        });
        helper.succeedWhen(() -> {
            long extracted = 0;
            for (BlockPos pos : parts) {
                extracted += extractable(site, pos, Items.IRON_INGOT);
            }
            StringBuilder state = new StringBuilder();
            for (BlockPos pos : parts) {
                TileMultiblock tile = site.world.getBlockEntity(new Vec3i(pos), TileMultiblock.class);
                if (tile.getContainer().getSlotCount() > 0 || tile.getCraftProgress() > 0 || tile.getEnergy(null) != null) {
                    state.append(pos.subtract(site.ground).toShortString()).append(" progress ").append(tile.getCraftProgress())
                            .append(" energy ").append(tile.getEnergy(null) == null ? "-" : tile.getEnergy(null).getCurrent())
                            .append(" item ").append(tile.getContainer().getSlotCount() > 0 ? tile.getContainer().get(0).toString() : "-").append("; ");
                }
            }
            Site.check(extracted > 0, "Nothing crafted: " + state);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void switchCanBeForced(GameTestHelper helper) {
        Site site = new Site(helper, 45, 45);
        site.track(0, 0, s -> {
            s.type = TrackItems.SWITCH;
            s.length = 20;
        });
        ItemStack key = new ItemStack(IRItems.ITEM_SWITCH_KEY, 1);
        site.use(key, site.ground.offset(1, 1, 0));
        TileRail parent = site.rail(1, 1, 0).findSwitchParent();
        Site.check(parent != null, "Not a switch");
        Site.check(parent.info.switchForced != SwitchState.NONE, "Not forced");
        helper.succeed();
    }

    /** Which way a car takes on a switch */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void switchLeadsToTheSide(GameTestHelper helper) {
        for (SwitchState state : new SwitchState[]{SwitchState.STRAIGHT, SwitchState.TURN}) {
            Site site = new Site(helper, 140, 60);
            site.track(0, 0, s -> s.length = 40);
            site.track(40, 0, s -> {
                s.type = TrackItems.SWITCH;
                s.length = 40;
                s.degrees = 45;
            });
            site.rail(42, 1, 0).setSwitchForced(state);
            LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 10, 0);
            StockTests.drive(helper, loco, 0.6f);
            double z = loco.getPosition().z;
            helper.onEachTick(() -> {
                if (loco.getPosition().x > 62) {
                    loco.setThrottle(0);
                    loco.setTrainBrake(1);
                }
            });
            helper.runAfterDelay(500, () -> {
                double side = Math.abs(loco.getPosition().z - z);
                Site.check(loco.getPosition().x > 55, state + ": only at " + loco.getPosition().x);
                Site.check(state == SwitchState.TURN ? side > 1 : side < 0.1, state + ": " + side + " m to the side");
            });
        }
        helper.runAfterDelay(501, helper::succeed);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void tablesMove(GameTestHelper helper) {
        List<TileRail> tables = new ArrayList<>();
        for (TrackItems type : new TrackItems[]{TrackItems.TURNTABLE, TrackItems.TRANSFERTABLE}) {
            Site site = new Site(helper, 45, 45);
            site.track(0, 0, s -> {
                s.type = type;
                s.length = 10;
                s.railBedFill = new ItemStack(Items.DIRT.getDefaultInstance());
                s.transfertableEntryCount = 4;
                s.transfertableEntrySpacing = 3;
            });
            BlockPos far = null;
            TileRail table = null;
            for (BlockPos pos : BlockPos.betweenClosed(site.ground.offset(-10, 0, -40), site.ground.offset(45, 3, 40))) {
                if (site.world.getBlockEntity(new Vec3i(pos), TileRail.class) != null) {
                    table = site.world.getBlockEntity(new Vec3i(pos), TileRail.class);
                }
                if ((far == null || type == TrackItems.TURNTABLE) && site.rail(pos.getX(), pos.getY() - site.ground.getY(), pos.getZ() - site.ground.getZ()) != null) {
                    far = pos.immutable();
                }
            }
            Site.check(table != null, "No " + type);
            Site.check(table.info.tablePos == 0, type + " starts at " + table.info.tablePos);
            site.use(new ItemStack(IRItems.ITEM_LARGE_WRENCH, 1), far);
            tables.add(table);
        }
        helper.succeedWhen(() -> {
            for (TileRail table : tables) {
                Site.check(table.info.tablePos != 0, table.info.settings.type + " does not move");
            }
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200)
    public void boilerHeatsUp(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveSteam loco = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/locomotives/cooke_mogul.json", LocomotiveSteam.class, 25, 0);
        int filled = loco.theTank.fill(new FluidStack(Fluid.WATER, 100000), TransferContext.EXECUTE);
        Site.check(filled > 0, "No water");
        ItemStack coal = new ItemStack(Items.COAL_BLOCK.getDefaultInstance());
        coal.setCount(64);
        for (int slot = 2; slot < loco.cargoItems.getSlotCount(); slot++) {
            loco.cargoItems.set(slot, coal.copy());
        }
        float start = loco.getBoilerTemperature();
        helper.succeedWhen(() -> {
            Site.check(loco.getBurnTime().values().stream().anyMatch(time -> time > 0), "No fire");
            Site.check(loco.getBoilerTemperature() > start + 20, "Boiler at " + loco.getBoilerTemperature() + ", started with " + start);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void cargoSurvivesSaving(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        Freight car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, Freight.class, 10, 0);
        FreightTank tank = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/tank/tank_us2.json", FreightTank.class, 35, 0);
        car.cargoItems.set(3, new ItemStack(Items.DIAMOND.getDefaultInstance()));
        int filled = tank.theTank.fill(new FluidStack(Fluid.WATER, 5000), TransferContext.EXECUTE);
        Site.check(filled == 5000, "Filled " + filled);

        Freight loadedCar = StockTests.reload(helper, site, car, Freight.class);
        Site.check(loadedCar.cargoItems.get(3).internal().getItem() == Items.DIAMOND, "Cargo is lost: " + loadedCar.cargoItems.get(3));
        FreightTank loadedTank = StockTests.reload(helper, site, tank, FreightTank.class);
        Site.check(loadedTank.theTank.getContents().getAmount() == 5000, "Fluid is lost: " + loadedTank.theTank.getContents().getAmount());
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void onlyWritingAttachesTags(GameTestHelper helper) {
        net.minecraft.world.item.ItemStack plain = Items.IRON_INGOT.getDefaultInstance();
        ItemStack stack = new ItemStack(plain.copy());
        Site.check(!stack.getTagCompound().hasKey("a"), "Unknown value");
        Site.check(net.minecraft.world.item.ItemStack.matches(plain, stack.internal()), "Reading changes the stack");
        Site.check(net.minecraft.world.item.ItemStack.matches(plain, stack.copy().internal()), "Copying changes the stack");
        stack.getTagCompound().setInteger("a", 1);
        stack.getTagCompound().setInteger("b", 2);
        ItemStack copy = stack.copy();
        copy.getTagCompound().setInteger("a", 3);
        Site.check(stack.getTagCompound().getInteger("a") == 1 && stack.getTagCompound().getInteger("b") == 2, "Written values are lost");
        Site.check(copy.getTagCompound().getInteger("a") == 3 && copy.getTagCompound().getInteger("b") == 2, "Copy differs");
        ItemStack loaded = new ItemStack(stack.toTag());
        Site.check(loaded.equals(stack), "Differs after loading");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void scriptsControlStock(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 25, 0);
        Globals globals = ((EntityScriptableRollingStock) loco).getGlobals();
        globals.load("""
                IR.setThrottle(0.5)
                IR.setTag("test")
                result = string.format("%.2f %d %s %5.1f", IR.getThrottle(), 7, IR.getTag(""), 3.14159)
                sum = 0
                for i, v in ipairs({1, 2, 3}) do sum = sum + v end
                """, "test").call();
        Site.check(Math.abs(loco.getThrottle() - 0.5) < 0.01, "Throttle " + loco.getThrottle());
        String result = globals.get("result").tojstring();
        Site.check(result.equals("0.50 7 test   3.1"), "Result: " + result);
        Site.check(globals.get("sum").toint() == 6, "Sum " + globals.get("sum"));
        helper.succeed();
    }

    /** Every name comes from the documentation in lua-api */
    @GameTest(template = EMPTY_STRUCTURE)
    public void documentedLuaWorks(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveSteam loco = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/locomotives/cooke_mogul.json", LocomotiveSteam.class, 25, 0);
        loco.setBoilerTemperature(100);
        loco.setBoilerPressureBar(5);
        Globals globals = ((EntityScriptableRollingStock) loco).getGlobals();
        globals.load("""
                local a = vec.new(1, 2, 3)
                local b = a.add(vec.new(1, 1, 1)).scale(2)
                assert(b.x == 4 and b.y == 6 and b.z == 8, b.toString())
                assert(a.x == 1, "add changes the vector")
                assert(a.type == "vec" and a.dotProduct(b) == 40 and vec.new(3, 4, 0).length() == 5)
                assert(math.abs(vec.new(0, 0, 9).normalize().z - 1) < 0.001)
                assert(math.abs(vec.new(0, 0, 1).rotateYaw(90).x - 1) < 0.001)
                assert(vec.new(1, 0, 0).crossProduct(vec.new(0, 1, 0)).equals(vec.new(0, 0, 1)))
                local count = 0
                for _ in pairs(a) do count = count + 1 end
                assert(count == 3, "vector has " .. count .. " entries")

                assert(IR.getSpeed() == 0 and IR.getSpeed("mph") == 0)
                assert(math.abs(IR.getTemperature() - 100) < 0.01 and math.abs(IR.getTemperature("kelvin") - 373.15) < 0.01)
                assert(math.abs(IR.getBoilerTemp() - 100) < 0.01, "getBoilerTemp " .. IR.getBoilerTemp())
                assert(math.abs(IR.getBoilerPressure("bar") - 5) < 0.01 and IR.getBoilerPressure() < 1)
                assert(type(IR.getTag()) == "string")
                IR.setBrakeCylinderRate(0.5)
                assert(math.abs(IR.setBrakeCylinderRate() - 0.5) < 0.01)
                assert(IR.getStat("speed") ~= nil and IR.getStat("speed", 1) ~= nil)

                local pos = IR.getStockPosition()
                assert(World.getSkyLightAt(pos.add(vec.new(0, 5, 0))) >= 0 and World.getBlockLightAt(pos) >= 0)
                Event.registerEvent("test", function(value) received = value end)
                Event.triggerEvent("test", 42)
                assert(received == 42, "event")
                assert(type(wait) == "function")
                """, "test").call();
        helper.succeed();
    }

    /** Rail beds are blocks cut in half. Every closed body needs a new top, also with an overlay on its sides like grass */
    @GameTest(template = FabricGameTest.EMPTY_STRUCTURE)
    public void cutBlocksAreClosed(GameTestHelper helper) {
        Site.check(caps(sides(0)) == 1, "Block: " + caps(sides(0)));
        List<Polygon> overlay = new ArrayList<>();
        for (Polygon side : sides(0)) {
            overlay.add(side);
            overlay.add(side.copy());
        }
        Site.check(caps(overlay) == 1, "Block with overlay: " + caps(overlay));
        // The order in memory must not matter
        for (int i = 0; i < 200; i++) {
            List<Polygon> neighbours = sides(i % 2);
            neighbours.addAll(sides(1 - i % 2));
            int caps = caps(neighbours);
            Site.check(caps == 2, "Two blocks side by side, try " + i + ": " + caps);
        }
        helper.succeed();
    }

    private static List<Polygon> sides(int x) {
        double[][] corners = {{x, 0}, {x + 1, 0}, {x + 1, 1}, {x, 1}};
        List<Polygon> sides = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double[] a = corners[i];
            double[] b = corners[(i + 1) % 4];
            List<ClipVertex> vertices = new ArrayList<>();
            for (double[] v : new double[][]{{a[0], 0, a[1]}, {a[0], 1, a[1]}, {b[0], 1, b[1]}, {b[0], 0, b[1]}}) {
                vertices.add(new ClipVertex(new Vec3d(v[0], v[1], v[2]), 0, 0, -1, 0, (byte) 0, (byte) 0, (byte) 0));
            }
            sides.add(new Polygon(vertices, new Vec3d(b[1] - a[1], 0, a[0] - b[0])));
        }
        return sides;
    }

    /** How many faces close the cut */
    private static int caps(List<Polygon> polygons) {
        int[] caps = {0};
        MeshPlaneCutter.cut(polygons, new Plane(new Vec3d(0, 0.1, 0), new Vec3d(0, -1, 0)), new PrimitiveAdapter<Polygon, Object>() {
            @Override
            public Polygon toPolygon(Polygon primitive) {
                return primitive;
            }

            @Override
            public List<Polygon> fromPrimitive(Polygon polygon, Polygon primitive) {
                return List.of(polygon);
            }

            @Override
            public List<Polygon> fromTemplate(Polygon polygon, Object template) {
                caps[0]++;
                return List.of(polygon);
            }

            @Override
            public Object createTemplate(List<Polygon> primitives, Plane plane) {
                return this;
            }

            @Override
            public void prepareCap(Polygon polygon, Plane plane, Object template) {
            }
        });
        return caps[0];
    }

    /** A modified client can send anything, even for stock that it can not reach */
    @GameTest(template = EMPTY_STRUCTURE)
    public void textFieldPacketIsChecked(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 25, 0);
        String name = "TEXTFIELD_TEST";
        TextFieldConfig original = new TextFieldConfig(name, 64, 8, config -> config.setText("old").setFilter(List.of("old", "new", "100-200")).setLinked(List.of()));
        loco.textFields.put(name, original);
        TextFieldConfig wanted = new TextFieldConfig(original).setText("new").setAlign(TextFieldConfig.Align.CENTER).setScale(2).setColor(RGBA.fromHex("#ff0000"));
        Runnable unchanged = () -> Site.check(loco.textFields.size() == 1 && loco.textFields.get(name).equals(original) && original.getText().equals("old"), "Changed to " + loco.textFields.get(name).getText());

        Player.PermissionAction before = Permissions.LOCOMOTIVE_CONTROL;
        Permissions.LOCOMOTIVE_CONTROL = Player.registerAction("immersiverailroading.test.operator", "Only for operators", true);
        try {
            Site.check(!new Player(site.player).hasPermission(Permissions.LOCOMOTIVE_CONTROL), "Player has the permission");
            PacketCalls.receive(new TextFieldPacket(loco, wanted), site.player);
        } finally {
            Permissions.LOCOMOTIVE_CONTROL = before;
        }
        unchanged.run();

        site.move(80, 0);
        PacketCalls.receive(new TextFieldPacket(loco, wanted), site.player);
        unchanged.run();

        // None of these may throw anything
        site.move(25, 0);
        PacketCalls.receive(new TextFieldPacket(loco, new TextFieldConfig(wanted).setObject("TEXTFIELD_OTHER")), site.player);
        PacketCalls.receive(new TextFieldPacket(loco, new TextFieldConfig(wanted).setText("forbidden")), site.player);
        PacketCalls.receive(new TextFieldPacket(loco, new TextFieldConfig(wanted).setFont(new Identifier("minecraft", "textures/font/unknown.png"))), site.player);
        PacketCalls.receive(new TextFieldPacket(loco, new TextFieldConfig(wanted).setGap(100000)), site.player);
        PacketCalls.receive(new TextFieldPacket(loco, new TextFieldConfig(wanted).setScale(Float.NaN)), site.player);
        PacketCalls.receive(new TextFieldPacket(loco, wanted), site.player, data -> data.remove("stock"));
        PacketCalls.receive(new TextFieldPacket(loco, wanted), site.player, data -> data.remove("config"));
        PacketCalls.receive(new TextFieldPacket(loco, wanted), site.player, data -> data.set("config", data.get("config").setString("color", "red")));
        unchanged.run();

        // What belongs to the model stays as it is
        PacketCalls.receive(new TextFieldPacket(loco, new TextFieldConfig(wanted).setFilter(List.of("anything")).setNumberPlate(true)), site.player);
        TextFieldConfig changed = loco.textFields.get(name);
        Site.check(changed.getText().equals("new") && changed.getAlign() == TextFieldConfig.Align.CENTER && changed.getScale() == 2 && changed.getColor().toString().equals("#FF0000"), "Not changed by a player who may do it");
        Site.check(changed.getFilterAsList().size() == 103 && !changed.isNumberPlate(), "Filter is changed");
        helper.succeed();
    }

    /** The player may have left the vehicle before the key arrives */
    @GameTest(template = EMPTY_STRUCTURE)
    public void keyPacketWithoutVehicleIsIgnored(GameTestHelper helper) {
        Site site = new Site(helper, 10, 5);
        PacketCalls.receive(new KeyPressPacket(KeyTypes.THROTTLE_UP, null), site.player);
        PacketCalls.receive(new KeyPressPacket(null, null), site.player);
        PacketCalls.receive(new KeyPressPacket(KeyTypes.THROTTLE_UP, java.util.UUID.randomUUID()), site.player);
        helper.succeed();
    }

    /** Scripts come with resource packs, so they may not get to files and programs of the computer */
    @GameTest(template = EMPTY_STRUCTURE)
    public void scriptsCanNotLeaveTheGame(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 25, 0);
        Globals globals = ((EntityScriptableRollingStock) loco).getGlobals();
        globals.load("""
                for _, lib in ipairs({os, require("os"), package.loaded.os}) do
                    for _, name in ipairs({"execute", "remove", "rename", "exit", "getenv", "tmpname", "setlocale"}) do
                        assert(lib[name] == nil, "os." .. name)
                    end
                    assert(lib.time() > 0 and lib.clock() >= 0 and type(lib.date()) == "string" and lib.difftime(3, 1) == 2)
                end
                for _, name in ipairs({"dofile", "loadfile", "io", "luajava", "debug"}) do
                    assert(_G[name] == nil and package.loaded[name] == nil, name)
                end
                assert(package.loadlib == nil and package.searchpath == nil)
                package.path = "?;?.lua;assets/immersiverailroading/gametest/?.lua"
                for _, name in ipairs({"io", "luajava", "debug", "track", "org.luaj.vm2.lib.jse.LuajavaLib", "org.luaj.vm2.lib.jse.JseIoLib", "org.luaj.vm2.lib.jse.JseOsLib"}) do
                    assert(not pcall(require, name), "require " .. name)
                end
                package.preload.own = function() return {value = 42} end
                assert(require("own").value == 42 and require("own") == require("own"))
                assert(load("return 1 + 1")() == 2)
                """, "test").call();
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void scriptsSetPerformance(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 25, 0);
        Globals globals = ((EntityScriptableRollingStock) loco).getGlobals();
        globals.load("""
                function near(type, expected)
                    local value = IR.getPerformance(type)
                    assert(math.abs(value / expected - 1) < 0.001, type .. " is " .. value .. " instead of " .. expected)
                end
                -- Writing what was read changes nothing
                for _, type in ipairs({"watt", "horsepower", "tractive_effort_lbf", "traction", "max_speed_kmh"}) do
                    local before = IR.getPerformance(type)
                    assert(before > 0, type)
                    IR.setPerformance(type, before)
                    near(type, before)
                end
                """, "test").call();
        double watt = loco.getDefinition().getWatt(loco.gauge);
        double newton = loco.getDefinition().getStartingTractionNewtons(loco.gauge);
        checkPerformance(loco, watt, newton);
        globals.load("IR.setPerformance('watt', 1000000) near('watt', 1000000) near('horsepower', 1341.02)", "test").call();
        checkPerformance(loco, 1000000, newton);
        globals.load("IR.setPerformance('horsepower', 2000) near('horsepower', 2000) near('watt', 1491402)", "test").call();
        checkPerformance(loco, 1491402, newton);
        globals.load("IR.setPerformance('tractive_effort_lbf', 50000) near('tractive_effort_lbf', 50000) near('traction', 222411)", "test").call();
        checkPerformance(loco, 1491402, 222411);
        globals.load("IR.setPerformance('traction', 100000) near('traction', 100000) near('tractive_effort_lbf', 22480.9)", "test").call();
        checkPerformance(loco, 1491402, 100000);
        helper.succeed();
    }

    private static void checkPerformance(LocomotiveDiesel loco, double watt, double newton) {
        float power = loco.getDefinition().getScriptedWatt(loco.gauge, loco);
        float horsepower = loco.getDefinition().getScriptedHorsePower(loco.gauge, loco);
        float traction = loco.getDefinition().getScriptedStartingTractionNewtons(loco.gauge, loco);
        Site.check(Math.abs(power / watt - 1) < 0.001, power + " W instead of " + watt);
        Site.check(Math.abs(horsepower / (watt / 745.7) - 1) < 0.001, horsepower + " hp instead of " + watt / 745.7);
        Site.check(Math.abs(traction / newton - 1) < 0.001, traction + " N instead of " + newton);
    }

    /** Only the slots for fuel count, not those for water and sand */
    @GameTest(template = EMPTY_STRUCTURE)
    public void steamUseFitsTheFirebox(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveSteam loco = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/locomotives/cooke_mogul.json", LocomotiveSteam.class, 25, 0);
        MovementTests.whenTicking(helper, loco, () -> {
            loco.theTank.fill(new FluidStack(Fluid.WATER, 100000), TransferContext.EXECUTE);
            loco.setReverser(1);
            // Other tests that run at the same time switch it off
            boolean fuelRequired = Config.ConfigBalance.FuelRequired;
            Config.ConfigBalance.FuelRequired = true;
            double idle = pressureAfterTick(loco, 0);
            double driving = pressureAfterTick(loco, 1);
            Config.ConfigBalance.FuelRequired = fuelRequired;
            // Energy of a ninth of a block of coal, burned in 1600 ticks, and 20 % less for the loss of heat
            double perSlot = 30000 / 9.0 * 0.958 / 3968 / 1600 * Config.ConfigBalance.locoHeatTimeScale / (loco.getTankCapacity().MilliBuckets() / 1000.0) * 0.8;
            double slots = (idle - driving) / perSlot;
            int firebox = loco.getDefinition().getInventorySize(loco.gauge);
            Site.check(Math.abs(slots - firebox) < 0.1, "Uses steam for " + slots + " slots instead of " + firebox);
            helper.succeed();
        });
    }

    private static double pressureAfterTick(LocomotiveSteam loco, float throttle) {
        loco.setThrottle(throttle);
        loco.setBoilerTemperature(100);
        loco.setBoilerPressureBar(8);
        loco.onTick();
        return loco.getBoilerPressureBar() * PressureDisplayType.BarToPsi;
    }

    /** Stock with sounds of its own in "file" does not play the ones of steam locomotives in addition */
    @GameTest(template = EMPTY_STRUCTURE)
    public void ownSoundsReplaceSteamSounds(GameTestHelper helper) throws Exception {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        LocomotiveSteam loco = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/locomotives/cooke_mogul.json", LocomotiveSteam.class, 25, 0);
        LocomotiveSteamDefinition plain = loco.getDefinition();
        Site.check(plain.idle != null && plain.chuff != null && plain.pressure != null && plain.cylinder_drain != null, "Usual sounds are missing");

        DataBlock file = JSON.parse(new ByteArrayInputStream("{\"sounds\": {\"file\": \"immersiverailroading:gametest/sounds.json\"}}".getBytes(StandardCharsets.UTF_8)));
        LocomotiveSteamDefinition own = new LocomotiveSteamDefinition(plain.defID, new MergedBlocks(DataBlock.load(new Identifier("immersiverailroading", plain.defID)), file));
        Site.check(own.idle == null && own.chuff == null && own.pressure == null && own.cylinder_drain == null, "Usual sounds are still there");
        Site.check(own.bell != null, "Bell is gone");

        // What the parts of the model do with a sound that does not exist
        ISound silent = loco.createSound(own.chuff, false, 40, () -> 1f);
        silent.setVolume(1);
        silent.setPitch(1);
        silent.play(loco.getPosition());
        silent.setPosition(loco.getPosition());
        silent.setVelocity(loco.getVelocity());
        Site.check(!silent.isPlaying(), "Plays nothing");
        silent.stop();
        helper.succeed();
    }

    private static List<Readouts> readouts(GuiBuilder overlay) {
        List<Readouts> found = new ArrayList<>();
        try {
            Field readout = GuiBuilder.class.getDeclaredField("readout");
            Field elements = GuiBuilder.class.getDeclaredField("elements");
            readout.setAccessible(true);
            elements.setAccessible(true);
            if (readout.get(overlay) != null) {
                found.add((Readouts) readout.get(overlay));
            }
            for (Object element : (List<?>) elements.get(overlay)) {
                found.addAll(readouts((GuiBuilder) element));
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return found;
    }

    private static void checkBrakes(EntityRollingStockDefinition car) {
        List<Readouts> readouts = readouts(car.getOverlay());
        Site.check(readouts.contains(Readouts.INDEPENDENT_BRAKE) == car.hasIndependentBrake(), car.defID + " shows " + readouts);
        Site.check(readouts.contains(Readouts.HAND_BRAKE) == car.hasHandBrake(), car.defID + " shows " + readouts);
        Site.check(readouts.contains(Readouts.BRAKE_CYLINDER_PRESSURE), car.defID + " shows " + readouts);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void overlayShowsTheBrakesOfCars(GameTestHelper helper) throws Exception {
        int independent = 0;
        int handOnly = 0;
        for (EntityRollingStockDefinition car : DefinitionManager.getDefinitions()) {
            if (car instanceof LocomotiveDefinition || car instanceof HandCarDefinition) {
                continue;
            }
            checkBrakes(car);
            if (car.hasIndependentBrake()) {
                independent++;
            } else {
                handOnly++;
            }
        }
        Site.check(independent >= 8 && handOnly > 0, independent + " cars with an independent brake, " + handOnly + " without");

        DataBlock noHandBrake = JSON.parse(new ByteArrayInputStream("{\"properties\": {\"hand_brake\": false}}".getBytes(StandardCharsets.UTF_8)));
        checkBrakes(new CarFreightDefinition(StockTests.BOXCAR, new MergedBlocks(DataBlock.load(new Identifier("immersiverailroading", StockTests.BOXCAR)), noHandBrake)));
        helper.succeed();
    }
}
