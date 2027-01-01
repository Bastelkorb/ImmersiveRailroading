package cam72cam.immersiverailroading.track;

import cam72cam.immersiverailroading.util.VecUtil;
import cam72cam.mod.math.Vec3d;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import util.Matrix4;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CubicCurveTest {
    private static void assertClose(Vec3d expected, Vec3d actual, double delta) {
        assertTrue(expected.distanceTo(actual) <= delta, () -> "expected " + expected + " but was " + actual);
    }

    @ParameterizedTest
    @CsvSource({"10,90", "50,45", "100,90", "500,11.25"})
    void circleKeepsItsRadius(double radius, double degrees) {
        CubicCurve curve = CubicCurve.circleClassic(radius, degrees, 0, 1);
        Vec3d center = new Vec3d(0, 0, -radius);
        for (int i = 0; i <= 50; i++) {
            assertEquals(radius, curve.position(i / 50.0).distanceTo(center), radius * 0.0005);
        }
        assertEquals(Math.toRadians(degrees) * radius, curve.lengthWithCache(1000), radius * 0.001);
    }

    @ParameterizedTest
    @CsvSource({"90", "45", "22.5"})
    void circleTurnsByItsAngle(double degrees) {
        CubicCurve curve = CubicCurve.circleClassic(100, degrees, 0, 1);
        assertEquals(0, VecUtil.delta(90, curve.angleStart()), 0.1);
        assertEquals(degrees, VecUtil.delta(curve.angleStart(), curve.angleStop()), 0.1);
    }

    @Test
    void positionsAlongACurveAreEvenlySpaced() {
        CubicCurve curve = CubicCurve.circleClassic(50, 90, 0, 1);
        double length = curve.lengthWithCache(1000);
        List<PosRollOffset> points = curve.toList(0.5, null);
        assertEquals(length / 0.5, points.size(), 2);
        assertEquals(curve.p1, points.getFirst().point());
        // The last one may be shorter
        for (int i = 1; i < points.size() - 1; i++) {
            assertEquals(0.5, points.get(i).point().distanceTo(points.get(i - 1).point()), 0.01);
        }
        assertTrue(points.getLast().point().distanceTo(curve.p2) <= 0.5);
    }

    @Test
    void splitPartsFollowTheWhole() {
        CubicCurve curve = CubicCurve.circleClassic(80, 60, 0, 1);
        Pair<CubicCurve, CubicCurve> parts = curve.split(0.3);
        CubicCurve left = parts.getLeft();
        CubicCurve right = parts.getRight().reverse();
        assertClose(curve.p1, left.p1, 1e-9);
        assertClose(curve.position(0.3), left.p2, 1e-9);
        assertClose(curve.position(0.15), left.position(0.5), 1e-9);
        assertClose(left.p2, right.p1, 1e-9);
        assertClose(curve.position(0.65), right.position(0.5), 1e-9);
        assertClose(curve.p2, right.p2, 1e-9);
        // Cant and offsets are found with these
        assertEquals(0, left.arcLenFactorStart, 1e-9);
        assertEquals(left.arcLenFactorEnd, right.arcLenFactorStart, 0.02);
        assertEquals(1, right.arcLenFactorEnd, 1e-9);
    }

    @Test
    void longCurvesAreCutIntoConnectedPieces() {
        CubicCurve curve = CubicCurve.circleClassic(300, 90, 0, 1);
        List<CubicCurve> pieces = curve.subsplit(100);
        assertTrue(pieces.size() > 1);
        assertClose(curve.p1, pieces.getFirst().p1, 1e-9);
        assertClose(curve.p2, pieces.getLast().p2, 1e-9);
        for (int i = 0; i < pieces.size(); i++) {
            assertTrue(pieces.get(i).p1.distanceTo(pieces.get(i).p2) <= 100);
            if (i > 0) assertClose(pieces.get(i - 1).p2, pieces.get(i).p1, 1e-9);
        }
    }

    @Test
    void movedCurvesKeepTheirLength() {
        CubicCurve curve = CubicCurve.circleClassic(30, 90, 0, 1);
        CubicCurve moved = curve.apply(new Matrix4().translate(5, 6, 7).rotate(Math.toRadians(30), 0, 1, 0));
        assertClose(new Vec3d(5, 6, 7), moved.p1, 1e-9);
        assertEquals(curve.lengthWithCache(100), moved.lengthWithCache(100), 1e-9);
    }

    @Test
    void transitionStartsStraightAndEndsInTheCurve() {
        double radius = 200, length = 40;
        CubicCurve curve = CubicCurve.cubicParabola(radius, length, true, 0, 1);
        assertEquals(0, VecUtil.delta(90, curve.angleStart()), 0.01);
        assertEquals(Math.toDegrees(Math.atan(length / (2 * radius))), VecUtil.delta(90, curve.angleStop()), 0.05);
        for (double t = 0; t <= 1; t += 0.1) {
            Vec3d pos = curve.position(t);
            assertEquals(-Math.pow(pos.x, 3) / (6 * radius * length), pos.z, 1e-9);
        }
    }

    @Test
    void impossibleTransitionsAreRefused() {
        assertTrue(CubicCurve.isCubicParabolaInputValid(0, 100, 10));
        assertTrue(CubicCurve.isCubicParabolaInputValid(100, 100, 10));
        assertFalse(CubicCurve.isCubicParabolaInputValid(0, 100, 30));
        assertFalse(CubicCurve.isCubicParabolaInputValid(0, 0.1, 10));
        assertFalse(CubicCurve.isCubicParabolaValid(100, 110, 20));
        assertFalse(CubicCurve.isCubicParabolaValid(Double.NaN, 100, 10));
    }
}
