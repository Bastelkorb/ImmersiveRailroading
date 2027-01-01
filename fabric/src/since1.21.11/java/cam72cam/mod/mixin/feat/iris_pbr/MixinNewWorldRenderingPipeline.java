package cam72cam.mod.mixin.feat.iris_pbr;

import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.render.opengl.Texture;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
//? if >=26.4 {
/*import net.minecraft.client.renderer.texture.TextureHandle;
*///?} else
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PBR handler for RenderContext (optional)
 */
@Pseudo
@Mixin(value = IrisRenderingPipeline.class, remap = false)
public class MixinNewWorldRenderingPipeline {
    @Shadow
    private /*? if >=26.4 {*//*TextureHandle*//*?} else {*/AbstractTexture/*?}*/ currentNormalTexture;

    @Shadow
    private /*? if >=26.4 {*//*TextureHandle*//*?} else {*/AbstractTexture/*?}*/ currentSpecularTexture;

    @Inject(method = "onSetAlbedoTex", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/pbr/texture/PBRTextureManager;notifyPBRTexturesChanged()V"))
    private void onSetPBRTex(GpuTextureView albedo, CallbackInfo ci) {
        RenderState state = RenderContext.currentState.get();
        if (state != null) {
            /*? if >=26.4 {*//*TextureHandle*//*?} else {*/AbstractTexture/*?}*/ normals = universalmodcore$wrap(state.getNormals());
            if (normals != null) {
                currentNormalTexture = normals;
            }
            /*? if >=26.4 {*//*TextureHandle*//*?} else {*/AbstractTexture/*?}*/ specular = universalmodcore$wrap(state.getSpecular());
            if (specular != null) {
                currentSpecularTexture = specular;
            }
        }
    }

    @Unique
    private static /*? if >=26.4 {*//*TextureHandle*//*?} else {*/AbstractTexture/*?}*/ universalmodcore$wrap(Texture source) {
        GpuTextureView view = source == null ? null : source.getTexView();
        return view == null || view.isClosed() ? null : new cam72cam.mod.render.opengl.WrappedTexture(view, source.getSampler());
    }
}
