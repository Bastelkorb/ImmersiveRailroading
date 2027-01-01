package cam72cam.mod.config;

import cam72cam.immersiverailroading.Config;
import cam72cam.immersiverailroading.library.BrakeMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Files that were written by the Forge version and older ones of this mod */
public class ConfigFileTest {
    private final BrakeMode before = Config.ImmersionConfig.brakeMode;

    @AfterEach
    void reset() {
        Config.ImmersionConfig.brakeMode = before;
    }

    private static ConfigFile.PropertyClass read(String... options) {
        List<String> lines = new ArrayList<>();
        lines.add("Immersion Level {");
        lines.addAll(Arrays.asList(options));
        lines.add("}");
        ConfigFile.PropertyClass config = new ConfigFile.PropertyClass(Config.ImmersionConfig.class);
        config.read(lines);
        assertTrue(lines.isEmpty());
        return config;
    }

    @Test
    void instantBrakesAreTakenOver() {
        Config.ImmersionConfig.brakeMode = BrakeMode.DEFAULT;
        ConfigFile.PropertyClass config = read("B:Disable Independent Throttle=true", "B:Instant Brake Pressure=true", "B:slackEnabled=true");
        assertEquals(BrakeMode.INSTANT, Config.ImmersionConfig.brakeMode);
        List<String> written = config.write();
        assertTrue(written.contains("    S:Brake Mode=INSTANT"), written::toString);
        assertTrue(written.stream().noneMatch(line -> line.contains("Instant Brake Pressure=")), written::toString);
    }

    @Test
    void otherwiseTheDefaultStays() {
        Config.ImmersionConfig.brakeMode = BrakeMode.DEFAULT;
        read("B:Instant Brake Pressure=false");
        assertEquals(BrakeMode.DEFAULT, Config.ImmersionConfig.brakeMode);
        read("B:Instant Brake Pressure=nonsense");
        assertEquals(BrakeMode.DEFAULT, Config.ImmersionConfig.brakeMode);
    }

    @Test
    void newOptionWins() {
        read("B:Instant Brake Pressure=true", "S:Brake Mode=REALISTIC");
        assertEquals(BrakeMode.REALISTIC, Config.ImmersionConfig.brakeMode);
        read("S:Brake Mode=DEFAULT", "B:Instant Brake Pressure=true");
        assertEquals(BrakeMode.DEFAULT, Config.ImmersionConfig.brakeMode);
    }
}
