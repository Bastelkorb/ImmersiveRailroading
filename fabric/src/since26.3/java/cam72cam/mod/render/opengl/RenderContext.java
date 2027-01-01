package cam72cam.mod.render.opengl;

import cam72cam.mod.ModCore;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.platform.client.Matrices;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
//? if <26.4
import com.mojang.blaze3d.systems.ScissorState;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.rendering.v1.FeatureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhase;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRenderer;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryStack;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Draws with the graphics interface of the game. How something is drawn is part of a pipeline, everything else is handed
 * over with each draw. The game collects everything first and then draws it in a few large passes, so here all of our
 * draws are prepared as soon as they are asked for and take part in these passes later on.
 */
public class RenderContext {
    //Lightmap UV coordinate for full bright
    public static final int FULL_BRIGHT = 240;

    /** What is drawn, see {@link #pipeline(Kind, RenderState)} */
    enum Kind {
        /** Triangles with normals, see {@link VBO} */
        MODEL(RenderPipeline.builder()
                            .withBindGroupLayout(BindGroupLayouts.GLOBALS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
                            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.FOG)
                            .withBindGroupLayout(BindGroupLayouts.LIGHTING)
                            .withVertexShader(id("core/model")).withFragmentShader(id("core/model"))
                            .withBindGroupLayout(BindGroupLayouts.SAMPLER0_SAMPLER2),
              ModelFormats.VERTICES, PrimitiveTopology.TRIANGLES),
        COLORED(RenderPipeline.builder()
                              .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
                              .withVertexShader("core/position_color").withFragmentShader("core/position_color"),
                DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.QUADS),
        TEXTURED(RenderPipeline.builder()
                               .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
                               .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
                               .withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color"),
                 DefaultVertexFormat.POSITION_TEX_COLOR, PrimitiveTopology.QUADS),
        LINES(RenderPipeline.builder()
                            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS).withBindGroupLayout(BindGroupLayouts.PROJECTION)
                            .withVertexShader("core/position_color").withFragmentShader("core/position_color"),
              DefaultVertexFormat.POSITION_COLOR, PrimitiveTopology.DEBUG_LINES);

        private final RenderPipeline.Snippet snippet;
        private final VertexFormat format;
        private final PrimitiveTopology topology;

        Kind(RenderPipeline.Builder builder, VertexFormat format, PrimitiveTopology topology) {
            builder.withVertexBinding(0, format).withPrimitiveTopology(topology);
            if (format == ModelFormats.VERTICES) {
                builder.withVertexBinding(1, ModelFormats.DRAW);
            }
            this.snippet = builder.buildSnippet();
            this.format = format;
            this.topology = topology;
        }

        private boolean textured() {
            return this == MODEL || this == TEXTURED;
        }
    }

    private record PipelineKey(Kind kind, boolean depthTest, boolean depthWrite, boolean cull, BlendFunction blend) {
    }

    private record Scissor(int x, int y, int width, int height) {
    }

    /** Everything that is needed to draw once it is time for it */
    private record Prepared(Kind kind, RenderPipeline pipeline, @Nullable RenderState maps, GpuTextureView image, GpuSampler sampler, GpuTextureView lightmap, GpuBufferSlice transforms,
                            @Nullable Scissor scissor, GpuBufferSlice vertices, @Nullable GpuBufferSlice settings, boolean indexed, int first, int count) implements SubmitNode {
        private static final FeatureRendererType<Prepared> TYPE = FeatureRendererType.create("UMC");

        @Override
        public FeatureRendererType<Prepared> featureType() {
            return TYPE;
        }

        private void draw(RenderPass pass) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline/*? if >=26.4 {*//*, pass.activeSubpass()*//*?}*/));
            if (scissor != null) {
                pass.enableScissor(scissor.x, scissor.y, scissor.width, scissor.height);
            }
            pass.setUniform("DynamicTransforms", transforms);
            if (kind.textured()) {
                pass.setUniform("Sampler0", image, sampler);
            }
            RenderState oldState = currentState.get();
            if (maps != null) {
                // Shader packs ask for the textures that belong to this one, see MixinNewWorldRenderingPipeline
                currentState.set(maps);
            }
            if (kind == Kind.MODEL) {
                pass.setUniform("Sampler2", lightmap, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            }
            pass.setVertexBuffer(0, vertices);
            if (settings != null) {
                pass.setVertexBuffer(1, settings);
            }
            if (indexed) {
                // It may have been replaced by a larger one in the meantime
                RenderSystem.AutoStorageIndexBuffer sequence = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
                pass.setIndexBuffer(sequence.getBuffer(), sequence.type());
                pass.drawIndexed(count, 1, first, 0, 0);
            } else {
                pass.draw(count, 1, first, 0);
            }
            if (maps != null) {
                currentState.set(oldState);
            }
            if (scissor != null) {
                pass.disableScissor();
            }
        }
    }

    private static final class Renderer implements FeatureRenderer<Prepared> {
        @Override
        public void prepareGroup(FeatureFrameContext context, List<Prepared> draws, boolean ordered) {
            // Everything is ready
        }

        @Override
        public void executeGroup(FeatureFrameContext context, @Nullable OitStage stage, RenderPass pass, int index, List<Prepared> draws, boolean ordered) {
            // Not every pass has them, such as the one for the shadows of Iris
            RenderSystem.bindDefaultUniforms(pass);
            draws.forEach(draw -> draw.draw(pass));
        }
    }

    private static final SubmitRenderPhase<Prepared> OPAQUE = new SubmitRenderPhase<>(nodes -> nodes.solid);
    private static final SubmitRenderPhase<Prepared> BLENDED = blended(nodes -> nodes.translucentCustomGeometry);
    private static final SubmitRenderPhase<Prepared> DEFERRED = blended(nodes -> nodes.afterTerrain);

    private static SubmitRenderPhase<Prepared> blended(Function<SubmitNodeCollection, SimpleFeatureRenderPhase> phase) {
        // The improved transparency of the game needs shaders which know about it and has no use for other ways to blend
        return new SubmitRenderPhase<>(nodes -> phase.apply(nodes) == nodes.oitTranslucent ? nodes.solid : phase.apply(nodes));
    }

    private static final Map<PipelineKey, RenderPipeline> PIPELINES = new HashMap<>();
    private static final ByteBufferBuilder MESHES = new ByteBufferBuilder(64 * 1024);

    public static float lastLightX;
    public static float lastLightY;

    public static ThreadLocal<RenderState> currentState = new ThreadLocal<>();

    /** The matrix of the game while one of ours is applied */
    private static Matrix4f view = null;
    /** Whether the light of the world is turned by 90 degrees, see {@link Stage#ITEM_SPRITE_TEX} */
    private static final Matrix3f SPRITE_NORMALS = new Matrix3f().rotateY((float) Math.toRadians(90)).transpose();

    /** What is drawn on, unless the game collects at the moment. Otherwise only its height is known, and only if it matters. */
    private static RenderTarget target = null;
    private static int targetHeight = 0;
    private static boolean deferred = false;

    private RenderContext() {
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModCore.MODID, path);
    }

    static void registerClientEvents() {
        FeatureRendererRegistry.register(Prepared.TYPE, Renderer::new);
    }

    /** Draws on something else than the screen, right away */
    public static With drawOn(RenderTarget other) {
        RenderTarget old = target;
        target = other;
        return () -> target = old;
    }

    /** Has to be known for images which are not as high as the screen */
    static With drawOn(int height) {
        int old = targetHeight;
        targetHeight = height;
        return () -> targetHeight = old;
    }

    /** What the matrices of the game are changed by at the moment */
    public static Matrix4f pose() {
        Matrix4f current = Matrices.modelView();
        return view == null ? new Matrix4f() : new Matrix4f(view).invert().mul(current);
    }

    /** Takes back what the matrices of the game are changed by for a moment */
    public static With restoreView() {
        if (view == null) {
            return () -> { };
        }
        Matrix4f own = Matrices.modelView();
        Matrix4f old = view;
        Matrices.setModelView(old);
        view = null;
        return () -> {
            Matrices.setModelView(own);
            view = old;
        };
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

        // All that is collected by the game shares its projection
        if (state.projection != null && Batches.collector() == null) {
            RenderSystem.backupProjectionMatrix();
            ProjectionMatrixBuffer projection = new ProjectionMatrixBuffer("UMC projection");
            RenderSystem.setProjectionMatrix(projection.getBuffer(state.projection.copy().transpose().convertToMoj()), RenderSystem.getProjectionType());
            restore.add(() -> {
                RenderSystem.restoreProjectionMatrix();
                projection.close();
            });
        }

        if (state.stage == Stage.ITEM_SPRITE_TEX) {
            GpuBufferSlice lights = RenderSystem.getShaderLights();
            Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.LEVEL);
            if (lights != null) {
                restore.add(() -> RenderSystem.setShaderLights(lights));
            }
        }

        RenderState oldState = currentState.get();
        currentState.set(state);
        restore.add(() -> currentState.set(oldState));

        return () -> restore.forEach(Runnable::run);
    }

    /** Draws a part of a model */
    static void drawModel(RenderState state, GpuBuffer vertices, int first, int count) {
        try (With ignored = apply(state)) {
            draw(state, Kind.MODEL, vertices.slice(), false, first, count);
        }
    }

    /** Draws quads with the textures of the blocks, in the same way as models */
    public static void drawQuads(RenderState state, Consumer<BufferBuilder> quads) {
        BufferBuilder builder = new BufferBuilder(MESHES, PrimitiveTopology.QUADS, Kind.MODEL.format);
        quads.accept(builder);
        MeshData mesh = builder.build();
        if (mesh != null) {
            drawMesh(state.clone().texture(Texture.BLOCKS), Kind.MODEL, mesh);
        }
    }

    static BufferBuilder begin(Kind kind) {
        return new BufferBuilder(MESHES, kind.topology, kind.format);
    }

    /** Draws and frees the mesh */
    static void drawMesh(RenderState state, Kind kind, MeshData mesh) {
        try (mesh; With ignored = apply(state)) {
            MeshData.DrawState info = mesh.drawState();
            GpuBufferSlice vertices = RenderSystem.getDevice().createCommandEncoder().transientMemory().uploadGpu(mesh.vertexBuffer(), 16, GpuBuffer.USAGE_VERTEX);
            boolean quads = info.primitiveTopology() == PrimitiveTopology.QUADS;
            if (quads) {
                // Makes sure that there are enough of them
                RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS).getBuffer(info.indexCount());
            }
            draw(state, kind, vertices, quads, 0, quads ? info.indexCount() : info.vertexCount());
        }
    }

    /** All that is the same for a whole model, see {@link ModelFormats#DRAW} */
    private static GpuBufferSlice modelSettings(RenderState state) {
        Matrix4f current = Matrices.modelView();
        Matrix3f normals = switch (state.stage) {
            case ITEM_IN_WORLD -> new Matrix3f();
            case ITEM_SPRITE_TEX -> SPRITE_NORMALS;
            // Otherwise the light cast on models would always be the same regardless of actual directions
            default -> new Matrix3f(view != null ? view : current).transpose().mul(new Matrix3f(current)).normal();
        };
        if (!normals.isFinite()) {
            normals = new Matrix3f();
        }
        int block = state.lightmap == null ? FULL_BRIGHT : (int) (state.lightmap[0] * FULL_BRIGHT);
        int sky = state.lightmap == null ? FULL_BRIGHT : (int) (state.lightmap[1] * FULL_BRIGHT);
        float kind = state.stage == Stage.GUI ? 2 : block == FULL_BRIGHT && sky == FULL_BRIGHT ? 1 : 0;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            return RenderSystem.getDevice().createCommandEncoder().transientMemory()
                    .uploadGpu(ModelFormats.write(stack, normals, block, sky, kind), 16, GpuBuffer.USAGE_VERTEX);
        }
    }

    private static void draw(RenderState state, Kind kind, GpuBufferSlice vertices, boolean indexed, int first, int count) {
        Minecraft minecraft = Minecraft.getInstance();
        Texture texture = hasTexture(state) ? state.texture : Texture.BLOCKS;
        GpuTextureView image = kind.textured() ? texture.getTexView() : null;
        if (kind.textured() && image == null) {
            // Still being loaded
            return;
        }
        RenderTarget screen = target != null ? target : minecraft.gameRenderer.mainRenderTarget();
        // The colors on a screen are those of the model
        Vector4f color = state.color != null && !(kind == Kind.MODEL && state.stage == Stage.GUI) ? new Vector4f(state.color) : new Vector4f(1);
        if (state.blend != null) {
            color.mul(state.blend.constant());
        }
        Prepared prepared = new Prepared(
                kind,
                pipeline(kind, state),
                kind == Kind.MODEL && (state.getNormals() != null || state.getSpecular() != null) ? state.clone() : null,
                image,
                kind.textured() ? texture.getSampler() : null,
                kind == Kind.MODEL ? minecraft.gameRenderer.lightmap() : null,
                RenderSystem.getDynamicUniforms().writeTransform(Matrices.modelView(), color, new Vector3f(), new Matrix4f()),
                scissor(state, targetHeight != 0 ? targetHeight : screen.height),
                vertices, kind == Kind.MODEL ? modelSettings(state) : null, indexed, first, count
        );

        if (Batches.collector() != null) {
            Batches.collector().submitCustom(deferred ? DEFERRED : state.blend != null && state.blend.function() != null ? BLENDED : OPAQUE, prepared);
            return;
        }
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(
                () -> "UMC " + kind, /*? if >=26.4 {*//*net.minecraft.client.renderer.RenderPassLayouts.COLOR_DEPTH, *//*?}*/screen.getColorTextureView(), Optional.empty(), screen.getDepthTextureView(), OptionalDouble.empty())) {
            RenderSystem.bindDefaultUniforms(pass);
            prepared.draw(pass);
        }
    }

    static boolean hasTexture(RenderState state) {
        return state.texture != null && state.texture != Texture.NO_TEXTURE;
    }

    private static @Nullable Scissor scissor(RenderState state, int targetHeight) {
        //? if <26.4
        ScissorState current = RenderSystem.getScissorStateForRenderTypeDraws();
        Rectangle2D range = state.scissor_range;
        if (state.scissor_test != null && !state.scissor_test) {
            return null;
        }
        if (state.scissor_test != null && range != null) {
            int scale = Minecraft.getInstance().getWindow().getGuiScale();
            int x = (int) (range.getMinX() * scale);
            int y = (int) (range.getMinY() * scale);
            int width = (int) (range.getWidth() * scale);
            int height = (int) (range.getHeight() * scale);
            //We set origin point at Top-Left corner but the game takes Bottom-Left corner, so wraps y
            return new Scissor(x, targetHeight - y - height, Math.max(0, width), Math.max(0, height));
        }
        //? if >=26.4 {
        /*return null;
        *///?} else
        return current.enabled() ? new Scissor(current.x(), current.y(), current.width(), current.height()) : null;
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
            RenderPipeline pipeline = RenderPipeline.builder(key.kind.snippet)
                    .withLocation(id("pipeline/" + key.kind.name().toLowerCase(Locale.ROOT) + "_" + PIPELINES.size()))
                    // Nothing was ever written without a test. What is far away has the smaller depth.
                    .withDepthStencilState(key.depthTest
                                           ? new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, key.depthWrite)
                                           : new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                    .withColorTargetState(key.blend == null ? ColorTargetState.DEFAULT : new ColorTargetState(key.blend))
                    .withCull(key.cull)
                    .build();
            IrisSupport.register(pipeline, key.kind);
            return pipeline;
        });
    }

    /** Is drawn after everything else in the world that hides what is behind it */
    public static void addDeferred(Runnable runnable) {
        if (IrisSupport.isShadowPass()) {
            // Would be drawn a second time, as the sun sees it
            return;
        }
        boolean old = deferred;
        deferred = true;
        try {
            runnable.run();
        } finally {
            deferred = old;
        }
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
