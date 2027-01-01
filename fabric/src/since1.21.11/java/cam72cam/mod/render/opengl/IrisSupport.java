package cam72cam.mod.render.opengl;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.irisshaders.iris.pipeline.IrisPipelines;
import net.irisshaders.iris.uniforms.CapturedRenderingState;
//? if >=26.4 {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.pipeline.variant.EntityRenderPipelineVariant;
*///?} else
import net.minecraft.client.renderer.RenderPipelines;

/** Tells shader packs what we draw. Does nothing without Iris. */
final class IrisSupport {
    private static final boolean INSTALLED = FabricLoader.getInstance().isModLoaded("iris");

    private IrisSupport() {
    }

    /** Has to be called for every pipeline, as Iris leaves out what it does not know */
    static void register(RenderPipeline pipeline, RenderContext.Kind kind) {
        if (INSTALLED) {
            Calls.register(pipeline, kind);
        }
    }

    static boolean isShadowPass() {
        return INSTALLED && Calls.isShadowPass();
    }

    /** IDs of the entity, block entity and item that are drawn at the moment */
    static int[] ids() {
        return INSTALLED ? Calls.ids() : new int[]{0, 0, 0};
    }

    /** Only loaded if there is Iris */
    private static final class Calls {
        static void register(RenderPipeline pipeline, RenderContext.Kind kind) {
            switch (kind) {
                // These also cast shadows
                //? if >=26.4 {
                /*case MODEL -> IrisPipelines.copyPipeline(RenderPipelines.entity(new RenderPipelines.EntityParameters(
                        pipeline.getColorTargetStates().getFirst().blendFunction().isPresent() ? EntityRenderPipelineVariant.TRANSLUCENT : EntityRenderPipelineVariant.CUTOUT, null)), pipeline);
                *///?} else {
                case MODEL -> IrisPipelines.copyPipeline(
                        /*? if >=26.3 {*//*pipeline.getColorTargetStates().getFirst().blendFunction()*//*?} else {*/pipeline.getBlendFunction()/*?}*/.isPresent() ? RenderPipelines.ENTITY_TRANSLUCENT : RenderPipelines.ENTITY_CUTOUT_NO_CULL, pipeline);
                //?}
                case TEXTURED -> IrisApi.getInstance().assignPipeline(pipeline, IrisProgram.TEXTURED);
                case COLORED, LINES -> IrisApi.getInstance().assignPipeline(pipeline, IrisProgram.BASIC);
            }
        }

        static boolean isShadowPass() {
            return IrisApi.getInstance().isRenderingShadowPass();
        }

        static int[] ids() {
            CapturedRenderingState state = CapturedRenderingState.INSTANCE;
            return new int[]{state.getCurrentRenderedEntity(), state.getCurrentRenderedBlockEntity(), state.getCurrentRenderedItem()};
        }
    }
}
