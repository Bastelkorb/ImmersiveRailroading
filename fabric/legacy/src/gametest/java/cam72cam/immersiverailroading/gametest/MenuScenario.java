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
import cam72cam.mod.gui.screen.Button;
import cam72cam.mod.gui.screen.ScreenBuilder;
import cam72cam.mod.gui.screen.TextField;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Hand;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Text fields, buttons and sliders of the menu for tracks, from the input to the item on the server */
public class MenuScenario {
    private static final int LEFT = 0;
    private static final int RIGHT = 1;
    private static final int ENTER = org.lwjgl.input.Keyboard.KEY_RETURN;
    private static final int BACKSPACE = org.lwjgl.input.Keyboard.KEY_BACK;

    private final ClientScenario game;
    private final MinecraftClient mc = MinecraftClient.getInstance();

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
                site.player.equipStack(Hand.MAIN_HAND, blueprint.internal);
                return null;
            });
            ClientScenario.sleep(1000);

            // A number, with a letter that is refused, and the enter key
            open();
            click(field("10"), 0.9, LEFT);
            key(BACKSPACE, '\b');
            key(BACKSPACE, '\b');
            type('3');
            type('x');
            type('7');
            ClientScenario.check(game.client(() -> field("37")) != null, "The field does not show 37");
            key(ENTER, '\r');
            game.waitFor("closed by enter", 5, () -> mc.currentScreen == null);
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
        ClientScenario.check(mc.currentScreen != null, "No menu");
    }

    /** Like the escape key */
    void close() throws Exception {
        key(org.lwjgl.input.Keyboard.KEY_ESCAPE, (char) 27);
        game.waitFor("closed", 5, () -> mc.currentScreen == null);
    }

    /** Replaces the whole text of a field */
    void fill(String old, String text) throws Exception {
        // Behind the last letter
        click(field(old), 0.99, LEFT);
        for (int i = 0; i < old.length(); i++) {
            key(BACKSPACE, '\b');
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
                expected.test(RailSettings.from(new ItemStack(site.player.getStackInHand(Hand.MAIN_HAND))))));
    }

    /** The mod itself has no use for these from outside */
    @SuppressWarnings("unchecked")
    private static <T> T get(Class<?> owner, Object object, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return (T) field.get(object);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Found by its parameters, as the names are different outside of the development environment */
    private void call(Class<?>[] types, Object... values) {
        for (Method method : ScreenBuilder.class.getDeclaredMethods()) {
            if (method.getReturnType() == void.class && java.util.Arrays.equals(method.getParameterTypes(), types) && !method.isSynthetic()) {
                try {
                    method.setAccessible(true);
                    method.invoke(mc.currentScreen, values);
                    return;
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        }
        throw new IllegalStateException("No such method");
    }

    private TextField field(String value) {
        List<TextField> fields = get(ScreenBuilder.class, mc.currentScreen, "textFields");
        return fields.stream().filter(field -> field.isVisible() && field.getText().equals(value)).findFirst().orElse(null);
    }

    private Button button(String text) {
        return button(text, 0);
    }

    private Button button(String text, int index) {
        Map<ButtonWidget, Button> buttons = get(ScreenBuilder.class, mc.currentScreen, "buttonMap");
        return buttons.values().stream().filter(button -> button.isVisible() && button.getText().equals(text))
                .sorted(java.util.Comparator.comparingInt(button -> MenuScenario.<ButtonWidget>get(Button.class, button, "button").y)).skip(index).findFirst()
                .orElseThrow(() -> new IllegalStateException("No button " + text + ", but " + buttons.values().stream().map(Button::getText).toList()));
    }

    /** @param part How far to the right within the widget */
    private void click(TextField field, double part, int button) throws Exception {
        ClientScenario.check(field != null, "No such text field");
        TextFieldWidget widget = get(TextField.class, field, "internal");
        click((int) (widget.x + (widget.getInnerWidth() + 8) * part), widget.y + 8, button);
    }

    private void click(Button shown, double part, int button) throws Exception {
        ButtonWidget widget = get(Button.class, shown, "button");
        int x = (int) (widget.x + widget.getWidth() * part);
        int y = widget.y + 8;
        // Both at once, a slider would follow the real mouse in between
        game.client(() -> {
            call(new Class[]{int.class, int.class, int.class}, x, y, button);
            widget.mouseReleased(x, y);
            return null;
        });
        ClientScenario.sleep(200);
    }

    private void click(int x, int y, int button) throws Exception {
        game.client(() -> {
            call(new Class[]{int.class, int.class, int.class}, x, y, button);
            return null;
        });
        ClientScenario.sleep(200);
    }

    private void type(char c) {
        key(0, c);
    }

    private void key(int key, char c) {
        game.client(() -> {
            call(new Class[]{char.class, int.class}, c, key);
            return null;
        });
    }
}
