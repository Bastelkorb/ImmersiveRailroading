package cam72cam.mod.render.opengl;

import cam72cam.mod.math.Vec3d;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.renderer.ShaderInstance;

import java.util.ArrayList;
import java.util.List;

public class DirectDraw {
    private final List<VertexBuilder> verts = new ArrayList<>();

    public void draw(RenderState state) {
        Runnable render = () -> {
            // The shader for textures would drop everything that is transparent in whatever texture was used last
            boolean textured = state.texture != Texture.NO_TEXTURE;
            BufferBuilder builder = Vertices.begin(Tesselator.getInstance(), VertexFormat.Mode.QUADS, textured ? DefaultVertexFormat.POSITION_TEX_COLOR : DefaultVertexFormat.POSITION_COLOR);
            ShaderInstance shader = RenderSystem.getShader();
            //As IR doesn't use normal() at all I think we could change here to meet 1.19 need
            Shaders.use(textured ? Shaders.positionTexColor() : Shaders.positionColor());

            RenderState target = state;
            if (state.depth_test == null && state.getStage() != RenderContext.Stage.GUI && state.getStage() != RenderContext.Stage.ITEM_IN_GUI) {
                // Minecraft turns it off whenever it is done with something
                target = state.clone().depth_test(true);
            }
            try (With ctx = RenderContext.apply(target)) {
//            builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
                for (VertexBuilder vert : verts) {
                    vert.draw(builder, state, textured);
                }

                Vertices.draw(builder);
            }
            Shaders.use(shader);
        };
        if (state.getStage() != RenderContext.Stage.ENTITY) {
            render.run();
        } else {
            RenderContext.addDeferred(render);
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

    private static int channel(float value) {
        return Math.round(Math.max(0, Math.min(1, value)) * 255);
    }

    public static class VertexBuilder {
        private final float x;
        private final float y;
        private final float z;
        private Float u;
        private Float v;
        private Float j;
        private Float k;
        private Float l;
        private Float r;
        private Float g;
        private Float b;
        private Float a;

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

        public VertexBuilder normal(double j, double k, double l) {
            this.j = (float)j;
            this.k = (float)k;
            this.l = (float)l;
            return this;
        }

        public VertexBuilder color(double r, double g, double b, double a) {
            this.r = (float) Math.max(r, 0);
            this.g = (float) Math.max(g, 0);
            this.b = (float) Math.max(b, 0);
            this.a = (float) Math.max(a, 0);
            return this;
        }

        private void draw(BufferBuilder builder, RenderState state, boolean textured) {
            if (!textured) {
                float[] color = r != null ? new float[]{r, g, b, a} : state.color != null ? state.color : new float[]{1, 1, 1, 1};
                Vertices.positionColor(builder, x, y, z, channel(color[0]), channel(color[1]), channel(color[2]), channel(color[3]));
                return;
            }
            // The format has neither normals nor light
            float u = this.u != null ? this.u : 0;
            float v = this.v != null ? this.v : 0;
            if (r != null) {
                Vertices.positionTexColor(builder, x, y, z, u, v, r, g, b, a);
            } else if (state.color != null) {
                Vertices.positionTexColor(builder, x, y, z, u, v, state.color[0], state.color[1], state.color[2], state.color[3]);
            } else {
                Vertices.positionTexColor(builder, x, y, z, u, v, 1, 1, 1, 1);
            }
        }
    }
}
