package cam72cam.mod.mixin.feat.global_renderer;

import cam72cam.mod.math.Vec3d;
import cam72cam.mod.render.GlobalRender;
import cam72cam.mod.render.common.TransparentParts;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import net.minecraft.client.render.CameraView;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldRenderer.class)
public class MixinRenderGlobal {
    @Inject(method = "renderEntities",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;preDrawBlockDamage()V"))
    public void injectRenderGlobal(Entity renderViewEntity, CameraView camera, float partialTicks, CallbackInfo ci) {
        Vec3d pos = GlobalRender.getCameraPos(partialTicks);
        RenderState state = new RenderState().translate(-pos.x, -pos.y, -pos.z);
        GlobalRender.renderGlobalFuncs(state.clone(), partialTicks);
        TransparentParts.end(TransparentParts.isWaiting() ? RenderContext.camera() : Vec3d.ZERO);
    }

    @Inject(method = "renderEntities", at = @At("HEAD"))
    private void beginTransparentParts(CallbackInfo ci) {
        TransparentParts.begin();
    }
}
