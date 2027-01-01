package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRCommand;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.Freight;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.items.ItemRadioCtrlCard;
import cam72cam.immersiverailroading.items.ItemRailAugment;
import cam72cam.immersiverailroading.items.ItemRollingStock;
import cam72cam.immersiverailroading.items.ItemTrackExchanger;
import cam72cam.immersiverailroading.library.Augment;
import cam72cam.immersiverailroading.library.Gauge;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.immersiverailroading.multiblock.MultiblockRegistry;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.registry.LocomotiveDefinition;
import cam72cam.immersiverailroading.tile.TileMultiblock;
import cam72cam.immersiverailroading.tile.TileRail;
import cam72cam.immersiverailroading.tile.TileRailBase;
import cam72cam.mod.entity.Living;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.Fuzzy;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.text.PlayerMessage;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

/** Forbidden things do nothing, allowed ones work, and settings have an effect. Packets are in PacketTests */
public class PermissionTests implements FabricGameTest {
    private static void check(Site site, String permission, Runnable action, Supplier<Object> state) {
        Object before = state.get();
        PacketTests.withoutPermission(site, permission, action);
        Site.check(Objects.equals(before, state.get()), permission + " is missing, but " + before + " has become " + state.get());
        action.run();
        Site.check(!Objects.equals(before, state.get()), permission + " is there, but it is still " + before);
    }

    private static Site site(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        return site;
    }

    private static Runnable use(Site site, CustomItem item, int x) {
        return () -> {
            site.move(x, 0);
            site.use(new ItemStack(item, 1), site.ground.offset(x, 1, 0));
        };
    }

    private static Runnable click(Site site, EntityRollingStock stock, ItemStack item) {
        return () -> {
            Player player = new Player(site.player);
            player.setHeldItem(Player.Hand.PRIMARY, item);
            stock.onClick(player, Player.Hand.PRIMARY);
        };
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void trackPermissions(GameTestHelper helper) {
        Site site = site(helper);
        // A track next to the first one
        check(site, "BUILD_TRACK", () -> {
            try {
                site.track(0, 4, s -> s.length = 20);
            } catch (RuntimeException e) {
                // Nobody has placed it
            }
        }, () -> site.rail(0, 1, 4) != null);

        TileRailBase rail = site.rail(25, 1, 0);
        ItemStack augment = new ItemStack(IRItems.ITEM_AUGMENT, 1);
        ItemRailAugment.Data data = new ItemRailAugment.Data(augment);
        data.augment = Augment.SPEED_RETARDER;
        data.gauge = Gauge.standard();
        data.write();
        site.move(25, 0);
        check(site, "AUGMENT_TRACK", () -> site.use(augment.copy(), site.ground.offset(25, 1, 0)), rail::getAugment);
        check(site, "AUGMENT_TRACK", use(site, IRItems.ITEM_LARGE_WRENCH, 25), rail::getAugment);

        TileRail parent = rail.getParentTile();
        check(site, "EXCHANGE_TRACK", () -> {
            ItemStack exchanger = new ItemStack(IRItems.ITEM_TRACK_EXCHANGER, 1);
            ItemTrackExchanger.Data exchange = new ItemTrackExchanger.Data(exchanger);
            exchange.track = DefinitionManager.getTrackIDs().stream().filter(id -> !id.equals(parent.info.settings.track)).findFirst().orElseThrow(IllegalStateException::new);
            exchange.gauge = Gauge.standard();
            exchange.railBed = ItemStack.EMPTY;
            exchange.write();
            new Player(site.player).setHeldItem(Player.Hand.PRIMARY, exchanger);
            rail.onClick(new Player(site.player), Player.Hand.PRIMARY, cam72cam.mod.util.Facing.UP, cam72cam.mod.math.Vec3d.ZERO);
        }, () -> parent.info.settings.track);

        check(site, "BREAK_TRACK", () -> {
            if (rail.tryBreak(new Player(site.player))) {
                site.world.breakBlock(rail.getPos());
            }
        }, () -> site.rail(25, 1, 0) != null);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void switchPermission(GameTestHelper helper) {
        Site site = new Site(helper, 60, 40);
        site.track(0, 0, s -> {
            s.type = TrackItems.SWITCH;
            s.length = 30;
            s.degrees = 45;
        });
        check(site, "SWITCH_CONTROL", use(site, IRItems.ITEM_SWITCH_KEY, 0), () -> site.rail(0, 1, 0).isSwitchForced());
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void stockPermissions(GameTestHelper helper) {
        Site site = site(helper);
        ItemStack item = new ItemStack(IRItems.ITEM_ROLLING_STOCK, 1);
        ItemRollingStock.Data data = new ItemRollingStock.Data(item);
        data.def = Site.definition(StockTests.BOXCAR);
        data.gauge = Gauge.standard();
        data.write();
        check(site, "STOCK_ASSEMBLY", () -> {
            site.move(5, 0);
            site.use(item.copy(), site.ground.offset(5, 1, 0));
        }, () -> site.world.getEntities((EntityCoupleableRollingStock stock) -> stock.getPosition().distanceTo(new Player(site.player).getPosition()) < 30, EntityCoupleableRollingStock.class).size());

        LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 30, 0);
        EntityCoupleableRollingStock car = site.world.getEntities((EntityCoupleableRollingStock stock) -> stock != loco && stock.getPosition().distanceTo(loco.getPosition()) < 40, EntityCoupleableRollingStock.class).get(0);
        ItemStack wrench = new ItemStack(IRItems.ITEM_LARGE_WRENCH, 1);
        ItemStack name = Fuzzy.NAME_TAG.example();
        check(site, "STOCK_ASSEMBLY", click(site, car, name), () -> car.tag);
        BuildingTests.crouch(site, true);
        check(site, "STOCK_ASSEMBLY", click(site, car, wrench), car::isBuilt);
        BuildingTests.crouch(site, false);

        BuildingTests.crouch(site, true);
        ItemStack hook = new ItemStack(IRItems.ITEM_HOOK, 1);
        check(site, "COUPLING_HOOK", click(site, loco, hook), () -> loco.isCouplerEngaged(EntityCoupleableRollingStock.CouplerType.FRONT) + " " + loco.isCouplerEngaged(EntityCoupleableRollingStock.CouplerType.BACK));

        BuildingTests.crouch(site, false);

        Player player = new Player(site.player);
        check(site, "BRAKE_CONTROL", () -> loco.handleKeyPress(player, loco.getIndependentBrake() > 0.5 ? KeyTypes.INDEPENDENT_BRAKE_ZERO : KeyTypes.INDEPENDENT_BRAKE_UP, false), loco::getIndependentBrake);

        // Radio equipment is another condition
        ItemStack card = new ItemStack(IRItems.ITEM_RADIO_CONTROL_CARD, 1);
        boolean required = Config.ConfigBalance.RadioEquipmentRequired;
        try {
            Supplier<Object> linked = () -> new ItemRadioCtrlCard.Data(player.getHeldItem(Player.Hand.PRIMARY)).linked;
            player.setHeldItem(Player.Hand.PRIMARY, card);
            Config.ConfigBalance.RadioEquipmentRequired = true;
            loco.onClick(player, Player.Hand.PRIMARY);
            Site.check(loco.getDefinition().getRadioCapability() == (linked.get() != null), "Linked: " + linked.get());
            player.setHeldItem(Player.Hand.PRIMARY, new ItemStack(IRItems.ITEM_RADIO_CONTROL_CARD, 1));
            Config.ConfigBalance.RadioEquipmentRequired = false;
            check(site, "LOCOMOTIVE_CONTROL", () -> loco.onClick(player, Player.Hand.PRIMARY), linked);
        } finally {
            Config.ConfigBalance.RadioEquipmentRequired = required;
        }

        PacketTests.withoutPermission(site, "BOARD_STOCK", () -> Site.check(!loco.canFitPassenger(player) && !car.canFitPassenger(player), "Can get on without BOARD_STOCK"));
        Site.check(loco.canFitPassenger(player), "Can not get on");

        // Players sit down in the next tick
        Site other = site(helper);
        LocomotiveDiesel cab = other.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 30, 0);
        PacketTests.withoutPermission(other, "BOARD_LOCOMOTIVE", click(other, cab, ItemStack.EMPTY));
        int[] clicked = {-1};
        helper.onEachTick(() -> {
            if (clicked[0] < 0 && cab.getTickCount() >= 5) {
                Site.check(cab.getPassengerCount() == 0, "Gets on without BOARD_LOCOMOTIVE");
                click(other, cab, ItemStack.EMPTY).run();
                clicked[0] = cab.getTickCount();
            }
        });
        helper.succeedWhen(() -> Site.check(clicked[0] >= 0 && cab.isPassenger(new Player(other.player)), "Does not get on"));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void inventoryPermission(GameTestHelper helper) {
        Site site = site(helper);
        EntityCoupleableRollingStock car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityCoupleableRollingStock.class, 25, 0);
        // Would get on otherwise
        BuildingTests.crouch(site, true);
        check(site, "FREIGHT_INVENTORY", click(site, car, ItemStack.EMPTY), () -> site.player.containerMenu != site.player.inventoryMenu);
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void machinePermission(GameTestHelper helper) {
        Site forbidden = new Site(helper, 40, 40);
        PacketTests.withoutPermission(forbidden, "MACHINIST", () -> {
            try {
                FeatureTests.machine(helper, forbidden, MultiblockRegistry.get("STEAM_HAMMER"));
            } catch (RuntimeException e) {
                return;
            }
            throw Site.failure("Built without MACHINIST");
        });
        Site site = new Site(helper, 40, 40);
        TileMultiblock part = null;
        for (BlockPos pos : FeatureTests.machine(helper, site, MultiblockRegistry.get("STEAM_HAMMER"))) {
            part = site.world.getBlockEntity(new Vec3i(pos), TileMultiblock.class);
        }
        TileMultiblock machine = part;
        PacketTests.withoutPermission(site, "MACHINIST", () -> Site.check(!machine.onClick(new Player(site.player), Player.Hand.PRIMARY, cam72cam.mod.util.Facing.UP, cam72cam.mod.math.Vec3d.ZERO), "Used without MACHINIST"));
        helper.succeed();
    }

    /** Villagers get on when they hear the whistle, and animals with a lead */
    @GameTest(template = EMPTY_STRUCTURE)
    public void passengerPermissions(GameTestHelper helper) {
        Map<String, Supplier<Boolean>> waiting = new HashMap<>();
        for (boolean animal : new boolean[]{false, true}) {
            EntityRollingStockDefinition definition = DefinitionManager.getDefinitions().stream().filter(x -> animal ? x.acceptsLivestock() && x.getMaxPassengers() > 0 && !(x instanceof LocomotiveDefinition) : x.acceptsPassengers()).findFirst().orElse(null);
            Site.check(definition != null, "No stock for " + (animal ? "animals" : "villagers"));
            Site site = site(helper);
            EntityCoupleableRollingStock car = site.stock(IRItems.ITEM_ROLLING_STOCK, definition.defID, EntityCoupleableRollingStock.class, 25, 0);
            cam72cam.mod.math.Vec3d position = new Player(site.player).getPosition();
            net.minecraft.world.entity.Mob passenger = animal
                    ? new /*? if >=1.21.11 {*//*net.minecraft.world.entity.animal.cow.Cow*//*?} else {*/net.minecraft.world.entity.animal.Cow/*?}*/(/*? if >=26.3 {*//*net.minecraft.world.entity.EntityTypes*//*?} else {*/EntityType/*?}*/.COW, site.level)
                    : new /*? if >=1.21.11 {*//*net.minecraft.world.entity.npc.villager.Villager*//*?} else {*/net.minecraft.world.entity.npc.Villager/*?}*/(/*? if >=26.3 {*//*net.minecraft.world.entity.EntityTypes*//*?} else {*/EntityType/*?}*/.VILLAGER, site.level);
            site.move(25, 0);
            passenger.setPos(position.x, position.y, position.z);
            site.level.addFreshEntity(passenger);
            if (animal) {
                passenger.setLeashedTo(site.player, true);
                // The player gets on otherwise
                BuildingTests.crouch(site, true);
            }
            String permission = animal ? "BOARD_WITH_LEAD" : "CONDUCTOR";
            Runnable action = animal
                    ? click(site, car, new ItemStack(IRItems.ITEM_PLATE, 1))
                    : () -> IRItems.ITEM_CONDUCTOR_WHISTLE.onClickAir(new Player(site.player), site.world, Player.Hand.PRIMARY);
            Supplier<Boolean> boarded = () -> car.isPassenger(site.world.getEntity(passenger.getUUID(), cam72cam.mod.entity.Entity.class));
            PacketTests.withoutPermission(site, permission, action);
            if (animal) {
                Living cow = site.world.getEntity(passenger.getUUID(), Living.class);
                Site.check(cow.isLeashedTo(new Player(site.player)), "Lead is gone without " + permission);
                action.run();
                Site.check(!cow.isLeashedTo(new Player(site.player)), "Still on the lead");
            } else {
                // They sit down in the next tick
                MovementTests.whenTicking(helper, car, () -> {
                    Site.check(!boarded.get(), "Gets on without " + permission);
                    action.run();
                });
            }
            waiting.put(definition.defID + ": " + permission, boarded);
        }
        helper.succeedWhen(() -> waiting.forEach((name, boarded) -> Site.check(boarded.get(), "Does not get on " + name)));
    }

    /** Settings that change what happens in the world, as far as no other test changes them */
    @GameTest(template = EMPTY_STRUCTURE)
    public void settingsHaveAnEffect(GameTestHelper helper) {
        Site site = new Site(helper, 60, 20);
        boolean clears = Config.ConfigDamage.creativePlacementClearsBlocks;
        boolean solid = Config.ConfigDamage.requireSolidBlocks;
        try {
            for (boolean on : new boolean[]{false, true}) {
                Config.ConfigDamage.creativePlacementClearsBlocks = on;
                int z = on ? 5 : 0;
                site.level.setBlockAndUpdate(site.ground.offset(5, 1, z), Blocks.STONE.defaultBlockState());
                Site.check(placed(site, z) == on, "creativePlacementClearsBlocks " + on);
            }
            for (boolean on : new boolean[]{true, false}) {
                Config.ConfigDamage.requireSolidBlocks = on;
                int z = on ? 10 : 15;
                for (int x = 3; x < 20; x++) {
                    for (int side = -2; side <= 2; side++) {
                        site.level.setBlockAndUpdate(site.ground.offset(x, 0, z + side), Blocks.AIR.defaultBlockState());
                    }
                }
                Site.check(placed(site, z) != on, "requireSolidBlocks " + on);
            }
        } finally {
            Config.ConfigDamage.creativePlacementClearsBlocks = clears;
            Config.ConfigDamage.requireSolidBlocks = solid;
        }
        helper.succeed();
    }

    private static boolean placed(Site site, int z) {
        try {
            site.track(0, z, s -> s.length = 20);
        } catch (RuntimeException e) {
            return false;
        }
        return site.rail(0, 1, z) != null;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void balanceSettingsHaveAnEffect(GameTestHelper helper) {
        Site site = site(helper);
        TileRail rail = site.rail(25, 1, 0).getParentTile();
        int ties = rail.info.getBuilder(site.world).costTies();
        int rails = rail.info.getBuilder(site.world).costRails();
        int bed = rail.info.getBuilder(site.world).costBed();
        double[] old = {Config.ConfigBalance.TieCostMultiplier, Config.ConfigBalance.RailCostMultiplier, Config.ConfigBalance.BedCostMultiplier};
        try {
            Config.ConfigBalance.TieCostMultiplier *= 3;
            Config.ConfigBalance.RailCostMultiplier *= 3;
            Config.ConfigBalance.BedCostMultiplier *= 3;
            Site.check(Math.abs(rail.info.getBuilder(site.world).costTies() - 3 * ties) <= 3 && Math.abs(rail.info.getBuilder(site.world).costRails() - 3 * rails) <= 3 && Math.abs(rail.info.getBuilder(site.world).costBed() - 3 * bed) <= 3, "The track costs the same");
        } finally {
            Config.ConfigBalance.TieCostMultiplier = old[0];
            Config.ConfigBalance.RailCostMultiplier = old[1];
            Config.ConfigBalance.BedCostMultiplier = old[2];
        }
        // The client tells how its keys work
        for (boolean linked : new boolean[]{false, true}) {
            LocomotiveDiesel loco = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, linked ? 30 : 5, 0);
            loco.handleKeyPress(new Player(site.player), linked ? KeyTypes.THROTTLE_UP : KeyTypes.REVERSER_UP, linked);
            Site.check(loco.getReverser() == 1 && loco.getThrottle() > 0 == linked, "Linked: " + linked + ", throttle " + loco.getThrottle() + ", reverser " + loco.getReverser());
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void commandsWork(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        Freight car = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, Freight.class, 20, 0);
        Freight away = site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, Freight.class, 70, 0);
        site.move(25, 0);
        Player player = new Player(site.player);
        player.setHeldItem(Player.Hand.PRIMARY, new ItemStack(IRItems.ITEM_PLATE, 3));
        List<PlayerMessage> messages = new ArrayList<>();
        IRCommand command = new IRCommand();

        Site.check(command.execute(messages::add, Optional.of(player), new String[]{"cargoFill", "3"}) && messages.size() == 1, messages.size() + " messages");
        for (int i = 0; i < car.cargoItems.getSlotCount(); i++) {
            Site.check(car.cargoItems.get(i).is(IRItems.ITEM_PLATE) && car.cargoItems.get(i).getCount() == 3, "Slot " + i + " has " + car.cargoItems.get(i));
            Site.check(away.cargoItems.get(i).isEmpty(), "Another car is filled");
        }
        messages.clear();
        Site.check(command.execute(messages::add, Optional.of(player), new String[]{"debug"}) && messages.size() == site.world.getEntities(EntityRollingStock.class).size(), "debug shows " + messages.size());
        messages.clear();
        Site.check(command.execute(messages::add, Optional.of(player), new String[]{"cargoFill", "x"}) && messages.size() == 1, "A wrong number has " + messages.size() + " messages");
        Site.check(command.execute(messages::add, Optional.empty(), new String[]{"debug"}) && messages.size() == 2, "The console has no answer");
        Site.check(!command.execute(messages::add, Optional.of(player), new String[0]) && !command.execute(messages::add, Optional.of(player), new String[]{"unknown"}), "Unknown command");
        helper.succeed();
    }
}
