package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.ClientPartDragging;
import cam72cam.immersiverailroading.entity.EntityRidableRollingStock;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.Locomotive;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.gui.overlay.GuiBuilder;
import cam72cam.immersiverailroading.gui.overlay.Readouts;
import cam72cam.immersiverailroading.items.ItemPaintBrush;
import cam72cam.immersiverailroading.items.ItemPlate;
import cam72cam.immersiverailroading.items.ItemRollingStockComponent;
import cam72cam.immersiverailroading.items.ItemTrackExchanger;
import cam72cam.immersiverailroading.items.ItemWirelessRemoteControl;
import cam72cam.immersiverailroading.items.nbt.RailSettings;
import cam72cam.immersiverailroading.library.CraftingMachineMode;
import cam72cam.immersiverailroading.library.Gauge;
import cam72cam.immersiverailroading.library.ItemComponentType;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.ModelComponentType;
import cam72cam.immersiverailroading.library.PaintBrushMode;
import cam72cam.immersiverailroading.library.Permissions;
import cam72cam.immersiverailroading.library.PlateType;
import cam72cam.immersiverailroading.model.part.Control;
import cam72cam.immersiverailroading.model.part.Seat;
import cam72cam.immersiverailroading.multiblock.CastingMultiblock;
import cam72cam.immersiverailroading.multiblock.MultiblockRegistry;
import cam72cam.immersiverailroading.multiblock.PlateRollerMultiblock;
import cam72cam.immersiverailroading.net.ItemRailUpdatePacket;
import cam72cam.immersiverailroading.net.ItemTrackExchangerUpdatePacket;
import cam72cam.immersiverailroading.net.KeyPressPacket;
import cam72cam.immersiverailroading.net.MultiblockSelectCraftPacket;
import cam72cam.immersiverailroading.net.RemoteControlActivePacket;
import cam72cam.immersiverailroading.net.RemoteControlClientPacket;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.registry.LocomotiveDefinition;
import cam72cam.immersiverailroading.remote_control.WirelessRemoteControlServer;
import cam72cam.immersiverailroading.tile.TileMultiblock;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.Fuzzy;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.net.Packet;
import cam72cam.mod.net.PacketCalls;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;

import java.util.Objects;
import java.util.function.Supplier;

/** A modified client can send anything, the server must only do what the player could do in the game */
public class PacketTests implements FabricGameTest {
    /** Runs this while only operators have the permission, which the player of a test is not */
    static void withoutPermission(Site site, String name, Runnable action) {
        try {
            java.lang.reflect.Field field = Permissions.class.getField(name);
            Object before = field.get(null);
            field.set(null, Player.registerAction("immersiverailroading.test.operator", "Only for operators", true));
            try {
                Site.check(!new Player(site.player).hasPermission((Player.PermissionAction) field.get(null)), "Player has the permission " + name);
                action.run();
            } finally {
                field.set(null, before);
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Nothing may happen without the permission, from far away and after a change that no client makes, but it has to work otherwise */
    private static void check(Site site, int x, String permission, Packet packet, Runnable reset, Supplier<Object> state) {
        String name = packet.getClass().getSimpleName() + " " + permission;
        reset.run();
        Object before = state.get();
        if (permission != null) {
            withoutPermission(site, permission, () -> PacketCalls.receive(packet, site.player));
            Site.check(Objects.equals(before, state.get()), name + ": changed without permission to " + state.get());
        }
        site.move(x + 60, 0);
        PacketCalls.receive(packet, site.player);
        Site.check(Objects.equals(before, state.get()), name + ": changed from far away to " + state.get());
        site.move(x, 0);
        PacketCalls.receive(packet, site.player);
        Site.check(!Objects.equals(before, state.get()), name + ": not changed by a player who may do it, still " + before);
        reset.run();
    }

    private static LocomotiveDiesel diesel(Site site) {
        return site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.DIESEL, LocomotiveDiesel.class, 25, 0);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void overlayPacketIsChecked(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        LocomotiveDiesel loco = diesel(site);
        check(site, 25, "LOCOMOTIVE_CONTROL", new GuiBuilder.ControlChangePacket(loco, Readouts.THROTTLE, null, false, null, 1), () -> loco.setThrottle(0), loco::getThrottle);
        check(site, 25, "LOCOMOTIVE_CONTROL", new GuiBuilder.ControlChangePacket(loco, Readouts.EMERGENCY, null, true, null, 1), () -> loco.setEmergency(false), loco::getEmergency);
        check(site, 25, "LOCOMOTIVE_CONTROL", new GuiBuilder.ControlChangePacket(loco, null, "REVERSERFORWARD", false, null, 1), () -> loco.setReverser(0), loco::getReverser);
        check(site, 25, "BRAKE_CONTROL", new GuiBuilder.ControlChangePacket(loco, Readouts.INDEPENDENT_BRAKE, null, false, null, 1), () -> loco.setIndependentBrake(0), loco::getIndependentBrake);
        check(site, 25, "COUPLING_HOOK", new GuiBuilder.ControlChangePacket(loco, Readouts.COUPLER_FRONT, null, false, null, 1),
                () -> loco.setCouplerEngaged(cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType.FRONT, true),
                () -> loco.isCouplerEngaged(cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType.FRONT));
        // Groups that only exist in an overlay or a script need no permission
        check(site, 25, null, new GuiBuilder.ControlChangePacket(loco, null, "OWN_GROUP", false, null, 1), () -> loco.setControlPosition("OWN_GROUP", 0), () -> loco.getControlPosition("OWN_GROUP"));

        // None of these may throw anything
        GuiBuilder.ControlChangePacket packet = new GuiBuilder.ControlChangePacket(loco, Readouts.THROTTLE, null, false, null, 1);
        loco.setThrottle(0);
        PacketCalls.receive(packet, site.player, data -> data.remove("stockUUID"));
        PacketCalls.receive(packet, site.player, data -> data.setString("readout", "NONSENSE"));
        PacketCalls.receive(packet, site.player, data -> data.remove("readout"));
        PacketCalls.receive(packet, site.player, data -> data.setFloat("value", Float.NaN));
        PacketCalls.receive(packet, site.player, data -> data.setFloat("value", Float.POSITIVE_INFINITY));
        Site.check(loco.getThrottle() == 0, "Throttle changed by invalid data to " + loco.getThrottle());

        // Riding counts as being there, whatever the position of the player says
        site.player.startRiding(loco.internal, true);
        PacketCalls.receive(packet, site.player);
        Site.check(loco.getThrottle() == 1, "Throttle does not work while riding");
        helper.succeed();
    }

    /** Any locomotive that has a part of this type */
    private static LocomotiveDefinition locomotiveWith(ModelComponentType type) {
        for (EntityRollingStockDefinition definition : DefinitionManager.getDefinitions()) {
            if (definition instanceof LocomotiveDefinition && !definition.getModel().getControls(type).isEmpty()) {
                return (LocomotiveDefinition) definition;
            }
        }
        return null;
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void leverPacketIsChecked(GameTestHelper helper) {
        int checked = 0;
        for (ModelComponentType type : new ModelComponentType[]{ModelComponentType.THROTTLE_X, ModelComponentType.THROTTLE_BRAKE_X, ModelComponentType.TRAIN_BRAKE_X, ModelComponentType.INDEPENDENT_BRAKE_X}) {
            LocomotiveDefinition definition = locomotiveWith(type);
            if (definition == null) {
                continue;
            }
            Site site = new Site(helper, 100, 5);
            site.track(0, 0, s -> s.length = 90);
            Locomotive loco = site.stock(IRItems.ITEM_ROLLING_STOCK, definition.defID, Locomotive.class, 25, 0);
            Control<?> control = loco.getDefinition().getModel().getControls(type).get(0);
            ClientPartDragging.DragPacket packet = new ClientPartDragging.DragPacket(loco, control, false, 0.8, false);
            check(site, 25, type == ModelComponentType.INDEPENDENT_BRAKE_X ? "BRAKE_CONTROL" : "LOCOMOTIVE_CONTROL", packet, () -> loco.setControlPosition(control, 0.1f), () -> loco.getControlPosition(control));
            // None of these may throw anything
            float before = loco.getControlPosition(control);
            PacketCalls.receive(packet, site.player, data -> data.remove("stockUUID"));
            PacketCalls.receive(packet, site.player, data -> data.remove("typeKey"));
            PacketCalls.receive(packet, site.player, data -> data.setDouble("newValue", Double.NaN));
            Site.check(loco.getControlPosition(control) == before, "Changed by invalid data to " + loco.getControlPosition(control));
            checked++;
        }
        Site.check(checked > 0, "No locomotive has levers");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void seatPacketIsChecked(GameTestHelper helper) {
        for (EntityRollingStockDefinition definition : DefinitionManager.getDefinitions()) {
            if (definition.getModel().getSeats().isEmpty()) {
                continue;
            }
            Site site = new Site(helper, 100, 5);
            site.track(0, 0, s -> s.length = 90);
            EntityRidableRollingStock stock = site.stock(IRItems.ITEM_ROLLING_STOCK, definition.defID, EntityRidableRollingStock.class, 25, 0);
            Seat<?> seat = stock.getDefinition().getModel().getSeats().get(0);
            ClientPartDragging.SeatPacket packet = new ClientPartDragging.SeatPacket(stock, seat);
            Supplier<Integer> taken = () -> seats(stock);
            site.move(90, 0);
            PacketCalls.receive(packet, site.player);
            Site.check(taken.get() == 0, "Sits down from far away");
            site.move(25, 0);
            PacketCalls.receive(packet, site.player, data -> data.setString("seat", "SEAT_NOWHERE"));
            PacketCalls.receive(packet, site.player, data -> data.remove("seat"));
            PacketCalls.receive(packet, site.player, data -> data.remove("stock"));
            Site.check(taken.get() == 0, "Sits on a seat that does not exist");
            PacketCalls.receive(packet, site.player);
            Site.check(taken.get() == 1, "Can not sit down");
            break;
        }
        helper.succeed();
    }

    private static int seats(EntityRidableRollingStock stock) {
        try {
            java.lang.reflect.Field seats = EntityRidableRollingStock.class.getDeclaredField("seatedPassengers");
            seats.setAccessible(true);
            return ((java.util.Map<?, ?>) seats.get(stock)).size();
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void paintPacketIsChecked(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        EntityRollingStockDefinition definition = DefinitionManager.getDefinitions().stream().filter(x -> x.textureNames.size() > 1).findFirst().orElse(null);
        Site.check(definition != null, "Nothing has more than one texture");
        EntityRollingStock stock = site.stock(IRItems.ITEM_ROLLING_STOCK, definition.defID, EntityRollingStock.class, 25, 0);
        Player player = new Player(site.player);
        String[] textures = definition.textureNames.keySet().toArray(new String[0]);
        ItemPaintBrush.PaintBrushPacket packet = new ItemPaintBrush.PaintBrushPacket(stock, PaintBrushMode.GUI, textures[1], true);
        stock.setTexture(textures[0]);

        player.setHeldItem(Player.Hand.PRIMARY, ItemStack.EMPTY);
        PacketCalls.receive(packet, site.player);
        Site.check(textures[0].equals(stock.getTexture()), "Painted without a brush");

        player.setHeldItem(Player.Hand.PRIMARY, new ItemStack(IRItems.ITEM_PAINT_BRUSH, 1));
        PacketCalls.receive(packet, site.player, data -> data.remove("mode"));
        PacketCalls.receive(packet, site.player, data -> data.remove("stock"));
        PacketCalls.receive(packet, site.player, data -> data.remove("variant"));
        PacketCalls.receive(packet, site.player, data -> data.setString("variant", "unknown"));
        Site.check(textures[0].equals(stock.getTexture()), "Painted by invalid data: " + stock.getTexture());

        for (PaintBrushMode mode : PaintBrushMode.values()) {
            check(site, 25, "PAINT_BRUSH", new ItemPaintBrush.PaintBrushPacket(stock, mode, textures[1], false), () -> stock.setTexture(textures[0]), stock::getTexture);
        }

        // Stock without textures stays as it is
        EntityRollingStockDefinition plain = DefinitionManager.getDefinitions().stream().filter(x -> x.textureNames.isEmpty()).findFirst().orElse(null);
        if (plain != null) {
            Site other = new Site(helper, 100, 5);
            other.track(0, 0, s -> s.length = 90);
            EntityRollingStock unpainted = other.stock(IRItems.ITEM_ROLLING_STOCK, plain.defID, EntityRollingStock.class, 25, 0);
            new Player(other.player).setHeldItem(Player.Hand.PRIMARY, new ItemStack(IRItems.ITEM_PAINT_BRUSH, 1));
            String before = unpainted.getTexture();
            PacketCalls.receive(new ItemPaintBrush.PaintBrushPacket(unpainted, PaintBrushMode.RANDOM_SINGLE, null, false), other.player);
            Site.check(Objects.equals(before, unpainted.getTexture()), "Texture is " + unpainted.getTexture());
        }
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void itemPacketsAreChecked(GameTestHelper helper) {
        Site site = new Site(helper, 10, 5);
        Player player = new Player(site.player);

        // Blueprint
        ItemStack blueprint = new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1);
        RailSettings settings = RailSettings.from(blueprint).with(s -> s.length = 42);
        player.setHeldItem(Player.Hand.PRIMARY, Fuzzy.IRON_INGOT.example());
        PacketCalls.receive(new ItemRailUpdatePacket(settings, 0, false), site.player);
        Site.check(player.getHeldItem(Player.Hand.PRIMARY).getTagCompound().isEmpty(), "Writes to another item");
        player.setHeldItem(Player.Hand.PRIMARY, blueprint);
        Supplier<Integer> length = () -> RailSettings.from(player.getHeldItem(Player.Hand.PRIMARY)).length;
        int before = length.get();
        PacketCalls.receive(new ItemRailUpdatePacket(settings.with(s -> s.length = 2000000000), 0, false), site.player);
        PacketCalls.receive(new ItemRailUpdatePacket(settings.with(s -> s.length = -1), 0, false), site.player);
        PacketCalls.receive(new ItemRailUpdatePacket(settings.with(s -> s.degrees = Float.NaN), 0, false), site.player);
        PacketCalls.receive(new ItemRailUpdatePacket(settings.with(s -> s.transfertableEntryCount = 100000), 0, false), site.player);
        PacketCalls.receive(new ItemRailUpdatePacket(settings, 0, false), site.player, data -> data.remove("settings"));
        Site.check(length.get() == before, "Changed by invalid data to " + length.get());
        PacketCalls.receive(new ItemRailUpdatePacket(settings, 0, false), site.player);
        Site.check(length.get() == 42, "Length is " + length.get());

        // Exchanger
        String track = DefinitionManager.getTracks().get(DefinitionManager.getTracks().size() - 1).trackID;
        ItemTrackExchangerUpdatePacket exchange = new ItemTrackExchangerUpdatePacket(track, ItemStack.EMPTY, Gauge.from(0.6));
        player.setHeldItem(Player.Hand.PRIMARY, Fuzzy.IRON_INGOT.example());
        PacketCalls.receive(exchange, site.player);
        Site.check(player.getHeldItem(Player.Hand.PRIMARY).getTagCompound().isEmpty(), "Writes to another item");
        player.setHeldItem(Player.Hand.PRIMARY, new ItemStack(IRItems.ITEM_TRACK_EXCHANGER, 1));
        Supplier<Gauge> gauge = () -> new ItemTrackExchanger.Data(player.getHeldItem(Player.Hand.PRIMARY)).gauge;
        PacketCalls.receive(exchange, site.player, data -> data.remove("track"));
        PacketCalls.receive(exchange, site.player, data -> data.setString("track", "unknown"));
        PacketCalls.receive(exchange, site.player, data -> data.remove("gauge"));
        Site.check(gauge.get().equals(Gauge.standard()), "Changed by invalid data");
        // The menu of a new one only changes the gauge
        PacketCalls.receive(new ItemTrackExchangerUpdatePacket(new ItemTrackExchanger.Data(player.getHeldItem(Player.Hand.PRIMARY)).track, ItemStack.EMPTY, Gauge.from(0.6)), site.player);
        Site.check(gauge.get().equals(Gauge.from(0.6)), "A new exchanger keeps its gauge");
        PacketCalls.receive(exchange, site.player);
        ItemTrackExchanger.Data data = new ItemTrackExchanger.Data(player.getHeldItem(Player.Hand.PRIMARY));
        Site.check(data.gauge.equals(Gauge.from(0.6)) && data.track.equals(track), "Exchanger has " + data.gauge.value() + " " + data.track);
        helper.succeed();
    }

    /** Takes the first part of a machine, as each of them keeps an item to make */
    private static TileMultiblock machine(GameTestHelper helper, Site site, String name) {
        Vec3i pos = new Vec3i(FeatureTests.machine(helper, site, MultiblockRegistry.get(name)).get(0));
        player(site, pos);
        return site.world.getBlockEntity(pos, TileMultiblock.class);
    }

    private static void player(Site site, Vec3i pos) {
        site.move(pos.x - site.ground.getX(), pos.z - site.ground.getZ());
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void machinePacketIsChecked(GameTestHelper helper) {
        Site site = new Site(helper, 110, 45);
        TileMultiblock roller = machine(helper, site, PlateRollerMultiblock.NAME);
        ItemStack plate = new ItemStack(IRItems.ITEM_PLATE, 1);
        ItemPlate.Data plateData = new ItemPlate.Data(plate);
        plateData.type = PlateType.MEDIUM;
        plateData.write();
        plate.setCount(64);
        MultiblockSelectCraftPacket packet = new MultiblockSelectCraftPacket(roller.getPos(), plate, CraftingMachineMode.SINGLE);
        Supplier<Boolean> empty = () -> roller.getCraftItem() == null || roller.getCraftItem().isEmpty();

        withoutPermission(site, "MACHINIST", () -> PacketCalls.receive(packet, site.player));
        Site.check(empty.get(), "Changed without permission");
        site.move(100, 0);
        PacketCalls.receive(packet, site.player);
        Site.check(empty.get(), "Changed from far away");
        player(site, roller.getPos());
        PacketCalls.receive(packet, site.player, data -> data.remove("pos"));
        PacketCalls.receive(packet, site.player, data -> data.remove("mode"));
        PacketCalls.receive(new MultiblockSelectCraftPacket(roller.getPos(), Fuzzy.EMERALD.example(), CraftingMachineMode.SINGLE), site.player);
        Site.check(empty.get(), "Rolls " + roller.getCraftItem());
        PacketCalls.receive(packet, site.player, data -> data.remove("stack"));
        Site.check(roller.getCraftItem() != null, "No item at all");
        PacketCalls.receive(packet, site.player);
        Site.check(roller.getCraftItem().is(IRItems.ITEM_PLATE) && roller.getCraftItem().getCount() == 4, "Rolls " + roller.getCraftItem());

        Site second = new Site(helper, 45, 45);
        TileMultiblock casting = machine(helper, second, CastingMultiblock.NAME);
        PacketCalls.receive(new MultiblockSelectCraftPacket(casting.getPos(), Fuzzy.EMERALD.example(), CraftingMachineMode.REPEAT), second.player);
        Site.check(casting.getCraftItem() == null || casting.getCraftItem().isEmpty(), "Casts " + casting.getCraftItem());
        ItemStack part = new ItemStack(IRItems.ITEM_ROLLING_STOCK_COMPONENT, 1);
        ItemRollingStockComponent.Data partData = new ItemRollingStockComponent.Data(part);
        partData.def = Site.definition("rolling_stock/locomotives/k4_pacific.json");
        partData.componentType = ItemComponentType.PISTON_ROD;
        partData.rawCast = false;
        partData.write();
        PacketCalls.receive(new MultiblockSelectCraftPacket(casting.getPos(), part, CraftingMachineMode.SINGLE), second.player);
        Site.check(casting.getCraftItem().is(IRItems.ITEM_ROLLING_STOCK_COMPONENT) && new ItemRollingStockComponent.Data(casting.getCraftItem()).rawCast, "The part needs no hammer");
        for (Fuzzy item : new Fuzzy[]{Fuzzy.STEEL_INGOT, Fuzzy.STEEL_BLOCK}) {
            ItemStack steel = item.example();
            if (!steel.isEmpty()) {
                PacketCalls.receive(new MultiblockSelectCraftPacket(casting.getPos(), steel, CraftingMachineMode.SINGLE), second.player);
                Site.check(casting.getCraftItem().is(steel), "Does not cast " + steel);
            }
        }
        PacketCalls.receive(new MultiblockSelectCraftPacket(casting.getPos(), new ItemStack(IRItems.ITEM_CAST_RAIL, 1), CraftingMachineMode.SINGLE), second.player);
        Site.check(casting.getCraftItem().is(IRItems.ITEM_CAST_RAIL) && casting.getCraftMode() == CraftingMachineMode.SINGLE, "Does not cast rails");
        helper.succeed();
    }

    /** It works from any distance, but only with the linked item in the hand */
    @GameTest(template = EMPTY_STRUCTURE)
    public void remoteControlNeedsItsItem(GameTestHelper helper) {
        Site site = new Site(helper, 300, 5);
        site.track(0, 0, s -> s.length = 90);
        LocomotiveDiesel loco = diesel(site);
        Player player = new Player(site.player);
        site.move(280, 0);
        Runnable send = () -> {
            PacketCalls.receive(new RemoteControlActivePacket(loco.getUUID()), site.player);
            PacketCalls.receive(new RemoteControlClientPacket(loco.getUUID(), Readouts.THROTTLE, 1), site.player);
        };
        send.run();
        Site.check(loco.getThrottle() == 0 && !WirelessRemoteControlServer.isActive(player.getUUID(), loco.getUUID()), "Works without the item");

        ItemStack remote = new ItemStack(IRItems.ITEM_WIRELESS_REMOTECONTROL, 1);
        player.setHeldItem(Player.Hand.SECONDARY, remote);
        send.run();
        Site.check(loco.getThrottle() == 0, "Works without a link");

        ItemWirelessRemoteControl.Data data = new ItemWirelessRemoteControl.Data(remote);
        data.linked = loco.getUUID();
        data.write();
        player.setHeldItem(Player.Hand.SECONDARY, remote);
        withoutPermission(site, "LOCOMOTIVE_CONTROL", send);
        Site.check(loco.getThrottle() == 0, "Works without permission");
        send.run();
        Site.check(loco.getThrottle() == 1 && WirelessRemoteControlServer.isActive(player.getUUID(), loco.getUUID()), "Does not work from far away");
        PacketCalls.receive(new KeyPressPacket(KeyTypes.THROTTLE_ZERO, loco.getUUID()), site.player);
        Site.check(loco.getThrottle() == 0, "Keys do not work from far away");

        // None of these may throw anything
        PacketCalls.receive(new RemoteControlClientPacket(loco.getUUID(), null, 1), site.player);
        PacketCalls.receive(new RemoteControlClientPacket(loco.getUUID(), Readouts.THROTTLE, Float.NaN), site.player);
        Site.check(loco.getThrottle() == 0, "Changed by invalid data to " + loco.getThrottle());

        player.setHeldItem(Player.Hand.SECONDARY, ItemStack.EMPTY);
        PacketCalls.receive(new RemoteControlClientPacket(loco.getUUID(), Readouts.THROTTLE, 1), site.player);
        PacketCalls.receive(new KeyPressPacket(KeyTypes.THROTTLE_UP, loco.getUUID()), site.player);
        Site.check(loco.getThrottle() == 0, "Still works without the item");
        PacketCalls.receive(new RemoteControlActivePacket(null), site.player);
        helper.succeed();
    }
}
