package cam72cam.immersiverailroading.physics;

import cam72cam.immersiverailroading.util.Speed;
import cam72cam.mod.math.Vec3d;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TickPosTest {
    private static TickPos at(int tick, double x, float yaw) {
        return new TickPos(tick, Speed.ZERO, new Vec3d(x, 0, 0), yaw, yaw, yaw, 0, 0, 0, 0, false);
    }

    @Test
    void movesSmoothlyBetweenTicks() {
        TickPos pos = TickPos.skew(at(4, 10, 20), at(5, 12, 30), 4.25);
        assertEquals(10.5, pos.position.x, 1e-6);
        assertEquals(22.5, pos.rotationYaw, 1e-4);
        assertEquals(4, pos.tickID);
    }

    @Test
    void turnsTheShortWayAroundNorth() {
        assertEquals(0, TickPos.skew(at(0, 0, 350), at(1, 0, 10), 0.5).rotationYaw, 1e-4);
        assertEquals(360, TickPos.skew(at(0, 0, 10), at(1, 0, 350), 0.5).rotationYaw, 1e-4);
    }
}
