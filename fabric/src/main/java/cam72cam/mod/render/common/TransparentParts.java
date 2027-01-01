package cam72cam.mod.render.common;

import cam72cam.mod.math.Vec3d;
import cam72cam.mod.model.mesh.ModelGroup;
import cam72cam.mod.render.opengl.BlendMode;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import util.Matrix4;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Parts which let shine through what is behind them, so all of that has to be there before they are drawn.<br>
 * Those of entities wait until the game has drawn all entities and block entities, and are then drawn from back to front.
 * Translucent blocks such as water come later. Everything else is drawn as soon as the rest of its model is.
 */
public final class TransparentParts {
    private static final BlendMode BLEND = new BlendMode(
            BlendMode.GL_SRC_ALPHA, BlendMode.GL_ONE_MINUS_SRC_ALPHA,
            // Icons are drawn on an empty image, which has to become as opaque as what is on it
            BlendMode.GL_ONE, BlendMode.GL_ONE_MINUS_SRC_ALPHA);

    /** What waits at the moment, null unless the game draws entities of the world */
    private static List<Part> waiting = null;

    private TransparentParts() {
    }

    /** Either a group of a model or something else */
    private static final class Part {
        private final RenderState state;
        private final ModelRenderer renderer;
        private final ModelGroup group;
        private final Runnable other;
        private double distance;
        private double center;

        private Part(RenderState state, ModelRenderer renderer, ModelGroup group, Runnable other) {
            this.state = state;
            this.renderer = renderer;
            this.group = group;
            this.other = other;
        }
    }

    /** What one binding collects */
    static final class Collector {
        private final List<Part> parts = new ArrayList<>();

        /** @param state is changed, and must not be used for anything else */
        void add(ModelRenderer renderer, RenderState state, List<ModelGroup> groups) {
            state.blend(BLEND).depth_mask(false);
            for (ModelGroup group : groups) {
                parts.add(new Part(state, renderer, group, null));
            }
        }

        /** Nothing may be bound anymore */
        void finish() {
            if (parts.isEmpty()) {
                return;
            }
            if (waiting != null && parts.get(0).state.getStage() == RenderContext.Stage.ENTITY) {
                waiting.addAll(parts);
            } else {
                draw(parts, null);
            }
        }
    }

    /** The game starts to draw a world */
    public static void begin() {
        waiting = new ArrayList<>();
    }

    /** Whether there is anything to draw in {@link #end} */
    public static boolean isWaiting() {
        return waiting != null && !waiting.isEmpty();
    }

    /**
     * All entities and block entities have been drawn
     * @param camera Where it is, as seen by the matrices of the entities
     */
    public static void end(Vec3d camera) {
        List<Part> parts = waiting;
        waiting = null;
        if (parts != null) {
            draw(parts, camera);
        }
    }

    /**
     * Something else that belongs to an entity and is blended, so that it stays in front of or behind the parts
     * @return False if it has to be drawn right away
     */
    public static boolean defer(RenderState state, Runnable draw) {
        if (waiting == null || state.getStage() != RenderContext.Stage.ENTITY) {
            return false;
        }
        waiting.add(new Part(state, null, null, draw));
        return true;
    }

    private static void draw(List<Part> parts, Vec3d camera) {
        RenderState previous = null;
        Matrix4 inverse = null;
        for (Part part : parts) {
            Matrix4 matrix = part.state.model_view();
            Vec3d min = part.group != null ? part.group.min() : Vec3d.ZERO;
            Vec3d max = part.group != null ? part.group.max() : Vec3d.ZERO;
            Vec3d center = matrix.apply(min.add(max).scale(0.5));
            if (camera == null) {
                // Items and screens are looked at from the front
                part.distance = -center.z;
                continue;
            }
            if (part.state != previous) {
                previous = part.state;
                inverse = matrix.copy();
                inverse.invert();
            }
            // Vehicles are long, so the centers of their sides say little about which one is in front of the other
            Vec3d eye = inverse.apply(camera);
            Vec3d nearest = new Vec3d(clamp(eye.x, min.x, max.x), clamp(eye.y, min.y, max.y), clamp(eye.z, min.z, max.z));
            part.distance = matrix.apply(nearest).subtract(camera).length();
            part.center = center.subtract(camera).length();
        }

        List<Part> sorted = new ArrayList<>(parts);
        sorted.sort(Comparator.<Part>comparingDouble(part -> -part.distance).thenComparingDouble(part -> -part.center));

        for (int i = 0; i < sorted.size(); ) {
            Part first = sorted.get(i);
            if (first.other != null) {
                first.other.run();
                i++;
                continue;
            }
            // Binding takes longer than drawing
            List<ModelGroup> groups = new ArrayList<>();
            while (i < sorted.size() && sorted.get(i).state == first.state) {
                groups.add(sorted.get(i).group);
                i++;
            }
            first.renderer.drawInOrder(first.state, groups);
        }
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
