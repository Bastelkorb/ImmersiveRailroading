package cam72cam.mod.render.opengl;

import cam72cam.mod.ModCore;
import cam72cam.mod.platform.client.Matrices;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PerspectiveProjectionMatrixBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Consumer;

/**
 * Draws with the graphics interface of the game, which no longer has a global state to change: how something is drawn
 * is part of a pipeline, everything else is handed over with each draw.
 */
public class RenderContext {
    //Lightmap UV coordinate for full bright
    public static final int FULL_BRIGHT = 240;

    /** What is drawn, see {@link #pipeline(Kind, RenderState)} */
    enum Kind {
        /** Triangles with normals, see {@link VBO} */
        MODEL(RenderPipeline.builder(RenderPipelines.MATRICES_FOG_LIGHT_DIR_SNIPPET)
                            .withVertexShader(id("core/model")).withFragmentShader(id("core/model"))
                            .withSampler("Sampler0").withSampler("Sampler2")
                            .withVertexFormat(DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.TRIANGLES).buildSnippet()),
        COLORED(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                              .withVertexShader("core/position_color").withFragmentShader("core/position_color")
                              .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS).buildSnippet()),
        TEXTURED(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                               .withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color")
                               .withSampler("Sampler0")
                               .withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS).buildSnippet()),
        LINES(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
                            .withVertexShader("core/position_color").withFragmentShader("core/position_color")
                            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.DEBUG_LINES).buildSnippet());

        private final RenderPipeline.Snippet snippet;

        VertexFormat format() {
            return snippet.vertexFormat().orElseThrow();
        }

        VertexFormat.Mode mode() {
            return snippet.vertexFormatMode().orElseThrow();
        }

        Kind(RenderPipeline.Snippet snippet) {
            this.snippet = snippet;
        }
    }

    private record PipelineKey(Kind kind, boolean depthTest, boolean depthWrite, boolean cull, BlendFunction blend) {
    }

    private static final Map<PipelineKey, RenderPipeline> PIPELINES = new HashMap<>();

    public static float lastLightX;
    public static float lastLightY;

    public static ThreadLocal<RenderState> currentState = new ThreadLocal<>();

    /** The matrix of the game while one of ours is applied */
    private static Matrix4f view = null;
    /** Whether the light of the world is turned by 90 degrees, see {@link Stage#ITEM_SPRITE_TEX} */
    private static final Matrix3f SPRITE_NORMALS = new Matrix3f().rotateY((float) Math.toRadians(90)).transpose();

    private static final List<Runnable> deferredCall = new LinkedList<>();

    private RenderContext() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModCore.MODID, path);
    }

    /** Applies everything that also matters to what the game itself draws meanwhile, such as text */
    public static With apply(RenderState state) {
        List<Runnable> restore = new ArrayList<>();

        if (state.model_view != null) {
            Matrix4f oldModelView = Matrices.modelView();
            if (view == null) {
                view = oldModelView;
                restore.add(() -> view = null);
            }
            restore.add(() -> Matrices.setModelView(oldModelView));
            Matrices.setModelView(state.model_view.copy().transpose().convertToMoj());
        }

        if (state.projection != null) {
            RenderSystem.backupProjectionMatrix();
            PerspectiveProjectionMatrixBuffer projection = new PerspectiveProjectionMatrixBuffer("UMC projection");
            RenderSystem.setProjectionMatrix(projection.getBuffer(state.projection.copy().transpose().convertToMoj()), RenderSystem.getProjectionType());
            restore.add(() -> {
                RenderSystem.restoreProjectionMatrix();
                projection.close();
            });
        }

        if (state.stage == Stage.ITEM_SPRITE_TEX) {
            GpuBufferSlice lights = RenderSystem.getShaderLights();
            Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.LEVEL);
            if (lights != null) {
                restore.add(() -> RenderSystem.setShaderLights(lights));
            }
        }

        RenderState oldState = currentState.get();
        currentState.set(state);
        restore.add(() -> currentState.set(oldState));

        return () -> restore.forEach(Runnable::run);
    }

    /** Draws a part of a model. The game must not be drawing anything else at the moment. */
    static void drawModel(RenderState state, GpuBuffer vertices, int first, int count) {
        try (With ignored = apply(state)) {
            draw(state, Kind.MODEL, modelSettings(state), vertices, false, pass -> pass.draw(first, count));
        }
    }

    /** Draws quads with the textures of the blocks, in the same way as models */
    public static void drawQuads(RenderState state, Consumer<BufferBuilder> quads) {
        BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, Kind.MODEL.format());
        quads.accept(builder);
        MeshData mesh = builder.build();
        if (mesh != null) {
            drawMesh(state.clone().texture(Texture.BLOCKS), Kind.MODEL, mesh);
        }
    }

    static BufferBuilder begin(Kind kind) {
        return Tesselator.getInstance().begin(kind.mode(), kind.format());
    }

    /** Draws and frees the mesh */
    static void drawMesh(RenderState state, Kind kind, MeshData mesh) {
        try (mesh; With ignored = apply(state)) {
            MeshData.DrawState info = mesh.drawState();
            GpuBuffer vertices = info.format().uploadImmediateVertexBuffer(mesh.vertexBuffer());
            RenderSystem.AutoStorageIndexBuffer sequence = RenderSystem.getSequentialBuffer(info.mode());
            GpuBuffer indices = sequence.getBuffer(info.indexCount());
            draw(state, kind, kind == Kind.MODEL ? modelSettings(state) : new Matrix4f(), vertices, true, pass -> {
                pass.setIndexBuffer(indices, sequence.type());
                pass.drawIndexed(0, 0, info.indexCount(), 1);
            });
        }
    }

    /** What our shader finds in the place of the texture matrix */
    private static Matrix4f modelSettings(RenderState state) {
        Matrix3f normals = switch (state.stage) {
            case ITEM_IN_WORLD -> new Matrix3f();
            case ITEM_SPRITE_TEX -> SPRITE_NORMALS;
            // Otherwise the light cast on models would always be the same regardless of actual directions
            default -> new Matrix3f(view != null ? view : RenderSystem.getModelViewMatrix())
                    .transpose().mul(new Matrix3f(RenderSystem.getModelViewMatrix())).normal();
        };
        if (!normals.isFinite()) {
            normals = new Matrix3f();
        }
        int block = state.lightmap == null ? FULL_BRIGHT : (int) (state.lightmap[0] * FULL_BRIGHT);
        int sky = state.lightmap == null ? FULL_BRIGHT : (int) (state.lightmap[1] * FULL_BRIGHT);
        float kind = state.stage == Stage.GUI ? 2 : block == FULL_BRIGHT && sky == FULL_BRIGHT ? 1 : 0;
        return new Matrix4f(normals).setColumn(3, new Vector4f(block / 16, sky / 16, kind, 1));
    }

    private static void draw(RenderState state, Kind kind, Matrix4f settings, GpuBuffer vertices, boolean vertexLight, Consumer<RenderPass> draw) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderPipeline pipeline = pipeline(kind, state);

        // All of this has to be ready before the pass starts
        boolean textured = pipeline.getSamplers().contains("Sampler0");
        Texture texture = hasTexture(state) ? state.texture : Texture.BLOCKS;
        GpuTextureView image = textured ? texture.getTexView() : null;
        if (textured && image == null) {
            // Still being loaded
            return;
        }
        // The shaders of others take the matrix for what it is, see ExtendedVertices for the light
        boolean extended = kind == Kind.MODEL && ExtendedVertices.isExtended(pipeline.getVertexFormat());
        Vector4f light = extended ? settings.getColumn(3, new Vector4f()) : null;
        if (extended) {
            settings = new Matrix4f();
        }
        // The colors on a screen are those of the model
        float[] color = state.color != null && !(kind == Kind.MODEL && state.stage == Stage.GUI) ? state.color : new float[]{1, 1, 1, 1};
        GpuBufferSlice transforms = RenderSystem.getDynamicUniforms()
                .writeTransform(RenderSystem.getModelViewMatrix(), new Vector4f(color), new Vector3f(), settings);
        RenderTarget screen = minecraft.getMainRenderTarget();
        GpuTextureView target = RenderSystem.outputColorTextureOverride != null ? RenderSystem.outputColorTextureOverride : screen.getColorTextureView();
        GpuTextureView depth = RenderSystem.outputDepthTextureOverride != null ? RenderSystem.outputDepthTextureOverride : screen.getDepthTextureView();

        try (With blend = state.blend != null ? state.blend.applyConstant() : () -> {};
             RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
                                           .createRenderPass(() -> "UMC " + kind, target, OptionalInt.empty(), depth, OptionalDouble.empty())) {
            pass.setPipeline(pipeline);
            scissor(state, pass, target.getHeight(0));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            if (textured) {
                pass.bindTexture("Sampler0", image, texture.getSampler());
            }
            if (kind == Kind.MODEL) {
                pass.bindTexture("Sampler2", minecraft.gameRenderer.lightTexture().getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            }
            pass.setVertexBuffer(0, vertices);
            if (extended && !vertexLight) {
                ExtendedVertices.begin(vertices, (int) light.x * 16, (int) light.y * 16);
            }
            draw.accept(pass);
        } finally {
            ExtendedVertices.end();
        }
    }

    static boolean hasTexture(RenderState state) {
        return state.texture != null && state.texture != Texture.NO_TEXTURE;
    }

    private static void scissor(RenderState state, RenderPass pass, int targetHeight) {
        ScissorState current = RenderSystem.getScissorStateForRenderTypeDraws();
        Rectangle2D range = state.scissor_range;
        if (state.scissor_test != null && !state.scissor_test) {
            return;
        }
        if (state.scissor_test != null && range != null) {
            int scale = Minecraft.getInstance().getWindow().getGuiScale();
            int x = (int) (range.getMinX() * scale);
            int y = (int) (range.getMinY() * scale);
            int width = (int) (range.getWidth() * scale);
            int height = (int) (range.getHeight() * scale);
            //We set origin point at Top-Left corner but OpenGL takes Bottom-Left corner, so wraps y
            pass.enableScissor(x, targetHeight - y - height, Math.max(0, width), Math.max(0, height));
        } else if (current.enabled()) {
            pass.enableScissor(current.x(), current.y(), current.width(), current.height());
        }
    }

    private static RenderPipeline pipeline(Kind kind, RenderState state) {
        PipelineKey wanted = new PipelineKey(
                kind,
                state.depth_test == null || state.depth_test,
                state.depth_mask == null || state.depth_mask,
                state.cull_face == null || state.cull_face,
                state.blend != null ? state.blend.function() : null
        );
        return PIPELINES.computeIfAbsent(wanted, key -> {
            RenderPipeline.Builder builder = RenderPipeline.builder(key.kind.snippet)
                    .withLocation(id("pipeline/" + key.kind.name().toLowerCase(java.util.Locale.ROOT) + "_" + PIPELINES.size()))
                    //? if >=26.1 {
                    /*// OpenGL never writes without a test
                    .withDepthStencilState(key.depthTest
                                           ? new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.LESS_THAN_OR_EQUAL, key.depthWrite)
                                           : new com.mojang.blaze3d.pipeline.DepthStencilState(com.mojang.blaze3d.platform.CompareOp.ALWAYS_PASS, false))
                    .withColorTargetState(key.blend == null
                                          ? com.mojang.blaze3d.pipeline.ColorTargetState.DEFAULT
                                          : new com.mojang.blaze3d.pipeline.ColorTargetState(key.blend))
                    *///?} else {
                    .withDepthTestFunction(key.depthTest ? DepthTestFunction.LEQUAL_DEPTH_TEST : DepthTestFunction.NO_DEPTH_TEST)
                    .withDepthWrite(key.depthWrite)
                    //?}
                    .withCull(key.cull);
            //? if >=26.1 {
            /*RenderPipeline pipeline = builder.build();
            *///?} else
            RenderPipeline pipeline = (key.blend == null ? builder.withoutBlend() : builder.withBlend(key.blend)).build();
            IrisSupport.register(pipeline, key.kind);
            return pipeline;
        });
    }

    public static void addDeferred(Runnable runnable) {
        if (IrisSupport.isShadowPass()) {
            // Would be drawn a second time, as the sun sees it
            return;
        }
        deferredCall.add(runnable);
    }

    public static boolean hasDeferred() {
        return !deferredCall.isEmpty();
    }

    public static void flushDeferred() {
        List<Runnable> calls = new ArrayList<>(deferredCall);
        deferredCall.clear();
        calls.forEach(Runnable::run);
    }

    public enum Stage {
        BLOCK,

        ENTITY, //Also particles

        ITEM_SPRITE_TEX,
        ITEM_IN_WORLD,
        ITEM_IN_GUI,

        GUI,

        OVERLAY,      //Mouseover...
        OVERLAY_TEXT, //Name plates...

        NONE
    }
}
