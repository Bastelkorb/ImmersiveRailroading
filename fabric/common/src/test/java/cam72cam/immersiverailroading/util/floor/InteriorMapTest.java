package cam72cam.immersiverailroading.util.floor;

import cam72cam.mod.math.Vec3d;
import org.junit.jupiter.api.Test;

import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A car of 10 x 3 m with its floor at 1 m, the front is at -X */
public class InteriorMapTest {
    private static final BiPredicate<Vec3d, Vec3d> NO_DOORS = (from, to) -> false;
    private final InteriorMap.Builder builder = new InteriorMap.Builder(new Vec3d(-5, 0, -1.5), new Vec3d(5, 4, 1.5));

    private void box(double x1, double y1, double z1, double x2, double y2, double z2) {
        for (double y : new double[]{y1, y2}) {
            builder.add(x1, y, z1, x2, y, z1, x2, y, z2);
            builder.add(x1, y, z1, x2, y, z2, x1, y, z2);
        }
        for (double x : new double[]{x1, x2}) {
            builder.add(x, y1, z1, x, y2, z1, x, y2, z2);
            builder.add(x, y1, z1, x, y2, z2, x, y1, z2);
        }
        for (double z : new double[]{z1, z2}) {
            builder.add(x1, y1, z, x2, y1, z, x2, y2, z);
            builder.add(x1, y1, z, x2, y2, z, x1, y2, z);
        }
    }

    private void car() {
        box(-5, 0.9, -1.5, 5, 1, 1.5);
        box(-5, 3.4, -1.5, 5, 3.5, 1.5);
        box(-5, 1, -1.5, 5, 3.4, -1.4);
        box(-5, 1, 1.4, 5, 3.4, 1.5);
    }

    private InteriorMap build() {
        InteriorMap map = builder.build(new Vec3d(0, 1, 0), 4, 2);
        assertNotNull(map);
        return map;
    }

    @Test
    public void wallsStopAndGuide() {
        car();
        InteriorMap map = build();
        Vec3d end = map.walk(new Vec3d(0, 1, 0), 0, 5, NO_DOORS);
        assertEquals(1.25, end.z, 0.11);
        end = map.walk(new Vec3d(0, 1, 0), 3, 5, NO_DOORS);
        assertEquals(1.25, end.z, 0.11);
        assertEquals(3, end.x, 0.11, "Does not slide along the wall");
        assertEquals(1, end.y, 0.01);
    }

    @Test
    public void wallAcrossTheCar() {
        car();
        box(2, 1, -1.5, 2.1, 3.4, 1.5);
        InteriorMap map = build();
        assertTrue(map.walk(new Vec3d(0, 1, 0), 5, 0, NO_DOORS).x < 2);
        // Also with steps that are longer than the wall is thick
        assertTrue(map.walk(new Vec3d(0, 1, 0), 50, 0, NO_DOORS).x < 2);
        assertFalse(map.isOpenTowards(new Vec3d(0, 1, 0), false));
        assertTrue(map.isOpenTowards(new Vec3d(0, 1, 0), true));
        // The other room can not be reached
        assertTrue(map.closest(new Vec3d(4, 1, 0)).x < 2);
    }

    @Test
    public void doorway() {
        car();
        box(2, 1, -1.5, 2.1, 3.4, -0.35);
        box(2, 1, 0.35, 2.1, 3.4, 1.5);
        InteriorMap map = build();
        assertTrue(map.walk(new Vec3d(0, 1, 0), 4, 0, NO_DOORS).x > 3.5);
        assertTrue(map.walk(new Vec3d(0, 1, 1), 4, 0, NO_DOORS).x < 2);
        // The same with a closed door
        assertEquals(1.9, map.walk(new Vec3d(0, 1, 0), 4, 0, (from, to) -> from.x < 1.9 && to.x >= 1.9).x, 0.06);
    }

    @Test
    public void stairsUpAndDown() {
        car();
        for (int i = 0; i < 3; i++) {
            box(2 + i * 0.4, 1, -1.4, 5, 1.2 + i * 0.2, 1.4);
        }
        InteriorMap map = build();
        Vec3d up = map.walk(new Vec3d(0, 1, 0), 4, 0, NO_DOORS);
        assertEquals(4, up.x, 0.01);
        assertEquals(1.6, up.y, 0.01);
        Vec3d down = map.walk(up, -4, 0, NO_DOORS);
        assertEquals(0, down.x, 0.01);
        assertEquals(1, down.y, 0.01);
    }

    @Test
    public void tooHighForAStep() {
        car();
        box(2, 1, -1.4, 5, 1.7, 1.4);
        InteriorMap map = build();
        assertTrue(map.walk(new Vec3d(0, 1, 0), 4, 0, NO_DOORS).x < 2);
    }

    @Test
    public void edgeOfAFlatcar() {
        box(-5, 0.9, -1.5, 5, 1, 1.5);
        InteriorMap map = build();
        Vec3d end = map.walk(new Vec3d(0, 1, 0), 20, 0, NO_DOORS);
        assertEquals(5, end.x, 0.11);
        assertEquals(1, end.y, 0.01);
    }

    /** Both sides have to agree, whatever the client has sent before */
    @Test
    public void sameWayTwice() {
        car();
        InteriorMap map = build();
        Vec3d one = new Vec3d(0, 1, 0);
        Vec3d two = one;
        for (int i = 0; i < 500; i++) {
            double dx = Math.sin(i * 0.37) * 0.4;
            double dz = Math.cos(i * 0.91) * 0.4;
            one = map.walk(one, dx, dz, NO_DOORS);
            two = map.walk(two, dx, dz, NO_DOORS);
            assertEquals(0, one.distanceTo(two));
            assertEquals(one, map.closest(one));
        }
    }

    @Test
    public void lowCab() {
        box(-5, 0.9, -1.5, 5, 1, 1.5);
        box(-5, 2.4, -1.5, 5, 2.5, 1.5);
        InteriorMap map = build();
        assertTrue(map.headroom() < 1.5);
    }

    @Test
    public void noRoomAtAll() {
        box(-5, 0.9, -1.5, 5, 2, 1.5);
        assertNull(builder.build(new Vec3d(0, 1, 0), 4, 2));
    }
}
