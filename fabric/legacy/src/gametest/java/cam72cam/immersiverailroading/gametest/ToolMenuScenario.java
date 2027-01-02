package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityScriptableRollingStock;
import cam72cam.immersiverailroading.font.FontLoader;
import cam72cam.immersiverailroading.items.ItemTrackExchanger;
import cam72cam.immersiverailroading.library.Augment;
import cam72cam.immersiverailroading.library.CouplerAugmentMode;
import cam72cam.immersiverailroading.library.Gauge;
import cam72cam.immersiverailroading.library.GuiText;
import cam72cam.immersiverailroading.library.GuiTypes;
import cam72cam.immersiverailroading.library.LocoControlMode;
import cam72cam.immersiverailroading.library.RedstoneMode;
import cam72cam.immersiverailroading.library.StockDetectorMode;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.registry.TrackDefinition;
import cam72cam.immersiverailroading.textfield.TextFieldConfig;
import cam72cam.immersiverailroading.tile.TileRailBase;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.text.TextUtil;
import cam72cam.mod.util.Facing;

import java.util.List;
import java.util.function.Predicate;

/** Menus of the track exchanger, the augments and the text fields, from the input to the server */
class ToolMenuScenario {
    /** Where the car stands, away from everything that the scenarios before have built */
    private static final int STOCK = 30;
    private static final int ROW = -230;
    /** Parts of the model that are used as text fields */
    private static final String FIRST = "SHELL_WOOD";
    private static final String SECOND = "EXTERNAL_DOOR_1";

    private final ClientScenario game;
    private final MenuScenario menu;

    ToolMenuScenario(ClientScenario game, MenuScenario menu) {
        this.game = game;
        this.menu = menu;
    }

    void run() {
        game.step("track exchanger", this::exchanger);
        game.step("augments", this::augments);
        game.step("text fields", this::textFields);
    }

    private void hold(CustomItem item) throws Exception {
        game.server(site -> {
            new Player(site.player).setHeldItem(Player.Hand.PRIMARY, item == null ? ItemStack.EMPTY : new ItemStack(item, 1));
            return null;
        });
        ClientScenario.sleep(1000);
    }

    private void exchanger() throws Exception {
        // A new one that nothing has been written to
        hold(IRItems.ITEM_TRACK_EXCHANGER);
        Gauge gauge = Gauge.values().stream().filter(other -> !other.equals(Gauge.standard())).findFirst().get();
        menu.open(() -> GuiTypes.TRACK_EXCHANGER.open(MinecraftClient.getPlayer()));
        menu.press(GuiText.SELECTOR_GAUGE.toString(Gauge.standard()), 0);
        menu.press(gauge.toString(), 0);
        menu.close();
        exchanges("gauge " + gauge, data -> data.gauge.equals(gauge));

        List<TrackDefinition> tracks = DefinitionManager.getTracks();
        TrackDefinition track = tracks.get(tracks.size() - 1);
        menu.open(() -> GuiTypes.TRACK_EXCHANGER.open(MinecraftClient.getPlayer()));
        menu.press(GuiText.SELECTOR_TRACK.toString(tracks.get(0).name), 0);
        menu.press(track.name, 0);
        menu.close();
        exchanges("track " + track.name, data -> data.track.equals(track.trackID) && data.gauge.equals(gauge));
    }

    private void exchanges(String what, Predicate<ItemTrackExchanger.Data> expected) throws Exception {
        game.waitFor(what + " on the server", 5, () -> game.<Boolean>server(site ->
                expected.test(new ItemTrackExchanger.Data(new Player(site.player).getHeldItem(Player.Hand.PRIMARY)))));
    }

    private void augments() throws Exception {
        game.server(site -> {
            site.track(0, 0, s -> s.length = 50);
            AugmentTests.augment(null, site, 3, Augment.DETECTOR);
            AugmentTests.augment(null, site, 5, Augment.COUPLER);
            AugmentTests.augment(null, site, 7, Augment.LOCO_CONTROL);
            AugmentTests.augment(null, site, 9, Augment.ACTUATOR);
            return null;
        });
        game.look(6, 2, -4, 0, 20);
        hold(null);

        // Both filters, the second one is still empty after the first
        openAugment(3);
        menu.fill("", "ab");
        menu.fill("", "c");
        menu.press(GuiText.SELECTOR_AUGMENT_DETECT + TextUtil.translate(StockDetectorMode.SIMPLE.toString()), 0);
        menu.close();
        augment(3, p -> p.positiveFilter.equals("ab") && p.negativeFilter.equals("c") && p.stockDetectorMode == StockDetectorMode.SPEED);
        openAugment(3);
        menu.fill("ab", "d");
        ClientScenario.check(menu.shows("d") && menu.shows("c"), "The filters are not shown again");
        menu.close();
        augment(3, p -> p.positiveFilter.equals("d") && p.negativeFilter.equals("c") && p.stockDetectorMode == StockDetectorMode.SPEED);

        openAugment(5);
        menu.press(GuiText.SELECTOR_AUGMENT_REDSTONE + TextUtil.translate(RedstoneMode.ENABLED.toString()), 0);
        menu.press(GuiText.SELECTOR_AUGMENT_PUSHPULL.toString(), 0);
        menu.press(GuiText.SELECTOR_AUGMENT_COUPLER + TextUtil.translate(CouplerAugmentMode.ENGAGED.toString()), 0);
        menu.close();
        augment(5, p -> p.redstoneMode == RedstoneMode.REQUIRED && !p.pushpull && p.couplerAugmentMode == CouplerAugmentMode.DISENGAGED);

        openAugment(7);
        menu.press(GuiText.SELECTOR_AUGMENT_CONTROL + TextUtil.translate(LocoControlMode.THROTTLE.toString()), 0);
        menu.close();
        augment(7, p -> p.locoControlMode == LocoControlMode.REVERSER);

        // The field for the doors is the first one
        openAugment(9);
        menu.fill("", "x");
        menu.close();
        augment(9, p -> p.doorActuatorFilter.equals("x") && p.positiveFilter.isEmpty() && p.negativeFilter.isEmpty());
    }

    private static TileRailBase here(int x) {
        return MinecraftClient.getPlayer().getWorld().getBlockEntity(new Vec3i(x, Site.GRASS + 1, 0), TileRailBase.class);
    }

    private void openAugment(int x) throws Exception {
        game.waitFor("augment", 20, () -> game.<Boolean>client(() -> here(x) != null && here(x).getAugment() != null));
        menu.open(() -> here(x).onClick(MinecraftClient.getPlayer(), Player.Hand.PRIMARY, Facing.UP, Vec3d.ZERO));
    }

    private void augment(int x, Predicate<Augment.Properties> expected) throws Exception {
        game.waitFor("augment at " + x + " on the server", 5, () -> game.<Boolean>server(site -> expected.test(site.rail(x, 1, 0).getAugmentProperties())));
        // The menu shows what the client knows
        game.waitFor("augment at " + x + " on the client", 5, () -> game.<Boolean>client(() -> expected.test(here(x).getAugmentProperties())));
    }

    private void textFields() throws Exception {
        game.look(STOCK, 3, ROW - 8, 0, 20);
        EntityScriptableRollingStock car = game.server(site -> {
            site.track(0, ROW, s -> s.length = 50);
            return site.stock(IRItems.ITEM_ROLLING_STOCK, StockTests.BOXCAR, EntityScriptableRollingStock.class, STOCK, ROW);
        });
        game.look(STOCK, 1, ROW - 4, 0, 10);
        hold(IRItems.ITEM_TYPEWRITER);
        game.server(site -> {
            for (String name : new String[]{FIRST, SECOND}) {
                TextFieldConfig field = new TextFieldConfig(name, 64, 8, c -> c.setText("old " + name.length()).setGap(3).setAvailableFonts(List.of(FontLoader.DEFAULT)));
                car.initTextField(field);
                car.onTextFieldChange(field);
            }
            return null;
        });
        game.waitFor("looking at the car", 20, () -> game.<Boolean>client(() -> seen(car) != null && seen(car).textFields.size() == 2
                && MinecraftClient.getEntityMouseOver() != null && MinecraftClient.getEntityMouseOver().getUUID().equals(car.getUUID())));

        openTextFields(car);
        String shown = game.client(() -> menu.shows("old 10")) ? FIRST : SECOND;
        menu.fill("old " + shown.length(), "New");
        menu.fill("#FFFFFF", "#00ff00");
        // Full brightness is above the one for the whole train
        menu.press("false", 0);
        menu.press("LEFT", 0);
        menu.press("CENTER", 0);
        // Gap, spacing and scale
        menu.press("\u25B2", 0);
        menu.press("\u25B2", 1);
        menu.press("\u25B2", 2);
        // Long enough for it to be drawn again
        ClientScenario.sleep(2000);
        game.shot("text_field");
        menu.close();
        Predicate<TextFieldConfig> changed = c -> c.getText().equals("New") && c.getColor().toString().equalsIgnoreCase("#00ff00") && c.isFullbright() && !c.isGlobal()
                && c.getAlign() == TextFieldConfig.Align.RIGHT && c.getVerticalAlign() == TextFieldConfig.VerticalAlign.BOTTOM
                && c.getGap() == 4 && c.getOffset() == 1 && c.getScale() == 1.5f;
        textField(car, shown, changed);

        // The other one from the list. The train may be somewhere else until the menu is there.
        game.look(STOCK, 1, ROW - 4, 180, 10);
        hold(IRItems.ITEM_TYPEWRITER);
        ClientScenario.check(game.<Boolean>client(() -> MinecraftClient.getEntityMouseOver() == null), "Still looking at the car");
        String other = shown.equals(FIRST) ? SECOND : FIRST;
        openTextFields(car);
        menu.press(shown, 0);
        menu.press(other, 0);
        menu.fill("old " + other.length(), "Two");
        menu.press("false", 1);
        menu.close();
        textField(car, other, c -> c.getText().equals("Two") && c.isGlobal() && !c.isFullbright() && c.getGap() == 3);
        textField(car, shown, changed);
    }

    private void openTextFields(EntityScriptableRollingStock car) throws Exception {
        menu.open(() -> game.interact(seen(car).internal));
    }

    private static EntityScriptableRollingStock seen(EntityScriptableRollingStock car) {
        return MinecraftClient.getPlayer().getWorld().getEntity(car.getUUID(), EntityScriptableRollingStock.class);
    }

    private static String text(TextFieldConfig c) {
        return String.join(", ", c.getText(), c.getColor().toString(), "bright " + c.isFullbright(), "global " + c.isGlobal(), c.getAlign().toString(), c.getVerticalAlign().toString(),
                "gap " + c.getGap(), "offset " + c.getOffset(), "scale " + c.getScale());
    }

    private void textField(EntityScriptableRollingStock car, String name, Predicate<TextFieldConfig> expected) throws Exception {
        ClientScenario.sleep(1000);
        TextFieldConfig there = game.server(site -> new TextFieldConfig(car.textFields.get(name)));
        TextFieldConfig here = game.client(() -> new TextFieldConfig(seen(car).textFields.get(name)));
        ClientScenario.check(expected.test(there), name + " on the server: " + text(there));
        ClientScenario.check(expected.test(here), name + " on the client: " + text(here));
    }
}
