package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.CarPassenger;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType;
import cam72cam.immersiverailroading.entity.Freight;
import cam72cam.immersiverailroading.entity.FreightTank;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.gui.RailAugmentGUI;
import cam72cam.immersiverailroading.items.ItemRailAugment;
import cam72cam.immersiverailroading.library.Augment;
import cam72cam.immersiverailroading.library.CouplerAugmentMode;
import cam72cam.immersiverailroading.library.Gauge;
import cam72cam.immersiverailroading.library.LocoControlMode;
import cam72cam.immersiverailroading.library.Permissions;
import cam72cam.immersiverailroading.library.StockDetectorMode;
import cam72cam.immersiverailroading.model.part.Door;
import cam72cam.immersiverailroading.registry.LuaAugmentDefinition;
import cam72cam.immersiverailroading.tile.TileRailBase;
import cam72cam.mod.entity.Player;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.fluid.FluidStack;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.net.PacketCalls;
import cam72cam.mod.platform.Platform;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.resource.TransferContext;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import net.minecraft.util.math.BlockPos;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.ChestBlockEntity;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** Special pieces of track below standing stock */
public class AugmentTests implements FabricGameTest {
    private static final int X = 25;
    private static final String TANK = "rolling_stock/tank/tank_us2.json";

    private static TileRailBase augment(GameTestHelper helper, Site site, int x, Augment augment) {
        ItemStack stack = new ItemStack(IRItems.ITEM_AUGMENT, 1);
        ItemRailAugment.Data data = new ItemRailAugment.Data(stack);
        data.augment = augment;
        data.gauge = Gauge.standard();
        data.write();
        site.move(x, 0);
        site.use(stack, site.ground.add(x, 1, 0));
        TileRailBase rail = site.rail(x, 1, 0);
        Site.check(rail != null && rail.getAugment() == augment, "No augment " + augment);
        return rail;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void detectorGivesRedstone(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        augment(helper, site, X, Augment.DETECTOR);
        augment(helper, site, 80, Augment.DETECTOR);
        site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, Freight.class, X, 0);
        helper.runAfterDelay(40, () -> {
            BlockPos below = site.ground.add(X, 0, 0);
            BlockPos away = site.ground.add(80, 0, 0);
            Site.check(site.level.getReceivedRedstonePower(below) == 15, "Signal below stock " + site.level.getReceivedRedstonePower(below));
            Site.check(site.level.getReceivedRedstonePower(away) == 0, "Signal without stock " + site.level.getReceivedRedstonePower(away));
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void controlTrackSetsThrottle(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        augment(helper, site, X, Augment.LOCO_CONTROL);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, X, 0);
        site.level.setBlockState(site.ground.add(X, 0, 0), Blocks.REDSTONE_BLOCK.getDefaultState());
        helper.runAfterDelay(40, () -> {
            Site.check(loco.getThrottle() > 0.9, "Throttle " + loco.getThrottle());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void itemsAreLoadedAndUnloaded(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        BlockPos chestPos = site.ground.add(X, 0, 0);
        site.level.setBlockState(chestPos, Blocks.CHEST.getDefaultState());
        ((ChestBlockEntity) site.level.getBlockEntity(chestPos)).setInvStack(4, new net.minecraft.item.ItemStack(Items.COAL, 40));
        TileRailBase rail = augment(helper, site, X, Augment.ITEM_LOADER);
        Freight car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, Freight.class, X, 0);
        helper.runAfterDelay(60, () -> {
            Site.check(count(car) == 40 && ((ChestBlockEntity) site.level.getBlockEntity(chestPos)).isEmpty(), "Loaded " + count(car));
            rail.setAugment(Augment.ITEM_UNLOADER);
        });
        helper.runAfterDelay(120, () -> {
            Site.check(count(car) == 0, "Not unloaded: " + count(car));
            ChestBlockEntity chest = (ChestBlockEntity) site.level.getBlockEntity(chestPos);
            int coal = java.util.stream.IntStream.range(0, chest.getInvSize()).mapToObj(chest::getInvStack).filter(stack -> stack.getItem() == Items.COAL).mapToInt(net.minecraft.item.ItemStack::getCount).sum();
            Site.check(coal == 40, "Coal is lost");
            helper.succeed();
        });
    }

    private static int count(Freight car) {
        int count = 0;
        for (int i = 0; i < car.cargoItems.getSlotCount(); i++) {
            count += car.cargoItems.get(i).getCount();
        }
        return count;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void waterIsUnloaded(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        TileRailBase rail = augment(helper, site, X, Augment.FLUID_UNLOADER);
        FreightTank tank = site.stock(IRItems.ITEM_ROLLING_STOCK, TANK, FreightTank.class, X, 0);
        tank.theTank.fill(new FluidStack(Fluid.WATER, 5000), TransferContext.EXECUTE);
        BlockPos cauldron = site.ground.add(X, 0, 0);
        site.level.setBlockState(cauldron, Blocks.CAULDRON.getDefaultState());
        helper.runAfterDelay(60, () -> {
            Site.check(tank.theTank.getContents().getAmount() < 5000, "Tank is still full, track " + rail.getAugment());
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void computersUseTracks(GameTestHelper helper) {
        if (!Platform.isModLoaded("computercraft")) {
            helper.succeed();
            return;
        }
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        augment(helper, site, X, Augment.DETECTOR);
        TileRailBase control = augment(helper, site, X + 2, Augment.LOCO_CONTROL);
        Augment.Properties properties = Augment.Properties.empty();
        properties.locoControlMode = LocoControlMode.COMPUTER;
        control.setAugmentProperties(properties);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, X, 0);
        BlockPos detectorPos = site.ground.add(X, 1, 0);
        BlockPos controlPos = site.ground.add(X + 2, 1, 0);
        helper.runAfterDelay(40, () -> {
            helper.succeed();
        });
    }

    private static Augment.Properties properties(Consumer<Augment.Properties> change) {
        Augment.Properties properties = Augment.Properties.empty();
        change.accept(properties);
        return properties;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void couplerTrackReleasesCouplers(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        TileRailBase rail = augment(helper, site, X, Augment.COUPLER);
        rail.setAugmentProperties(properties(p -> p.couplerAugmentMode = CouplerAugmentMode.DISENGAGED));
        Freight car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, Freight.class, X, 0);
        helper.runAfterDelay(40, () -> {
            for (CouplerType coupler : CouplerType.values()) {
                Site.check(!car.isCouplerEngaged(coupler), coupler + " is still engaged");
            }
            rail.setAugmentProperties(properties(p -> p.couplerAugmentMode = CouplerAugmentMode.ENGAGED));
        });
        helper.runAfterDelay(80, () -> {
            for (CouplerType coupler : CouplerType.values()) {
                Site.check(car.isCouplerEngaged(coupler), coupler + " is not engaged again");
            }
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void actuatorOpensDoors(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        augment(helper, site, X, Augment.ACTUATOR);
        CarPassenger car = site.stock(IRItems.ITEM_ROLLING_STOCK, "rolling_stock/passenger/p70coach1.json", CarPassenger.class, X, 0);
        List<? extends Door<?>> doors = car.getDefinition().getModel().getDoors().stream().filter(door -> door.type == Door.Types.EXTERNAL).toList();
        Site.check(!doors.isEmpty(), "Car has no doors");
        BlockPos below = site.ground.add(X, 0, 0);
        helper.runAfterDelay(20, () -> {
            Site.check(doors.stream().noneMatch(door -> door.isOpen(car)), "Open without a signal");
            site.level.setBlockState(below, Blocks.REDSTONE_BLOCK.getDefaultState());
        });
        helper.runAfterDelay(60, () -> {
            Site.check(doors.stream().allMatch(door -> door.isOpen(car)), "Doors are closed");
            site.level.setBlockState(below, Blocks.STONE.getDefaultState());
        });
        helper.runAfterDelay(100, () -> {
            Site.check(doors.stream().noneMatch(door -> door.isOpen(car)), "Doors are still open");
            helper.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void retarderBrakes(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        Freight car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, Freight.class, X, 0);
        List<Vec3i> track = List.of(new Vec3i(site.ground.add(X, 1, 0)));
        double before = car.getDirectFrictionNewtons(track);
        augment(helper, site, X, Augment.SPEED_RETARDER);
        double off = car.getDirectFrictionNewtons(track);
        site.level.setBlockState(site.ground.add(X, 0, 0), Blocks.REDSTONE_BLOCK.getDefaultState());
        double on = car.getDirectFrictionNewtons(track);
        Site.check(off == before, "Brakes without a signal: " + off + " instead of " + before);
        Site.check(Math.abs(on - before - car.getWeight() * 9.8) < 1, "Brakes with " + on + ", before " + before);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void scriptControlsTrack(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        augment(helper, site, X, Augment.LUA_SCRIPTER);
        BlockPos pos = site.ground.add(X, 1, 0);
        // The script is loaded together with the block, as after restarting the world
        TileRailBase rail = site.rail(X, 1, 0);
        rail.setSelectedScript(new RailAugmentGUI.ScriptDef("test", new Identifier("immersiverailroading", "gametest/track.lua")));
        NbtCompound saved = rail.internal.toNbt(new NbtCompound());
        rail.internal.fromNbt(saved);
        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, X, 0);
        helper.succeedWhen(() -> {
            Site.check(Math.abs(loco.getThrottle() - 0.25) < 0.01, "Throttle " + loco.getThrottle());
            Site.check(site.level.getReceivedRedstonePower(pos.down()) == 7, "Signal " + site.level.getReceivedRedstonePower(pos.down()));
        });
    }

    /** Runs this while only operators have the permission, which the player of a test is not */
    private static void withoutPermission(Site site, Runnable action) {
        Player.PermissionAction before = Permissions.AUGMENT_TRACK;
        Permissions.AUGMENT_TRACK = Player.registerAction("immersiverailroading.test.operator", "Only for operators", true);
        try {
            Site.check(!new Player(site.player).hasPermission(Permissions.AUGMENT_TRACK), "Player has the permission");
            action.run();
        } finally {
            Permissions.AUGMENT_TRACK = before;
        }
    }

    /** A modified client can send anything, even for a track that it can not reach */
    @GameTest(template = EMPTY_STRUCTURE)
    public void scriptPacketIsChecked(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        TileRailBase rail = augment(helper, site, X, Augment.LUA_SCRIPTER);
        TileRailBase plain = site.rail(X + 4, 1, 0);
        RailAugmentGUI.ScriptDef known = new RailAugmentGUI.ScriptDef("packet", new Identifier("immersiverailroading", "gametest/track.lua")).setAdditional(List.of("server.lua"));
        RailAugmentGUI.ScriptDef sent = new RailAugmentGUI.ScriptDef("packet", known.script).setAdditional(List.of("client.lua"));
        RailAugmentGUI.ScriptDef unknown = new RailAugmentGUI.ScriptDef("other", known.script);
        LuaAugmentDefinition.scriptDef.add(known);
        try {
            withoutPermission(site, () -> PacketCalls.receive(new TileRailBase.AugmentPacket(rail, sent), site.player));
            Site.check(rail.selectedScript == null, "Changed without the permission");

            site.move(X + 40, 0);
            PacketCalls.receive(new TileRailBase.AugmentPacket(rail, sent), site.player);
            Site.check(rail.selectedScript == null, "Changed from far away");

            site.move(X, 0);
            PacketCalls.receive(new TileRailBase.AugmentPacket(rail, unknown), site.player);
            Site.check(rail.selectedScript == null, "Changed to a script that the server does not offer");
            PacketCalls.receive(new TileRailBase.AugmentPacket(plain, sent), site.player);
            Site.check(plain.selectedScript == null, "Changed without the augment");

            // None of these may throw anything
            PacketCalls.receive(new TileRailBase.AugmentPacket(rail, null), site.player);
            PacketCalls.receive(new TileRailBase.AugmentPacket(rail, sent), site.player, data -> data.remove("pos"));
            TileRailBase.AugmentPacket nowhere = new TileRailBase.AugmentPacket(rail, sent);
            nowhere.pos = nowhere.pos.up(3);
            PacketCalls.receive(nowhere, site.player);
            Site.check(rail.selectedScript == null, "Changed by invalid data");

            PacketCalls.receive(new TileRailBase.AugmentPacket(rail, sent), site.player);
            Site.check(rail.selectedScript != null && rail.selectedScript.name.equals("packet"), "Not changed by a player who may do it");
            Site.check(rail.selectedScript.additional.equals(known.additional), "Modules come from the client: " + rail.selectedScript.additional);
        } finally {
            LuaAugmentDefinition.scriptDef.remove(known);
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void filterPacketIsChecked(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        TileRailBase rail = augment(helper, site, X, Augment.DETECTOR);
        Augment.Properties wanted = Augment.Properties.empty();
        wanted.positiveFilter = "wanted";
        wanted.stockDetectorMode = StockDetectorMode.SPEED;
        RailAugmentGUI.AugmentFilterChangePacket packet = new RailAugmentGUI.AugmentFilterChangePacket(rail.getPos(), wanted);
        Runnable unchanged = () -> Site.check("".equals(rail.getAugmentProperties().positiveFilter)
                && rail.getAugmentProperties().stockDetectorMode == StockDetectorMode.SIMPLE, "Changed to " + rail.getAugmentProperties().toNBT());

        withoutPermission(site, () -> PacketCalls.receive(packet, site.player));
        unchanged.run();
        site.move(X + 40, 0);
        PacketCalls.receive(packet, site.player);
        unchanged.run();

        // None of these may throw anything
        site.move(X, 0);
        PacketCalls.receive(packet, site.player, data -> data.set("properties", data.get("properties").setString("detector", "NONSENSE")));
        PacketCalls.receive(packet, site.player, data -> data.set("properties", data.get("properties").setString("positive", new String(new char[20000]).replace('\0', '('))));
        PacketCalls.receive(packet, site.player, data -> data.remove("properties"));
        PacketCalls.receive(packet, site.player, data -> data.remove("pos"));
        PacketCalls.receive(new RailAugmentGUI.AugmentFilterChangePacket(rail.getPos().up(3), wanted), site.player);
        unchanged.run();

        PacketCalls.receive(packet, site.player);
        Site.check("wanted".equals(rail.getAugmentProperties().positiveFilter) && rail.getAugmentProperties().stockDetectorMode == StockDetectorMode.SPEED, "Not changed by a player who may do it");
        helper.succeed();
    }
}
