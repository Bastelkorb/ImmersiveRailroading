package cam72cam.mod.render.opengl;

import cam72cam.mod.math.Vec3d;
//? if <26.4
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexConsumer;
//? if >=26.4
/*import net.minecraft.client.gui.GuiPipeline;*/
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
//? if <26.4
import net.minecraft.client.renderer.RenderPipelines;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

public class DirectDraw {
    private final List<VertexBuilder> verts = new ArrayList<>();

    public void draw(RenderState state) {
        if (verts.isEmpty()) {
            return;
        }
        if (state.getStage() == RenderContext.Stage.GUI && !GuiModels.isDrawing()) {
            drawOnScreen(state);
        } else if (state.getStage() == RenderContext.Stage.ENTITY) {
            RenderState captured = state.clone();
            RenderContext.addDeferred(() -> drawNow(captured));
        } else {
            drawNow(state);
        }
    }

    private void drawNow(RenderState state) {
        RenderContext.Kind kind = RenderContext.hasTexture(state) ? RenderContext.Kind.TEXTURED : RenderContext.Kind.COLORED;
        if (kind == RenderContext.Kind.TEXTURED && state.texture.getTexView() == null) {
            // Still being loaded
            return;
        }
        BufferBuilder builder = RenderContext.begin(kind);
        Matrix4f identity = new Matrix4f();
        for (VertexBuilder vert : verts) {
            vert.draw(builder, identity, kind == RenderContext.Kind.TEXTURED);
        }
        MeshData mesh = builder.build();
        if (mesh != null) {
            RenderContext.drawMesh(state, kind, mesh);
        }
    }

    /** Everything on screens is only collected at first */
    private void drawOnScreen(RenderState state) {
        boolean textured = RenderContext.hasTexture(state);
        if (textured && state.texture.getTexView() == null) {
            return;
        }
        Matrix4f pose = cam72cam.mod.platform.client.Matrices.toJoml(state.model_view());
        float[] color = state.color != null ? state.color.clone() : new float[]{1, 1, 1, 1};
        float minX = Float.POSITIVE_INFINITY, minY = Float.POSITIVE_INFINITY, maxX = Float.NEGATIVE_INFINITY, maxY = Float.NEGATIVE_INFINITY;
        for (VertexBuilder vert : verts) {
            Vector3f pos = pose.transformPosition(new Vector3f(vert.x, vert.y, vert.z));
            minX = Math.min(minX, pos.x);
            minY = Math.min(minY, pos.y);
            maxX = Math.max(maxX, pos.x);
            maxY = Math.max(maxY, pos.y);
        }
        int left = (int) Math.floor(minX);
        int top = (int) Math.floor(minY);
        ScreenRectangle bounds = new ScreenRectangle(left, top, (int) Math.ceil(maxX) - left, (int) Math.ceil(maxY) - top);
        GuiModels.submit(state, bounds, (scissor, visible) -> new Quads(
                List.copyOf(verts), pose, color,
                /*? if >=26.4 {*//*textured ? GuiPipeline.TEXTURED : GuiPipeline.DEFAULT*//*?} else {*/textured ? RenderPipelines.GUI_TEXTURED : RenderPipelines.GUI/*?}*/,
                textured ? TextureSetup.singleTexture(state.texture.getTexView(), state.texture.getSampler()) : TextureSetup.noTexture(),
                scissor, visible
        ));
    }

    private record Quads(List<VertexBuilder> verts, Matrix4f pose, float[] color, /*? if >=26.4 {*//*GuiPipeline*//*?} else {*/RenderPipeline/*?}*/ pipeline, TextureSetup textureSetup,
                         ScreenRectangle scissorArea, ScreenRectangle bounds) implements GuiElementRenderState {
        @Override
        public void buildVertices(VertexConsumer consumer) {
            boolean textured = textureSetup != TextureSetup.noTexture();
            for (int i = 0; i + 3 < verts.size(); i += 4) {
                // The screen drops everything that is seen from behind, which did not matter before
                boolean turned = isTurned(i);
                for (int j = 0; j < 4; j++) {
                    verts.get(i + (turned ? 3 - j : j)).draw(consumer, pose, textured, color);
                }
            }
        }

        private boolean isTurned(int first) {
            float area = 0;
            for (int i = 0; i < 4; i++) {
                Vector3f a = position(first + i);
                Vector3f b = position(first + (i + 1) % 4);
                area += a.x * b.y - b.x * a.y;
            }
            return area > 0;
        }

        private Vector3f position(int index) {
            VertexBuilder vert = verts.get(index);
            return pose.transformPosition(new Vector3f(vert.x, vert.y, vert.z));
        }
    }

    public VertexBuilder vertex(double x, double y, double z) {
        VertexBuilder target = new VertexBuilder(x, y, z);
        verts.add(target);
        return target;
    }
    public VertexBuilder vertex(Vec3d pos) {
        return vertex(pos.x, pos.y, pos.z);
    }

    public static class VertexBuilder {
        private static final float[] WHITE = {1, 1, 1, 1};

        private final float x;
        private final float y;
        private final float z;
        private float u;
        private float v;
        private float[] color;

        private VertexBuilder(double x, double y, double z) {
            this.x = (float) x;
            this.y = (float) y;
            this.z = (float) z;
        }

        public VertexBuilder uv(double u, double v) {
            this.u = (float)u;
            this.v = (float)v;
            return this;
        }

        /** There is no light where this is used */
        public VertexBuilder normal(double j, double k, double l) {
            return this;
        }

        public VertexBuilder color(double r, double g, double b, double a) {
            this.color = new float[]{limit(r), limit(g), limit(b), limit(a)};
            return this;
        }

        private static float limit(double component) {
            return (float) Math.clamp(component, 0, 1);
        }

        private void draw(VertexConsumer builder, Matrix4f pose, boolean textured) {
            draw(builder, pose, textured, WHITE);
        }

        private void draw(VertexConsumer builder, Matrix4f pose, boolean textured, float[] tint) {
            float[] own = color != null ? color : WHITE;
            VertexConsumer vertex = builder.addVertex(pose, x, y, z);
            if (textured) {
                vertex.setUv(u, v);
            }
            vertex.setColor(limit(own[0] * tint[0]), limit(own[1] * tint[1]), limit(own[2] * tint[2]), limit(own[3] * tint[3]));
        }
    }
}
