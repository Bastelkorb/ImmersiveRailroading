package cam72cam.mod.input;

import net.legacyfabric.fabric.api.client.keybinding.v1.KeyBindingHelper;
import cam72cam.mod.event.ClientEvents;
import it.unimi.dsi.fastutil.ints.Int2ObjectArrayMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import org.jetbrains.annotations.Nullable;

@Environment(EnvType.CLIENT)
public class Keyboard {
    private static final Int2ObjectArrayMap<KeyCode> keycodes = new Int2ObjectArrayMap<>();

    public enum KeyCode {
        ESCAPE(org.lwjgl.input.Keyboard.KEY_ESCAPE),
        NUM1(org.lwjgl.input.Keyboard.KEY_1),
        NUM2(org.lwjgl.input.Keyboard.KEY_2),
        NUM3(org.lwjgl.input.Keyboard.KEY_3),
        NUM4(org.lwjgl.input.Keyboard.KEY_4),
        NUM5(org.lwjgl.input.Keyboard.KEY_5),
        NUM6(org.lwjgl.input.Keyboard.KEY_6),
        NUM7(org.lwjgl.input.Keyboard.KEY_7),
        NUM8(org.lwjgl.input.Keyboard.KEY_8),
        NUM9(org.lwjgl.input.Keyboard.KEY_9),
        NUM0(org.lwjgl.input.Keyboard.KEY_0),
        MINUS(org.lwjgl.input.Keyboard.KEY_MINUS),
        EQUALS(org.lwjgl.input.Keyboard.KEY_EQUALS),
        BACK(org.lwjgl.input.Keyboard.KEY_BACK),
        TAB(org.lwjgl.input.Keyboard.KEY_TAB),
        Q(org.lwjgl.input.Keyboard.KEY_Q),
        W(org.lwjgl.input.Keyboard.KEY_W),
        E(org.lwjgl.input.Keyboard.KEY_E),
        R(org.lwjgl.input.Keyboard.KEY_R),
        T(org.lwjgl.input.Keyboard.KEY_T),
        Y(org.lwjgl.input.Keyboard.KEY_Y),
        U(org.lwjgl.input.Keyboard.KEY_U),
        I(org.lwjgl.input.Keyboard.KEY_I),
        O(org.lwjgl.input.Keyboard.KEY_O),
        P(org.lwjgl.input.Keyboard.KEY_P),
        LBRACKET(org.lwjgl.input.Keyboard.KEY_LBRACKET),
        RBRACKET(org.lwjgl.input.Keyboard.KEY_RBRACKET),
        RETURN(org.lwjgl.input.Keyboard.KEY_RETURN),
        LCONTROL(org.lwjgl.input.Keyboard.KEY_LCONTROL),
        A(org.lwjgl.input.Keyboard.KEY_A),
        S(org.lwjgl.input.Keyboard.KEY_S),
        D(org.lwjgl.input.Keyboard.KEY_D),
        F(org.lwjgl.input.Keyboard.KEY_F),
        G(org.lwjgl.input.Keyboard.KEY_G),
        H(org.lwjgl.input.Keyboard.KEY_H),
        J(org.lwjgl.input.Keyboard.KEY_J),
        K(org.lwjgl.input.Keyboard.KEY_K),
        L(org.lwjgl.input.Keyboard.KEY_L),
        SEMICOLON(org.lwjgl.input.Keyboard.KEY_SEMICOLON),
        APOSTROPHE(org.lwjgl.input.Keyboard.KEY_APOSTROPHE),
        GRAVE(org.lwjgl.input.Keyboard.KEY_GRAVE),
        LSHIFT(org.lwjgl.input.Keyboard.KEY_LSHIFT),
        BACKSLASH(org.lwjgl.input.Keyboard.KEY_BACKSLASH),
        Z(org.lwjgl.input.Keyboard.KEY_Z),
        X(org.lwjgl.input.Keyboard.KEY_X),
        C(org.lwjgl.input.Keyboard.KEY_C),
        V(org.lwjgl.input.Keyboard.KEY_V),
        B(org.lwjgl.input.Keyboard.KEY_B),
        N(org.lwjgl.input.Keyboard.KEY_N),
        M(org.lwjgl.input.Keyboard.KEY_M),
        COMMA(org.lwjgl.input.Keyboard.KEY_COMMA),
        PERIOD(org.lwjgl.input.Keyboard.KEY_PERIOD),
        SLASH(org.lwjgl.input.Keyboard.KEY_SLASH),
        RSHIFT(org.lwjgl.input.Keyboard.KEY_RSHIFT),
        MULTIPLY(org.lwjgl.input.Keyboard.KEY_MULTIPLY),
        LMENU(org.lwjgl.input.Keyboard.KEY_LMENU),
        SPACE(org.lwjgl.input.Keyboard.KEY_SPACE),
        CAPITAL(org.lwjgl.input.Keyboard.KEY_CAPITAL),
        F1(org.lwjgl.input.Keyboard.KEY_F1),
        F2(org.lwjgl.input.Keyboard.KEY_F2),
        F3(org.lwjgl.input.Keyboard.KEY_F3),
        F4(org.lwjgl.input.Keyboard.KEY_F4),
        F5(org.lwjgl.input.Keyboard.KEY_F5),
        F6(org.lwjgl.input.Keyboard.KEY_F6),
        F7(org.lwjgl.input.Keyboard.KEY_F7),
        F8(org.lwjgl.input.Keyboard.KEY_F8),
        F9(org.lwjgl.input.Keyboard.KEY_F9),
        F10(org.lwjgl.input.Keyboard.KEY_F10),
        NUMLOCK(org.lwjgl.input.Keyboard.KEY_NUMLOCK),
        SCROLL(org.lwjgl.input.Keyboard.KEY_SCROLL),
        NUMPAD7(org.lwjgl.input.Keyboard.KEY_NUMPAD7),
        NUMPAD8(org.lwjgl.input.Keyboard.KEY_NUMPAD8),
        NUMPAD9(org.lwjgl.input.Keyboard.KEY_NUMPAD9),
        SUBTRACT(org.lwjgl.input.Keyboard.KEY_SUBTRACT),
        NUMPAD4(org.lwjgl.input.Keyboard.KEY_NUMPAD4),
        NUMPAD5(org.lwjgl.input.Keyboard.KEY_NUMPAD5),
        NUMPAD6(org.lwjgl.input.Keyboard.KEY_NUMPAD6),
        ADD(org.lwjgl.input.Keyboard.KEY_ADD),
        NUMPAD1(org.lwjgl.input.Keyboard.KEY_NUMPAD1),
        NUMPAD2(org.lwjgl.input.Keyboard.KEY_NUMPAD2),
        NUMPAD3(org.lwjgl.input.Keyboard.KEY_NUMPAD3),
        NUMPAD0(org.lwjgl.input.Keyboard.KEY_NUMPAD0),
        DECIMAL(org.lwjgl.input.Keyboard.KEY_DECIMAL),
        F11(org.lwjgl.input.Keyboard.KEY_F11),
        F12(org.lwjgl.input.Keyboard.KEY_F12),
        F13(org.lwjgl.input.Keyboard.KEY_F13),
        F14(org.lwjgl.input.Keyboard.KEY_F14),
        F15(org.lwjgl.input.Keyboard.KEY_F15),
        F16(org.lwjgl.input.Keyboard.KEY_F16),
        F17(org.lwjgl.input.Keyboard.KEY_F17),
        F18(org.lwjgl.input.Keyboard.KEY_F18),
        F19(org.lwjgl.input.Keyboard.KEY_F19),
        NUMPADEQUALS(org.lwjgl.input.Keyboard.KEY_NUMPADEQUALS),
        COLON(org.lwjgl.input.Keyboard.KEY_COLON),
        NUMPADENTER(org.lwjgl.input.Keyboard.KEY_NUMPADENTER),
        RCONTROL(org.lwjgl.input.Keyboard.KEY_RCONTROL),
        DIVIDE(org.lwjgl.input.Keyboard.KEY_DIVIDE),
        PAUSE(org.lwjgl.input.Keyboard.KEY_PAUSE),
        HOME(org.lwjgl.input.Keyboard.KEY_HOME),
        UP(org.lwjgl.input.Keyboard.KEY_UP),
        LEFT(org.lwjgl.input.Keyboard.KEY_LEFT),
        RIGHT(org.lwjgl.input.Keyboard.KEY_RIGHT),
        END(org.lwjgl.input.Keyboard.KEY_END),
        DOWN(org.lwjgl.input.Keyboard.KEY_DOWN),
        INSERT(org.lwjgl.input.Keyboard.KEY_INSERT),
        DELETE(org.lwjgl.input.Keyboard.KEY_DELETE),
        LMETA(org.lwjgl.input.Keyboard.KEY_LMETA),
        RMETA(org.lwjgl.input.Keyboard.KEY_RMETA);

        private final int code;

        KeyCode(int code) {
            this.code = code;
            keycodes.put(code, this);
        }

        public static @Nullable KeyCode of(int code) {
            return keycodes.get(code);
        }
    }

    /** Registers a keybind */
    public static void registerKey(String name, KeyCode keyCode, String category, Runnable handler) {
        KeyBinding key = new KeyBinding(name, keyCode.code, category);
        KeyBindingHelper.registerKeyBinding(key);
        ClientEvents.TICK.subscribe(() -> {
            if (isKeyBindingDown(key)) {
                handler.run();
            }
        });
    }

    /** Vanilla only knows one binding per key, but several of ours may share a key (ex: all of the brakes) */
    private static boolean isKeyBindingDown(KeyBinding binding) {
        int code = binding.getCode();
        MinecraftClient minecraft = MinecraftClient.getInstance();
        if (code == org.lwjgl.input.Keyboard.KEY_NONE || minecraft.currentScreen != null || minecraft.player == null) {
            return false;
        }
        // Buttons of the mouse have negative codes, those of other devices do not exist here
        return code < 0 ? org.lwjgl.input.Mouse.isButtonDown(code + 100) : code < org.lwjgl.input.Keyboard.KEYBOARD_SIZE && org.lwjgl.input.Keyboard.isKeyDown(code);
    }

    public static boolean isKeyDown(KeyCode keyCode) {
        return org.lwjgl.input.Keyboard.isKeyDown(keyCode.code);
    }

    public static boolean isCtrlKeyDown() {
        return Screen.hasControlDown();
    }

    public static boolean isShiftKeyDown() {
        return Screen.hasShiftDown();
    }

    public static boolean isAltKeyDown() {
        return Screen.hasAltDown();
    }
}
