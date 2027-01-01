package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityBuildableRollingStock;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.entity.HandCar;
import cam72cam.immersiverailroading.entity.LocomotiveDiesel;
import cam72cam.immersiverailroading.items.ItemMultipleUnit;
import cam72cam.immersiverailroading.items.ItemPaintBrush;
import cam72cam.immersiverailroading.items.ItemPlate;
import cam72cam.immersiverailroading.items.ItemRollingStockComponent;
import cam72cam.immersiverailroading.library.AssemblyStep;
import cam72cam.immersiverailroading.library.CraftingType;
import cam72cam.immersiverailroading.library.Gauge;
import cam72cam.immersiverailroading.library.ItemComponentType;
import cam72cam.immersiverailroading.library.KeyTypes;
import cam72cam.immersiverailroading.library.PaintBrushMode;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.registry.HandCarDefinition;
import cam72cam.immersiverailroading.registry.UnitDefinition;
import cam72cam.immersiverailroading.util.JSON;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.item.Fuzzy;
import cam72cam.mod.item.ItemStack;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Everything that makes, changes and places whole vehicles */
public class BuildingTests implements FabricGameTest {
    private static final String HAND_CAR = "rolling_stock/hand_car/hand_car_1.json";
    /** Not in the hotbar, so that the tool stays in the hand */
    private static final int SLOT = 12;

    static void crouch(Site site, boolean crouch) {
        //? if >=1.15 {
        site.player.setPose(crouch ? net.minecraft.world.entity.Pose.CROUCHING : net.minecraft.world.entity.Pose.STANDING);
        //?} else
        /*site.player.setSneaking(crouch);*/
        Site.check(new Player(site.player).isCrouching() == crouch, "Crouching: " + !crouch);
    }

    private static ItemStack component(EntityRollingStockDefinition definition, ItemComponentType type, boolean raw) {
        ItemStack stack = new ItemStack(IRItems.ITEM_ROLLING_STOCK_COMPONENT, 1);
        ItemRollingStockComponent.Data data = new ItemRollingStockComponent.Data(stack);
        data.def = definition;
        data.gauge = Gauge.standard();
        data.componentType = type;
        data.rawCast = raw;
        data.write();
        return stack;
    }

    private static EntityBuildableRollingStock frame(Site site, String id, int x) {
        List<EntityBuildableRollingStock> before = site.world.getEntities(EntityBuildableRollingStock.class);
        site.move(x, 0);
        site.use(component(Site.definition(id), ItemComponentType.FRAME, false), site.ground.offset(x, 1, 0));
        for (EntityBuildableRollingStock stock : site.world.getEntities(EntityBuildableRollingStock.class)) {
            if (!before.contains(stock)) {
                return stock;
            }
        }
        throw Site.failure("No frame on the track");
    }

    private static void wrench(Player player, EntityBuildableRollingStock stock) {
        player.setHeldItem(Player.Hand.PRIMARY, new ItemStack(IRItems.ITEM_LARGE_WRENCH, 1));
        ClickResult result = stock.onClick(player, Player.Hand.PRIMARY);
        Site.check(result == ClickResult.ACCEPTED, "The wrench does nothing: " + result);
    }

    /** One part after the other, as somebody who has made all of them */
    @GameTest(template = EMPTY_STRUCTURE)
    public void stockIsBuiltFromParts(GameTestHelper helper) {
        for (String id : new String[]{StockTests.BOXCAR, StockTests.DIESEL}) {
            Site site = new Site(helper, 60, 5);
            site.track(0, 0, s -> s.length = 50);
            EntityBuildableRollingStock stock = frame(site, id, 25);
            EntityRollingStockDefinition definition = stock.getDefinition();
            Player player = new Player(site.player);
            int parts = definition.getItemComponents().size();
            Site.check(parts > 5 && !stock.isBuilt() && stock.getMissingItemComponents().size() == parts - 1, id + " needs " + stock.getMissingItemComponents());

            // Nothing in the inventory, or parts that are not finished
            wrench(player, stock);
            Site.check(stock.getMissingItemComponents().size() == parts - 1, "Built without parts");
            ItemComponentType hammered = stock.getMissingItemComponents().stream().filter(type -> type.crafting == CraftingType.CASTING_HAMMER).findFirst().orElse(null);
            if (hammered != null) {
                player.getInventory().set(SLOT, component(definition, hammered, true));
                wrench(player, stock);
                Site.check(stock.getMissingItemComponents().size() == parts - 1, "Built with a raw " + hammered);
                player.getInventory().set(SLOT, ItemStack.EMPTY);
            }

            int clicks = 0;
            while (!stock.isBuilt() && clicks < parts) {
                clicks++;
                int missing = stock.getMissingItemComponents().size();
                // First the frame, then the wheels and so on
                List<ItemComponentType> wanted = new ArrayList<>(stock.getMissingItemComponents());
                wanted.sort(Comparator.comparing(type -> type.step));
                player.getInventory().set(SLOT, component(definition, wanted.get(0), false));
                wrench(player, stock);
                Site.check(stock.getMissingItemComponents().size() == missing - 1, id + ": " + wanted.get(0) + " is not used");
                Site.check(player.getInventory().get(SLOT).isEmpty(), id + ": " + wanted.get(0) + " is still there");
            }
            Site.check(stock.isBuilt() && clicks == parts - 1, id + " is not finished after " + clicks + " parts, missing " + stock.getMissingItemComponents());
            EntityBuildableRollingStock again = StockTests.reload(helper, site, stock, EntityBuildableRollingStock.class);
            Site.check(again.isBuilt(), id + " is not built after loading");

            // And back
            crouch(site, true);
            wrench(player, again);
            wrench(player, again);
            Site.check(!again.isBuilt() && again.getMissingItemComponents().size() == 2, id + ": still built, missing " + again.getMissingItemComponents());
            crouch(site, false);
        }
        helper.succeed();
    }

    /** Plates and planks are used without making parts of them first, and only as often as there are enough */
    @GameTest(template = EMPTY_STRUCTURE)
    public void stockIsBuiltFromMaterial(GameTestHelper helper) {
        int plates = 0;
        int wood = 0;
        for (EntityRollingStockDefinition definition : DefinitionManager.getDefinitions()) {
            if (plates > 0 && wood > 0) {
                break;
            }
            // Parts of the first step after the frame
            List<ItemComponentType> missing = new ArrayList<>(definition.getItemComponents());
            missing.remove(ItemComponentType.FRAME);
            missing.sort(Comparator.comparing(type -> type.step));
            if (missing.isEmpty() || missing.contains(ItemComponentType.FRAME)) {
                continue;
            }
            for (AssemblyStep step : AssemblyStep.values()) {
                List<ItemComponentType> now = new ArrayList<>();
                missing.stream().filter(type -> type.step == step).forEach(now::add);
                List<ItemComponentType> planks = new ArrayList<>();
                now.stream().filter(type -> type.isWooden(definition)).forEach(planks::add);
                boolean useWood = wood == 0 && planks.size() > 1 && cost(planks.get(0), definition) <= 64;
                ItemComponentType plate = now.stream().filter(type -> !type.isWooden(definition) && type.getPlateType() != null && type.getPlateCost(Gauge.standard(), definition) <= 64).findFirst().orElse(null);
                boolean usePlates = plates == 0 && plate != null && planks.isEmpty();
                if (!useWood && !usePlates) {
                    continue;
                }
                Site site = new Site(helper, 60, 5);
                site.track(0, 0, s -> s.length = 50);
                EntityBuildableRollingStock stock = frame(site, definition.defID, 25);
                Player player = new Player(site.player);
                // All of the earlier steps
                List<ItemComponentType> built = new ArrayList<>();
                definition.getItemComponents().stream().filter(type -> type == ItemComponentType.FRAME || type.step.ordinal() < step.ordinal()).forEach(built::add);
                stock.setComponents(built);
                int before = stock.getMissingItemComponents().size();
                if (useWood) {
                    int cost = cost(planks.get(0), definition);
                    ItemStack stack = Fuzzy.WOOD_PLANK.example();
                    stack.setCount(cost);
                    player.getInventory().set(SLOT, stack);
                    wrench(player, stock);
                    int used = before - stock.getMissingItemComponents().size();
                    Site.check(used == 1 && player.getInventory().get(SLOT).isEmpty(), definition.defID + ": " + used + " parts made of " + cost + " planks for one " + planks.get(0) + ", left " + player.getInventory().get(SLOT).getCount());
                    wood++;
                } else {
                    int cost = plate.getPlateCost(Gauge.standard(), definition);
                    ItemStack stack = new ItemStack(IRItems.ITEM_PLATE, 1);
                    ItemPlate.Data data = new ItemPlate.Data(stack);
                    data.type = plate.getPlateType();
                    data.gauge = Gauge.standard();
                    data.write();
                    stack.setCount(cost);
                    player.getInventory().set(SLOT, stack);
                    wrench(player, stock);
                    int used = before - stock.getMissingItemComponents().size();
                    Site.check(used == 1 && player.getInventory().get(SLOT).isEmpty(), definition.defID + ": " + used + " parts made of " + cost + " plates for one " + plate + ", left " + player.getInventory().get(SLOT).getCount());
                    plates++;
                }
                break;
            }
        }
        Site.check(plates > 0 && wood > 0, "Parts of plates: " + plates + ", of wood: " + wood);
        helper.succeed();
    }

    private static int cost(ItemComponentType type, EntityRollingStockDefinition definition) {
        return type.getWoodCost(Gauge.standard(), definition);
    }

    /** What the brush does on the server is in PacketTests, here it is the mode of the item and the train */
    @GameTest(template = EMPTY_STRUCTURE)
    public void brushChangesItsMode(GameTestHelper helper) {
        Site site = new Site(helper, 10, 5);
        Player player = new Player(site.player);
        ItemStack brush = new ItemStack(IRItems.ITEM_PAINT_BRUSH, 1);
        player.setHeldItem(Player.Hand.PRIMARY, brush);
        ItemPaintBrush item = (ItemPaintBrush) IRItems.ITEM_PAINT_BRUSH;
        PaintBrushMode first = new ItemPaintBrush.Data(player.getHeldItem(Player.Hand.PRIMARY)).mode;
        item.onClickAir(player, site.world, Player.Hand.PRIMARY);
        Site.check(new ItemPaintBrush.Data(player.getHeldItem(Player.Hand.PRIMARY)).mode == first, "Changes without crouching");
        crouch(site, true);
        for (int i = 1; i <= PaintBrushMode.values().length; i++) {
            item.onClickAir(player, site.world, Player.Hand.PRIMARY);
            PaintBrushMode mode = new ItemPaintBrush.Data(player.getHeldItem(Player.Hand.PRIMARY)).mode;
            Site.check(mode.ordinal() == (first.ordinal() + i) % PaintBrushMode.values().length, "Mode " + mode + " after " + i + " clicks");
        }
        helper.succeed();
    }

    /** Nobody, one and the keys */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
    public void handCarNeedsAPassenger(GameTestHelper helper) {
        Site site = new Site(helper, 130, 5);
        site.track(0, 0, s -> s.length = 60);
        site.track(60, 0, s -> s.length = 60);
        HandCar car = site.stock(IRItems.ITEM_ROLLING_STOCK, HAND_CAR, HandCar.class, 25, 0);
        HandCar empty = site.stock(IRItems.ITEM_ROLLING_STOCK, HAND_CAR, HandCar.class, 90, 0);
        double start = car.getPosition().x;
        double other = empty.getPosition().x;
        Player player = new Player(site.player);
        helper.runAfterDelay(10, () -> {
            site.move(25, 0);
            player.setHeldItem(Player.Hand.PRIMARY, ItemStack.EMPTY);
            Site.check(car.onClick(player, Player.Hand.PRIMARY) == ClickResult.ACCEPTED, "Can not get on");
            for (HandCar each : new HandCar[]{car, empty}) {
                each.setHandBrake(0);
                each.setIndependentBrake(0);
                for (int i = 0; i < 10; i++) {
                    // Always linked to the throttle
                    each.handleKeyPress(player, KeyTypes.REVERSER_UP, false);
                }
                Site.check(each.getThrottle() > 0 && each.getReverser() > 0, "Keys do nothing: " + each.getThrottle() + " " + each.getReverser());
            }
        });
        helper.runAfterDelay(300, () -> {
            Site.check(car.getPassengerCount() == 1, car.getPassengerCount() + " passengers");
            Site.check(car.getPosition().x - start > 3, "Moved " + (car.getPosition().x - start));
            Site.check(Math.abs(empty.getPosition().x - other) < 0.5, "Moves without anybody: " + (empty.getPosition().x - other));
            Site.check(player.getPosition().distanceTo(car.getPosition()) < 4, "The player is not on the car");
            helper.succeed();
        });
    }
}
