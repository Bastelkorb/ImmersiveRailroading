package cam72cam.immersiverailroading.gui.overlay;

import cam72cam.immersiverailroading.ConfigGraphics;
import cam72cam.immersiverailroading.remote_control.RemoteControlData;
import cam72cam.immersiverailroading.util.DataBlock;
import cam72cam.immersiverailroading.util.JSON;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The same elements in the GUI of a vehicle and in the one of the remote control */
public class OverlayValueTest {
    private static DataBlock json(String content) throws IOException {
        return JSON.parse(new ByteArrayInputStream(("{" + content + "}").getBytes(StandardCharsets.UTF_8)));
    }

    /** Draws something with this value, in both GUIs */
    private static void check(float value, String options, float expected) throws IOException {
        ConfigGraphics.settings.put("test", value);
        assertEquals(expected, new GuiBuilder(json("\"setting\": \"test\"" + options)).getValue(null), 1e-6, "GUI, " + value + options);

        RemoteControlData data = new RemoteControlData();
        data.throttle = value;
        assertEquals(expected, new RemoteOverlay(json("\"readout\": \"THROTTLE\"" + options)).getValue(data), 1e-6, "Remote control, " + value + options);
    }

    @Test
    public void clamp() throws IOException {
        for (float value : new float[]{0, 0.3f, 1, 2.5f, -0.3f, -2.5f, -3}) {
            check(value, "", value);
            check(value, ", \"clamp\": \"FLOOR\"", (float) Math.floor(value));
            check(value, ", \"clamp\": \"CEIL\"", (float) Math.ceil(value));
            check(value, ", \"clamp\": \"floor\"", (float) Math.floor(value));
        }
    }

    @Test
    public void clampAndInvert() throws IOException {
        check(0.3f, ", \"invert\": true", 0.7f);
        check(0.3f, ", \"invert\": true, \"clamp\": \"FLOOR\"", 1);
        check(0.3f, ", \"invert\": true, \"clamp\": \"CEIL\"", 0);
        check(1, ", \"invert\": true, \"clamp\": \"FLOOR\"", 0);
        check(-0.5f, ", \"invert\": true, \"clamp\": \"FLOOR\"", 2);
    }

    private static void release(float value, String options, float expected) throws IOException {
        RemoteControlData data = new RemoteControlData();
        data.throttle = value;
        RemoteOverlay overlay = new RemoteOverlay(json("\"readout\": \"THROTTLE\"" + options));
        assertEquals(expected, overlay.getReleasedValue(overlay.getValue(data), value), 1e-6, value + options);
    }

    @Test
    public void toggle() throws IOException {
        for (String invert : new String[]{"", ", \"invert\": true"}) {
            release(0, ", \"toggle\": true" + invert, 1);
            release(1, ", \"toggle\": true" + invert, 0);
            release(0.4f, ", \"toggle\": true, \"clamp\": \"FLOOR\"" + invert, 1);
            release(0.4f, ", \"toggle\": true, \"clamp\": \"CEIL\"" + invert, 0);
        }
    }

    /** They stay where they are, and do not jump to the other side or to the next whole number */
    @Test
    public void sliders() throws IOException {
        for (String options : new String[]{"", ", \"invert\": true", ", \"clamp\": \"FLOOR\"", ", \"clamp\": \"CEIL\", \"invert\": true"}) {
            release(0.4f, options, 0.4f);
        }
    }
}
