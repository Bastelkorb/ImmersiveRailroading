package cam72cam.immersiverailroading.gui.overlay;

import cam72cam.immersiverailroading.gui.overlay.GuiBuilder.ClampMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class ClampModeTest {
    private static void check(float value, float floor, float ceil) {
        assertEquals(floor, ClampMode.FLOOR.apply(value), "Floor of " + value);
        assertEquals(ceil, ClampMode.CEIL.apply(value), "Ceil of " + value);
        assertEquals(value, ClampMode.NONE.apply(value));
    }

    @Test
    public void positive() {
        check(0.01f, 0, 1);
        check(0.5f, 0, 1);
        check(0.96f, 0, 1);
        check(0.999f, 0, 1);
        check(1.2f, 1, 2);
        check(41.7f, 41, 42);
    }

    @Test
    public void negative() {
        check(-0.5f, -1, 0);
        check(-1.2f, -2, -1);
        check(-41.7f, -42, -41);
    }

    @Test
    public void integers() {
        for (int i = -100; i <= 100; i++) {
            check(i, i, i);
        }
    }

    /** Ten steps of a tenth are not exactly one */
    @Test
    public void sumsOfFloats() {
        float sum = 0;
        for (int i = 0; i < 10; i++) {
            sum += 0.1f;
        }
        assertEquals(1, ClampMode.FLOOR.apply(sum));
        assertEquals(1, ClampMode.CEIL.apply(sum));
    }

    @Test
    public void names() {
        assertEquals(ClampMode.FLOOR, ClampMode.from("FLOOR"));
        assertEquals(ClampMode.CEIL, ClampMode.from("ceil"));
        assertEquals(ClampMode.NONE, ClampMode.from(null));
    }
}
