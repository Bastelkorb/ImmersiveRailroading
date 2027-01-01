package cam72cam.immersiverailroading.util.floor;

import cam72cam.mod.math.Vec3d;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiPredicate;

/**
 * Where somebody can stand and walk in a vehicle, worked out from the triangles of its model.
 * <p>
 * The model is cut into narrow columns. Each column knows at which heights there is material. Somebody can stand on
 * everything that has enough free space above it, and that is not too close to a wall. All of these places that can be
 * reached on foot from the passenger area of the definition belong to the map: floors, aisles, steps, platforms.
 * <p>
 * Uses the coordinates of the model (-X is the front), but in the size that the vehicle has in the world,
 * as players do not grow with the gauge.
 */
public class InteriorMap {
    public static final double CELL = 0.1;
    /** Same as the steps that players climb everywhere else */
    public static final double STEP = 0.6;
    /** Half the width of a passenger. Less than the one of players elsewhere, as aisles and doors of trains are narrow */
    public static final double RADIUS = 0.15;
    /** Tried in this order, some cabs are lower than a player */
    private static final double[] HEADROOM = {1.7, 1.5, 1.2};
    /** Columns and layers closer than this are the same piece */
    private static final double GAP = 0.05;
    /** Less than this is not enough for a single player */
    private static final double MIN_AREA = 0.3;
    private static final double[] NOTHING = {};

    private final double minX;
    private final double minZ;
    private final int sizeX;
    private final int sizeZ;
    /** From and to of all material of each column */
    private final double[][] material;
    /** Heights of the reachable places of each column */
    private final double[][] places;
    private final int count;
    private final double headroom;

    /** Receives the corners of a triangle */
    public interface Triangles {
        void add(double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2);
    }

    /** Collects the material of the model */
    public static class Builder implements Triangles {
        private final double minX;
        private final double minZ;
        private final int sizeX;
        private final int sizeZ;
        /** From and to for each piece of material */
        private final double[][] spans;
        private final int[] used;
        // Reused for clipping
        private double[] poly = new double[36];
        private double[] clipped = new double[36];
        private double[] strip = new double[36];

        public Builder(Vec3d min, Vec3d max) {
            minX = min.x - CELL;
            minZ = min.z - CELL;
            sizeX = (int) ((max.x - minX) / CELL) + 2;
            sizeZ = (int) ((max.z - minZ) / CELL) + 2;
            spans = new double[sizeX * sizeZ][];
            used = new int[sizeX * sizeZ];
        }

        @Override
        public void add(double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2) {
            int fromX = clampX(Math.min(x0, Math.min(x1, x2)));
            int toX = clampX(Math.max(x0, Math.max(x1, x2)));
            int fromZ = clampZ(Math.min(z0, Math.min(z1, z2)));
            int toZ = clampZ(Math.max(z0, Math.max(z1, z2)));
            if (fromX == toX && fromZ == toZ) {
                span(fromX, fromZ, Math.min(y0, Math.min(y1, y2)), Math.max(y0, Math.max(y1, y2)));
                return;
            }
            for (int x = fromX; x <= toX; x++) {
                poly[0] = x0; poly[1] = y0; poly[2] = z0;
                poly[3] = x1; poly[4] = y1; poly[5] = z1;
                poly[6] = x2; poly[7] = y2; poly[8] = z2;
                int size = clip(poly, 3, clipped, 0, minX + x * CELL, 1);
                int stripSize = clip(clipped, size, strip, 0, minX + (x + 1) * CELL, -1);
                if (stripSize == 0) {
                    continue;
                }
                for (int z = fromZ; z <= toZ; z++) {
                    size = clip(strip, stripSize, clipped, 2, minZ + z * CELL, 1);
                    size = clip(clipped, size, poly, 2, minZ + (z + 1) * CELL, -1);
                    if (size == 0) {
                        continue;
                    }
                    double low = Double.POSITIVE_INFINITY;
                    double high = Double.NEGATIVE_INFINITY;
                    for (int i = 0; i < size; i++) {
                        low = Math.min(low, poly[i * 3 + 1]);
                        high = Math.max(high, poly[i * 3 + 1]);
                    }
                    span(x, z, low, high);
                }
            }
        }

        private int clampX(double x) {
            return Math.max(0, Math.min(sizeX - 1, (int) Math.floor((x - minX) / CELL)));
        }

        private int clampZ(double z) {
            return Math.max(0, Math.min(sizeZ - 1, (int) Math.floor((z - minZ) / CELL)));
        }

        /** Keeps the part of the polygon on one side of a plane, returns its number of corners */
        private static int clip(double[] in, int size, double[] out, int axis, double at, int side) {
            int result = 0;
            for (int i = 0; i < size; i++) {
                int a = i * 3;
                int b = (i + 1) % size * 3;
                double da = (in[a + axis] - at) * side;
                double db = (in[b + axis] - at) * side;
                if (da >= 0) {
                    System.arraycopy(in, a, out, result++ * 3, 3);
                }
                if (da >= 0 != db >= 0) {
                    double t = da / (da - db);
                    for (int k = 0; k < 3; k++) {
                        out[result * 3 + k] = in[a + k] + (in[b + k] - in[a + k]) * t;
                    }
                    result++;
                }
            }
            return result;
        }

        private void span(int x, int z, double low, double high) {
            int index = x * sizeZ + z;
            double[] column = spans[index];
            int size = used[index];
            // Most triangles touch the one before them
            for (int i = 0; i < size; i += 2) {
                if (low <= column[i + 1] + GAP && high >= column[i] - GAP) {
                    column[i] = Math.min(column[i], low);
                    column[i + 1] = Math.max(column[i + 1], high);
                    return;
                }
            }
            if (column == null) {
                spans[index] = column = new double[8];
            } else if (column.length == size) {
                spans[index] = column = Arrays.copyOf(column, size * 2);
            }
            column[size] = low;
            column[size + 1] = high;
            used[index] = size + 2;
        }

        /** Sorted and without overlaps */
        private double[][] columns() {
            double[][] result = new double[spans.length][];
            for (int i = 0; i < spans.length; i++) {
                int size = used[i] / 2;
                if (size == 0) {
                    result[i] = NOTHING;
                    continue;
                }
                double[] column = spans[i];
                List<double[]> parts = new ArrayList<>();
                for (int k = 0; k < size; k++) {
                    parts.add(new double[]{column[k * 2], column[k * 2 + 1]});
                }
                parts.sort((a, b) -> Double.compare(a[0], b[0]));
                double[] merged = new double[size * 2];
                int last = -2;
                for (double[] part : parts) {
                    if (last >= 0 && part[0] <= merged[last + 1] + GAP) {
                        merged[last + 1] = Math.max(merged[last + 1], part[1]);
                    } else {
                        last += 2;
                        merged[last] = part[0];
                        merged[last + 1] = part[1];
                    }
                }
                result[i] = Arrays.copyOf(merged, last + 2);
            }
            return result;
        }

        /**
         * @param center middle of the passenger area of the definition
         * @param length half its length
         * @param width its whole width
         * @return null if nobody can stand there
         */
        public InteriorMap build(Vec3d center, double length, double width) {
            double[][] columns = columns();
            InteriorMap best = null;
            for (double headroom : HEADROOM) {
                InteriorMap map = new InteriorMap(this, columns, headroom, center, length, width);
                if (best == null || map.count > best.count) {
                    best = map;
                }
                // Under a low roof there may only be a corner that is high enough
                if (map.area() >= Math.min(1, length * 2 * width * 0.3)) {
                    break;
                }
            }
            return best.area() < MIN_AREA ? null : best;
        }
    }

    private InteriorMap(Builder builder, double[][] columns, double headroom, Vec3d center, double length, double width) {
        this.minX = builder.minX;
        this.minZ = builder.minZ;
        this.sizeX = builder.sizeX;
        this.sizeZ = builder.sizeZ;
        this.headroom = headroom;
        this.material = columns;

        double[][] standing = standing(columns);
        boolean[][] reached = new boolean[standing.length][];
        int[] start = start(standing, center, length, width);
        int found = 0;
        if (start != null) {
            ArrayDeque<int[]> open = new ArrayDeque<>();
            open.add(start);
            mark(reached, standing, start);
            while (!open.isEmpty()) {
                int[] place = open.poll();
                found++;
                int x = place[0] / sizeZ;
                int z = place[0] % sizeZ;
                double y = standing[place[0]][place[1]];
                for (int side = 0; side < 4; side++) {
                    int nextX = x + (side == 0 ? 1 : side == 1 ? -1 : 0);
                    int nextZ = z + (side == 2 ? 1 : side == 3 ? -1 : 0);
                    if (nextX < 0 || nextZ < 0 || nextX >= sizeX || nextZ >= sizeZ) {
                        continue;
                    }
                    int next = nextX * sizeZ + nextZ;
                    for (int i = 0; i < standing[next].length; i++) {
                        if (Math.abs(standing[next][i] - y) <= STEP && (reached[next] == null || !reached[next][i])) {
                            int[] neighbour = {next, i};
                            mark(reached, standing, neighbour);
                            open.add(neighbour);
                        }
                    }
                }
            }
        }
        this.count = found;
        this.places = new double[standing.length][];
        for (int i = 0; i < standing.length; i++) {
            places[i] = NOTHING;
            if (reached[i] != null) {
                double[] kept = new double[standing[i].length];
                int size = 0;
                for (int k = 0; k < kept.length; k++) {
                    if (reached[i][k]) {
                        kept[size++] = standing[i][k];
                    }
                }
                places[i] = Arrays.copyOf(kept, size);
            }
        }
    }

    private static void mark(boolean[][] reached, double[][] standing, int[] place) {
        if (reached[place[0]] == null) {
            reached[place[0]] = new boolean[standing[place[0]].length];
        }
        reached[place[0]][place[1]] = true;
    }

    /** Everything with enough free space above and around it */
    private double[][] standing(double[][] columns) {
        int range = (int) Math.ceil(RADIUS / CELL);
        double[][] result = new double[columns.length][];
        for (int x = 0; x < sizeX; x++) {
            for (int z = 0; z < sizeZ; z++) {
                double[] column = columns[x * sizeZ + z];
                double[] kept = NOTHING;
                for (int i = 0; i < column.length; i += 2) {
                    double y = column[i + 1];
                    if (i + 2 < column.length && column[i + 2] - y < headroom) {
                        continue;
                    }
                    boolean free = true;
                    for (int dx = -range; dx <= range && free; dx++) {
                        for (int dz = -range; dz <= range && free; dz++) {
                            if ((dx * dx + dz * dz) * CELL * CELL <= RADIUS * RADIUS + 1e-9) {
                                free = free(columns, x + dx, z + dz, y + STEP, y + headroom);
                            }
                        }
                    }
                    if (free) {
                        kept = Arrays.copyOf(kept, kept.length + 1);
                        kept[kept.length - 1] = y;
                    }
                }
                result[x * sizeZ + z] = kept;
            }
        }
        return result;
    }

    private boolean free(double[][] columns, int x, int z, double from, double to) {
        if (x < 0 || z < 0 || x >= sizeX || z >= sizeZ) {
            return true;
        }
        double[] column = columns[x * sizeZ + z];
        for (int i = 0; i < column.length; i += 2) {
            if (column[i + 1] > from && column[i] < to) {
                return false;
            }
        }
        return true;
    }

    /** The place closest to the middle that is really in the passenger area, not on the roof or next to it */
    private int[] start(double[][] standing, Vec3d center, double length, double width) {
        int[] best = null;
        double bestScore = Double.POSITIVE_INFINITY;
        for (int i = 0; i < standing.length; i++) {
            double dx = Math.abs(minX + (i / sizeZ + 0.5) * CELL - center.x);
            double dz = Math.abs(minZ + (i % sizeZ + 0.5) * CELL - center.z);
            if (dx > length + CELL || dz > width / 2 + CELL) {
                continue;
            }
            for (int k = 0; k < standing[i].length; k++) {
                double dy = Math.abs(standing[i][k] - center.y);
                // The height counts most, as there are seats and tables around
                double score = dy * 4 + Math.sqrt(dx * dx + dz * dz);
                if (dy <= 0.9 && score < bestScore) {
                    bestScore = score;
                    best = new int[]{i, k};
                }
            }
        }
        return best;
    }

    private double[] column(double x, double z) {
        int cellX = (int) Math.floor((x - minX) / CELL);
        int cellZ = (int) Math.floor((z - minZ) / CELL);
        return cellX < 0 || cellZ < 0 || cellX >= sizeX || cellZ >= sizeZ ? NOTHING : places[cellX * sizeZ + cellZ];
    }

    /** Height of the floor for somebody who comes from the given height, NaN if there is none within a step */
    public double floor(double x, double y, double z) {
        double best = Double.NaN;
        for (double height : column(x, z)) {
            if (Math.abs(height - y) <= STEP + 1e-6 && !(Math.abs(height - y) >= Math.abs(best - y))) {
                best = height;
            }
        }
        return best;
    }

    /** The same point on the floor if there is one, or else the closest place where somebody can stand */
    public Vec3d closest(Vec3d point) {
        double floor = floor(point.x, point.y, point.z);
        if (!Double.isNaN(floor)) {
            return new Vec3d(point.x, floor, point.z);
        }
        Vec3d best = point;
        double bestDistance = Double.POSITIVE_INFINITY;
        for (int i = 0; i < places.length; i++) {
            if (places[i].length == 0) {
                continue;
            }
            double x = minX + (i / sizeZ + 0.5) * CELL;
            double z = minZ + (i % sizeZ + 0.5) * CELL;
            double flat = (x - point.x) * (x - point.x) + (z - point.z) * (z - point.z);
            if (flat >= bestDistance) {
                continue;
            }
            for (double y : places[i]) {
                double distance = flat + (y - point.y) * (y - point.y);
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = new Vec3d(x, y, z);
                }
            }
        }
        return best;
    }

    /**
     * Walks from a place on the floor, along walls if they are in the way.
     * @param blocked whether something else like a closed door is between two points
     */
    public Vec3d walk(Vec3d from, double dx, double dz, BiPredicate<Vec3d, Vec3d> blocked) {
        Vec3d at = closest(from);
        int parts = Math.max(1, (int) Math.ceil(Math.sqrt(dx * dx + dz * dz) / (CELL / 2)));
        for (int i = 0; i < parts; i++) {
            Vec3d next = step(at, dx / parts, dz / parts, blocked);
            if (next == null) {
                next = step(at, dx / parts, 0, blocked);
            }
            if (next == null) {
                next = step(at, 0, dz / parts, blocked);
            }
            if (next == null) {
                break;
            }
            at = next;
        }
        return at;
    }

    private Vec3d step(Vec3d at, double dx, double dz, BiPredicate<Vec3d, Vec3d> blocked) {
        if (dx == 0 && dz == 0) {
            return null;
        }
        double floor = floor(at.x + dx, at.y, at.z + dz);
        if (Double.isNaN(floor)) {
            return null;
        }
        Vec3d next = new Vec3d(at.x + dx, floor, at.z + dz);
        return blocked.test(at, next) ? null : next;
    }

    /** Whether there is no wall between a place on the floor and the end of the vehicle in this direction */
    public boolean isOpenTowards(Vec3d from, boolean front) {
        int z = (int) Math.floor((from.z - minZ) / CELL);
        for (int x = (int) Math.floor((from.x - minX) / CELL); x >= 0 && x < sizeX; x += front ? -1 : 1) {
            // Railings and gangways are often lower than a player
            if (!free(material, x, z, from.y + STEP * 1.5, from.y + Math.min(headroom, 1.5))) {
                return false;
            }
        }
        return true;
    }

    /** Square meters */
    public double area() {
        return count * CELL * CELL;
    }

    public double headroom() {
        return headroom;
    }
}
