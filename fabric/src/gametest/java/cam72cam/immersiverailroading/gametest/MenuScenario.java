package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.items.nbt.RailSettings;
import cam72cam.immersiverailroading.library.GuiText;
import cam72cam.immersiverailroading.library.GuiTypes;
import cam72cam.immersiverailroading.library.TrackDirection;
import cam72cam.immersiverailroading.library.TrackItems;
import cam72cam.mod.entity.Player;
import cam72cam.mod.item.ItemStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.world.InteractionHand;

import java.util.function.Predicate;

/** Text fields, buttons and sliders of the menu for tracks, from the input to the item on the server */
public class MenuScenario {
    private static final int LEFT = /*? if >=26.3 {*//*1*//*?} else {*/0/*?}*/;
    private static final int RIGHT = /*? if >=26.3 {*//*3*//*?} else {*/1/*?}*/;
    private static final int ENTER = /*? if >=26.3 {*//*com.mojang.blaze3d.platform.InputConstants.KEY_RETURN*//*?} else {*/257/*?}*/;
    private static final int BACKSPACE = /*? if >=26.3 {*//*com.mojang.blaze3d.platform.InputConstants.KEY_BACKSPACE*//*?} else {*/259/*?}*/;

    private final ClientScenario game;
    private final Minecraft mc = Minecraft.getInstance();

    MenuScenario(ClientScenario game) {
        this.game = game;
    }

    void run() {
        game.step("menus", () -> {
            game.server(site -> {
                ItemStack blueprint = new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1);
                RailSettings.from(blueprint).with(s -> {
                    s.type = TrackItems.SWITCH;
                    s.length = 10;
                    s.degrees = 90;
                    s.direction = TrackDirection.NONE;
                }).write(blueprint);
                site.player.setItemInHand(InteractionHand.MAIN_HAND, blueprint.internal());
                return null;
            });
            ClientScenario.sleep(1000);

            // A number, with a letter that is refused, and the enter key
            open();
            click(field("10"), 0.9, LEFT);
            key(BACKSPACE);
            key(BACKSPACE);
            type('3');
            type('x');
            type('7');
            ClientScenario.check(game.client(() -> field("37")) != null, "The fields show " + game.client(() -> mc.screen.children().stream().filter(c -> c instanceof EditBox).map(c -> ((EditBox) c).getValue()).toList()));
            key(ENTER);
            game.waitFor("closed by enter", 5, () -> mc.screen == null);
            expect("length 37", s -> s.length == 37);

            // Forwards with the left button, backwards with the right one
            open();
            click(button(GuiText.SELECTOR_DIRECTION.toString(TrackDirection.NONE)), 0.5, LEFT);
            close();
            expect("direction " + TrackDirection.RIGHT, s -> s.direction == TrackDirection.RIGHT);
            open();
            click(button(GuiText.SELECTOR_DIRECTION.toString(TrackDirection.RIGHT)), 0.5, RIGHT);
            close();
            expect("direction " + TrackDirection.NONE, s -> s.direction == TrackDirection.NONE);

            // The slider for the angle
            open();
            click(button(GuiText.SELECTOR_QUARTERS.toString(90.0)), 0.02, LEFT);
            close();
            expect("small angle", s -> s.degrees <= 90F / Config.ConfigBalance.AnglePlacementSegmentation + 0.01);
            expect("the rest as before", s -> s.length == 37 && s.type == TrackItems.SWITCH);
        });
        new ToolMenuScenario(game, this).run();
    }

    private void open() throws Exception {
        open(() -> GuiTypes.RAIL.open(new Player(mc.player)));
    }

    void open(Runnable action) throws Exception {
        game.client(() -> {
            action.run();
            return null;
        });
        ClientScenario.sleep(500);
        ClientScenario.check(mc.screen != null, "No menu");
    }

    /** Like the escape key */
    void close() throws Exception {
        key(256);
        game.waitFor("closed", 5, () -> mc.screen == null);
    }

    /** Replaces the whole text of a field */
    void fill(String old, String text) throws Exception {
        // Behind the last letter
        click(field(old), 0.99, LEFT);
        for (int i = 0; i < old.length(); i++) {
            key(BACKSPACE);
        }
        for (char c : text.toCharArray()) {
            type(c);
        }
        ClientScenario.sleep(200);
    }

    boolean shows(String value) {
        return field(value) != null;
    }

    /** @param index From the top, if there are more with the same text */
    void press(String text, int index) throws Exception {
        click(button(text, index), 0.5, LEFT);
    }

    private void expect(String what, Predicate<RailSettings> expected) throws Exception {
        game.waitFor(what + " on the server", 5, () -> game.<Boolean>server(site ->
                expected.test(RailSettings.from(new ItemStack(site.player.getMainHandItem())))));
    }

    private EditBox field(String value) {
        return mc.screen.children().stream().filter(c -> c instanceof EditBox box && box.isVisible() && box.getValue().equals(value))
                .map(c -> (EditBox) c).findFirst().orElse(null);
    }

    private AbstractWidget button(String text) {
        return button(text, 0);
    }

    private AbstractWidget button(String text, int index) {
        int found = 0;
        StringBuilder all = new StringBuilder();
        for (var child : mc.screen.children()) {
            if (child instanceof AbstractWidget widget && !(child instanceof EditBox) && widget./*? if >=26.4 {*//*isVisible()*//*?} else {*/visible/*?}*/) {
                String shown = widget.getMessage()/*? if >=1.16 {*/.getString()/*?}*/;
                if (shown.equals(text) && found++ == index) {
                    return widget;
                }
                all.append(shown).append("; ");
            }
        }
        throw new IllegalStateException("No button " + text + ", but " + all);
    }

    /** @param part How far to the right within the widget */
    private void click(AbstractWidget widget, double part, int button) throws Exception {
        ClientScenario.check(widget != null, "Nothing to click at");
        double x = widget./*? if >=1.19.3 {*/getX()/*?} else {*//*x*//*?}*/ + widget.getWidth() * part;
        double y = widget./*? if >=1.19.3 {*/getY()/*?} else {*//*y*//*?}*/ + 8;
        game.client(() -> {
            //? if >=1.21.11 {
            /*var event = new net.minecraft.client.input.MouseButtonEvent(x, y, new net.minecraft.client.input.MouseButtonInfo(button, 0));
            mc.screen.mouseClicked(event, false);
            mc.screen.mouseReleased(event);
            *///?} else {
            mc.screen.mouseClicked(x, y, button);
            mc.screen.mouseReleased(x, y, button);
            //?}
            return null;
        });
        ClientScenario.sleep(200);
    }

    private void type(char c) throws Exception {
        game.client(() -> mc.screen.charTyped(/*? if >=26.1 {*//*new net.minecraft.client.input.CharacterEvent(c)*//*?} else if >=1.21.11 {*//*new net.minecraft.client.input.CharacterEvent(c, 0)*//*?} else {*/c, 0/*?}*/));
    }

    private void key(int key) throws Exception {
        //? if >=26.3 {
        /*int position = key == 256 ? com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE : key;
        // What is printed on the key as well, by the numbers of SDL
        int code = key == 256 ? 27 : key == ENTER ? 13 : 8;
        game.client(() -> mc.screen.keyPressed(new net.minecraft.client.input.KeyEvent(position, code, 0/^? if >=26.4 {^//^, false^//^?}^/)));
        *///?} else {
        // The second number depends on the system
        int scan = org.lwjgl.glfw.GLFW.glfwGetKeyScancode(key);
        game.client(() -> mc.screen.keyPressed(/*? if >=1.21.11 {*//*new net.minecraft.client.input.KeyEvent(key, scan, 0)*//*?} else {*/key, scan, 0/*?}*/));
        //?}
    }
}
