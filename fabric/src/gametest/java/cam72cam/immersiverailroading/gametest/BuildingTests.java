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

    /** One item for a whole train */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void unitItemPlacesTheTrain(GameTestHelper helper) throws Exception {
        String name = "rolling_stock/unit/test.json";
        EntityRollingStockDefinition painted = DefinitionManager.getDefinitions().stream().filter(x -> x.textureNames.size() > 1 && !(x instanceof HandCarDefinition)).findFirst().orElse(null);
        Site.check(painted != null, "Nothing has more than one texture");
        String texture = new ArrayList<>(painted.textureNames.keySet()).get(1);
        UnitDefinition unit = new UnitDefinition(name, JSON.parse(new ByteArrayInputStream(("{\"name\": \"Test train\", \"add_tooltip\": [\"A note\"], \"default_CG\": {\"OWN\": 0.5}, \"consist\": ["
                + "{\"stock\": \"" + file(StockTests.DIESEL) + "\"},"
                + "{\"stock\": \"does_not_exist\"},"
                + "{\"stock\": \"" + file(painted.defID) + "\", \"texture\": \"" + texture + "\"},"
                + "{\"stock\": \"" + file(StockTests.DIESEL) + "\", \"direction\": \"flipped\"}]}").getBytes(StandardCharsets.UTF_8))));
        unit.initDefinitions();
        Site.check(unit.unitList.size() == 3, unit.unitList.size() + " vehicles");

        java.lang.reflect.Field field = DefinitionManager.class.getDeclaredField("units");
        field.setAccessible(true);
        @SuppressWarnings("unchecked")
        Map<String, UnitDefinition> units = (Map<String, UnitDefinition>) field.get(null);
        ItemMultipleUnit item = (ItemMultipleUnit) IRItems.ITEM_MULTIPLE_UNIT;
        Site site = new Site(helper, 150, 5);
        site.track(0, 0, s -> s.length = 70);
        site.track(70, 0, s -> s.length = 70);
        List<EntityCoupleableRollingStock> before = site.world.getEntities(EntityCoupleableRollingStock.class);
        ItemStack stack;
        units.put(name, unit);
        try {
            List<ItemStack> variants = item.getItemVariants(item.getCreativeTabs().get(0));
            stack = variants.stream().filter(x -> name.equals(new ItemMultipleUnit.Data(x).name)).findFirst().orElse(null);
            Site.check(stack != null, "Not in the creative inventory");
            Site.check("Test train".equals(item.getCustomName(stack)) && item.getTooltip(stack).contains("A note"), "Name " + item.getCustomName(stack) + ", " + item.getTooltip(stack));
            site.move(20, 0);
            // Without enough track
            site.move(125, 0);
            site.use(stack, site.ground.offset(125, 1, 0));
            // Removed ones are in the list until the next tick
            Site.check(site.world.getEntities((EntityCoupleableRollingStock stock) -> !stock.isDead() && !before.contains(stock), EntityCoupleableRollingStock.class).isEmpty(), "Only a part of the train is placed");
            site.move(20, 0);
            site.use(stack, site.ground.offset(20, 1, 0));
        } finally {
            units.remove(name);
        }
        List<EntityCoupleableRollingStock> train = new ArrayList<>(site.world.getEntities(EntityCoupleableRollingStock.class));
        train.removeIf(stock -> stock.isDead() || before.contains(stock) || Math.abs(stock.getPosition().z - site.ground.getZ()) > 5);
        train.sort(Comparator.comparing(stock -> stock.getPosition().x));
        Site.check(train.size() == 3, train.size() + " vehicles on the track");

        // Its pack may be gone in the meantime
        Site.check(item.getTooltip(stack) != null && "".equals(item.getCustomName(stack)), "Unknown train");
        site.move(5, 0);
        int count = site.world.getEntities(EntityRollingStock.class).size();
        site.use(stack, site.ground.offset(5, 1, 0));
        Site.check(site.world.getEntities(EntityRollingStock.class).size() == count, "Placed an unknown train");

        helper.runAfterDelay(100, () -> {
            Site.check(train.get(0).getTrain().size() == 3, "Train of " + train.get(0).getTrain().size() + " at " + train.get(0).getPosition().x + ", " + train.get(1).getPosition().x + ", " + train.get(2).getPosition().x);
            Site.check(train.get(1).getDefinition() == painted && texture.equals(train.get(1).getTexture()), "In the middle: " + train.get(1).getDefinitionID() + " " + train.get(1).getTexture());
            double turned = Math.abs(train.get(0).getRotationYaw() - train.get(2).getRotationYaw()) % 360;
            Site.check(Math.abs(turned - 180) < 1, "The last one is turned by " + turned);
            for (EntityCoupleableRollingStock stock : train) {
                Site.check(stock.isBuilt() && stock.getControlPosition("OWN") == 0.5f, stock.getDefinitionID() + " has " + stock.getControlPosition("OWN"));
            }
            // Both ends are in the same direction of the train
            LocomotiveDiesel first = (LocomotiveDiesel) train.get(0);
            first.setReverser(1);
            Site.check(((LocomotiveDiesel) train.get(2)).getReverser() == -1, "Reverser " + ((LocomotiveDiesel) train.get(2)).getReverser());
            helper.succeed();
        });
    }

    private static String file(String id) {
        return id.substring(id.lastIndexOf('/') + 1).replace(".json", "");
    }
}
