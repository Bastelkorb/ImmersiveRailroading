package cam72cam.mod.mixin.feat.iris_pbr;

import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.Texture;
import net.coderbot.iris.pipeline.DeferredWorldRenderingPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Gives Iris the normal and specular maps of our models, it only knows those of the game */
@Pseudo
@Mixin(value = DeferredWorldRenderingPipeline.class, remap = false)
public class MixinNewWorldRenderingPipeline {
    @Inject(method = "getCurrentNormalTexture", at = @At("HEAD"), cancellable = true)
    private void normals(CallbackInfoReturnable<Integer> result) {
        answer(RenderContext.currentNormals, result);
    }

    @Inject(method = "getCurrentSpecularTexture", at = @At("HEAD"), cancellable = true)
    private void specular(CallbackInfoReturnable<Integer> result) {
        answer(RenderContext.currentSpecular, result);
    }

    private static void answer(Texture texture, CallbackInfoReturnable<Integer> result) {
        if (texture != null && texture != Texture.NO_TEXTURE && texture.getId() != -1) {
            result.setReturnValue(texture.getId());
        }
    }
}
