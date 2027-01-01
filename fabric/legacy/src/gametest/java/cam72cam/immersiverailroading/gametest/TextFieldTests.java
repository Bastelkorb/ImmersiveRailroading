package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock;
import cam72cam.immersiverailroading.entity.EntityCoupleableRollingStock.CouplerType;
import cam72cam.immersiverailroading.entity.EntityScriptableRollingStock;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.textfield.TextFieldConfig;
import cam72cam.immersiverailroading.textfield.library.TextFieldPacket;
import cam72cam.immersiverailroading.util.VecUtil;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.net.PacketCalls;
import cam72cam.immersiverailroading.gametest.framework.FabricGameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTest;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class TextFieldTests implements FabricGameTest {
    private static EntityScriptableRollingStock car(Site site, int x) {
        return site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityScriptableRollingStock.class, x, 0);
    }

    private static TextFieldConfig field(EntityScriptableRollingStock stock, String name, String... linked) {
        TextFieldConfig field = new TextFieldConfig(name, 64, 8, config -> config.setText("old").setLinked(List.of(linked)));
        stock.textFields.put(name, field);
        return field;
    }

    private static void text(EntityScriptableRollingStock stock, String name, String expected) {
        String text = stock.textFields.get(name).getText();
        Site.check(text.equals(expected), name + " of " + stock.getUUID() + " is " + text + " instead of " + expected);
    }

    /** Only the edited field comes from the client */
    @GameTest(template = EMPTY_STRUCTURE)
    public void linkedFieldsAreStored(GameTestHelper helper) {
        Site site = new Site(helper, 60, 5);
        site.track(0, 0, s -> s.length = 50);
        EntityScriptableRollingStock car = car(site, 25);
        // In a circle
        TextFieldConfig left = field(car, "TEXTFIELD_LEFT", "TEXTFIELD_RIGHT", "TEXTFIELD_MISSING");
        field(car, "TEXTFIELD_RIGHT", "TEXTFIELD_FRONT", "TEXTFIELD_LEFT");
        field(car, "TEXTFIELD_FRONT", "TEXTFIELD_LEFT", "TEXTFIELD_FRONT");
        field(car, "TEXTFIELD_OTHER");

        PacketCalls.receive(new TextFieldPacket(car, new TextFieldConfig(left).setText("new").setAlign(TextFieldConfig.Align.RIGHT).setGap(3)), site.player);
        EntityScriptableRollingStock again = StockTests.reload(helper, site, car, EntityScriptableRollingStock.class);
        for (String name : new String[]{"TEXTFIELD_LEFT", "TEXTFIELD_RIGHT", "TEXTFIELD_FRONT"}) {
            text(again, name, "new");
            Site.check(again.textFields.get(name).getAlign() == TextFieldConfig.Align.RIGHT, name + " has another alignment");
            // Needed to tell clients about changes by scripts
            Site.check(again.textFields.get(name).getStock() == again, name + " has lost its vehicle");
        }
        Site.check(again.textFields.get("TEXTFIELD_RIGHT").getGap() == 1, "The gap is not linked");
        text(again, "TEXTFIELD_OTHER", "old");

        // Scripts only change the field itself
        again.textFields.get("TEXTFIELD_RIGHT").setText("script");
        text(again, "TEXTFIELD_LEFT", "script");
        text(again, "TEXTFIELD_FRONT", "script");
        helper.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void globalFieldsAreStoredInTheTrain(GameTestHelper helper) {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        EntityScriptableRollingStock[] cars = {car(site, 20), car(site, 40), car(site, 70)};
        // The last one is not part of the train
        couple(cars[0], cars[1]);
        Site.check(cars[0].getTrain().size() == 2, "Train of " + cars[0].getTrain().size());

        for (EntityScriptableRollingStock car : cars) {
            field(car, "TEXTFIELD_NAME", "TEXTFIELD_BACK");
            field(car, "TEXTFIELD_BACK");
            field(car, "TEXTFIELD_NUMBER").setFilter(List.of(car == cars[0] ? "1-100" : "200-300"));
        }
        // Belongs to the model
        cars[1].textFields.get("TEXTFIELD_NAME").setResolutionX(32);

        site.move(20, 0);
        TextFieldConfig name = new TextFieldConfig(cars[0].textFields.get("TEXTFIELD_NAME")).setText("Express").setGlobal(true).setGap(4);
        PacketCalls.receive(new TextFieldPacket(cars[0], name), site.player);
        TextFieldConfig number = new TextFieldConfig(cars[0].textFields.get("TEXTFIELD_NUMBER")).setText("50").setGlobal(true).setGap(4);
        PacketCalls.receive(new TextFieldPacket(cars[0], number), site.player);

        for (int i = 0; i < 2; i++) {
            EntityScriptableRollingStock again = StockTests.reload(helper, site, cars[i], EntityScriptableRollingStock.class);
            text(again, "TEXTFIELD_NAME", "Express");
            text(again, "TEXTFIELD_BACK", "Express");
            text(again, "TEXTFIELD_NUMBER", i == 0 ? "50" : "old");
            Site.check(again.textFields.get("TEXTFIELD_NUMBER").getGap() == 4 && again.textFields.get("TEXTFIELD_NAME").getGap() == 4, "Other gap");
            Site.check(again.textFields.get("TEXTFIELD_NAME").getResolutionX() == (i == 0 ? 64 : 32), "Resolution of another vehicle");
        }
        text(cars[2], "TEXTFIELD_NAME", "old");
        helper.succeed();
    }

    static void couple(EntityCoupleableRollingStock back, EntityCoupleableRollingStock front) {
        // Both may look to either side
        CouplerType first = nearest(back, front);
        CouplerType second = nearest(front, back);
        back.setCoupledUUID(first, front.getUUID());
        front.setCoupledUUID(second, back.getUUID());
    }

    private static CouplerType nearest(EntityCoupleableRollingStock stock, EntityCoupleableRollingStock other) {
        // The couplers themselves have no position before the first tick
        Vec3d front = VecUtil.fromWrongYaw(1, stock.getRotationYaw());
        return stock.getPosition().add(front).distanceTo(other.getPosition()) < stock.getPosition().subtract(front).distanceTo(other.getPosition()) ? CouplerType.FRONT : CouplerType.BACK;
    }

    /** The definition only holds the values for new vehicles */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyVehicleHasItsOwnText(GameTestHelper helper) throws ReflectiveOperationException {
        Site site = new Site(helper, 100, 5);
        site.track(0, 0, s -> s.length = 90);
        EntityRollingStockDefinition definition = Site.definition(StockTests.BOXCAR);
        java.lang.reflect.Field fields = EntityRollingStockDefinition.class.getField("textFields");
        fields.setAccessible(true);
        Object before = fields.get(definition);
        Map<String, TextFieldConfig> templates = new HashMap<>();
        templates.put("TEXTFIELD_NAME", new TextFieldConfig("TEXTFIELD_NAME", 64, 8, config -> config.setText("default").setAvailableFonts(List.of())));
        templates.put("TEXTFIELD_NUMBER", new TextFieldConfig("TEXTFIELD_NUMBER", 64, 8, config -> config.setNumberPlate(true).setUnique(true).setFilter(List.of("1-2"))));
        EntityScriptableRollingStock[] cars = new EntityScriptableRollingStock[3];
        try {
            fields.set(definition, templates);
            for (int i = 0; i < 3; i++) {
                // There is no number left for the third one
                cars[i] = car(site, 15 + 25 * i);
            }
        } finally {
            fields.set(definition, before);
        }
        cars[0].textFields.get("TEXTFIELD_NAME").setText("changed");
        text(cars[0], "TEXTFIELD_NAME", "changed");
        text(cars[1], "TEXTFIELD_NAME", "default");
        Site.check(templates.get("TEXTFIELD_NAME").getText().equals("default"), "The definition has changed");
        Set<String> numbers = new HashSet<>();
        for (EntityScriptableRollingStock car : cars) {
            Site.check(car.textFields.get("TEXTFIELD_NAME").getStock() == car, "Belongs to another vehicle");
            numbers.add(car.textFields.get("TEXTFIELD_NUMBER").getText());
        }
        Site.check(numbers.equals(Set.of("1", "2")), "Numbers are " + numbers);
        helper.succeed();
    }
}
