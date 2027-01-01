package cam72cam.immersiverailroading.util;

import cam72cam.mod.math.Vec3d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import util.Matrix4;

import static org.junit.jupiter.api.Assertions.*;

class GeometryTest {
    private static void assertClose(Vec3d expected, Vec3d actual) {
        assertTrue(expected.distanceTo(actual) < 1e-6, () -> "expected " + expected + " but was " + actual);
    }

    @ParameterizedTest
    @ValueSource(floats = {0, 45, 90, 180, 275.5f, 359})
    void yawSurvivesTheWayThroughAVector(float yaw) {
        assertEquals(0, VecUtil.delta(yaw, VecUtil.toYaw(VecUtil.fromYaw(7, yaw))), 0.05);
        assertEquals(0, VecUtil.delta(yaw, VecUtil.toWrongYaw(VecUtil.fromWrongYaw(7, yaw))), 0.05);
    }

    @Test
    void anglesAreComparedTheShortWay() {
        assertEquals(20, VecUtil.delta(350, 10), 1e-4);
        assertEquals(180, VecUtil.delta(0, 180), 1e-4);
    }

    @Test
    void gradesAreAngles() {
        assertEquals(45, MathUtil.gradeToDegrees(100), 1e-9);
        assertEquals(2, MathUtil.trueModulus(-1, 3), 1e-9);
    }

    @Test
    void speedsAreConverted() {
        assertEquals(1, Speed.fromMetric(72).minecraft(), 1e-9);
        assertEquals(20, Speed.fromMinecraft(1).metersPerSecond(), 1e-9);
        assertEquals(62.1371, Speed.fromMetric(100).imperial(), 1e-3);
    }

    @Test
    void matricesApplyTheLastStepFirst() {
        assertClose(new Vec3d(12, 3, 4), new Matrix4().translate(10, 3, 4).scale(2, 2, 2).apply(new Vec3d(1, 0, 0)));
        assertClose(new Vec3d(0, 0, -1), new Matrix4().rotate(Math.toRadians(90), 0, 1, 0).apply(new Vec3d(1, 0, 0)));
    }

    @Test
    void boundsOfStockTurnWithIt() {
        RealBB bounds = new RealBB(10, -10, 3, 4, 0);
        assertClose(new Vec3d(-1.5, 0, -10), bounds.min());
        assertClose(new Vec3d(1.5, 4, 10), bounds.max());

        RealBB turned = new RealBB(10, -10, 3, 4, 45).offset(new Vec3d(100, 50, 200));
        assertTrue(turned.contains(new Vec3d(95, 52, 205)));
        assertTrue(turned.contains(new Vec3d(105, 52, 195)));
        // Within the box around it, but beside the stock
        assertFalse(turned.contains(new Vec3d(105, 52, 205)));
        assertFalse(turned.contains(new Vec3d(95, 55, 205)));
    }

    @Test
    void heightOfAFloorIsFound() {
        Vec3d a = new Vec3d(0, 1, 0), b = new Vec3d(10, 1, 0), c = new Vec3d(0, 11, 10);
        assertTrue(MathUtil.pointInTriangleXZ(new Vec3d(2, 0, 2), a, b, c));
        assertFalse(MathUtil.pointInTriangleXZ(new Vec3d(8, 0, 8), a, b, c));
        assertEquals(3, MathUtil.heightAtXZ(new Vec3d(2, 0, 2), a, b, c), 1e-9);
        assertNull(MathUtil.heightAtXZ(new Vec3d(0, 0, 0), a, b, new Vec3d(5, 5, 0)));
    }
}
