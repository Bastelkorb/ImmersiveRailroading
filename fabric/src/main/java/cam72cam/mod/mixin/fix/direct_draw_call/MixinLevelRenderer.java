package cam72cam.mod.mixin.fix.direct_draw_call;

import cam72cam.mod.render.ShaderHelper;
import cam72cam.mod.render.opengl.RenderContext;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
//? if >=1.21
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
//? if <1.21.11
import net.minecraft.client.renderer.LightTexture;
//? if >=1.19.3 {
import org.joml.Matrix4f;
//?} else {
/*import com.mojang.math.Matrix4f;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//TODO why don't work with shader?
@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    //For DirectDraw call
    //Render our ones delayed for better occlusion
    //? if >=1.21.11 {
    /*// The last pass of the frame, method_75413 is its lambda
    @Inject(method = /^? if >=26.1 {^//^"lambda$addLateDebugPass$0"^//^?} else {^/"method_75413"/^?}^/, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderBuffers;bufferSource()Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;"))
    private void renderDeferred(CallbackInfo ci) {
        RenderContext.flushDeferred();
    }
    *///?} else {
    //? if >=1.21.4 {
    /*// The last pass of the frame, method_62212 is its lambda
    @Inject(method = "method_62212", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/debug/DebugRenderer;renderAfterTranslucents(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;DDD)V"))
    private void renderDeferred(CallbackInfo ci) {
    *///?} else {
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = /*? if >=1.19 {*/"Lnet/minecraft/client/renderer/LevelRenderer;renderDebug(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/Camera;)V"/*?} else {*//*"Lnet/minecraft/client/renderer/LevelRenderer;renderDebug(Lnet/minecraft/client/Camera;)V"*//*?}*/))
    //? if >=1.21 {
    public void renderDeferred(DeltaTracker delta, boolean outline, Camera camera, GameRenderer gameRenderer,
                               LightTexture lightTexture, Matrix4f matrix4f1, Matrix4f matrix, CallbackInfo ci) {
    //?} else if >=1.20.5 {
    /*public void renderDeferred(float partialTicks, long finish, boolean outline, Camera camera, GameRenderer gameRenderer,
                               LightTexture lightTexture, Matrix4f matrix4f1, Matrix4f matrix, CallbackInfo ci) {
    *///?} else {
    /*public void renderDeferred(com.mojang.blaze3d.vertex.PoseStack pose, float partialTicks, long finish, boolean outline, Camera camera, GameRenderer gameRenderer,
                               LightTexture lightTexture, Matrix4f matrix, CallbackInfo ci) {
    *///?}
    //?}
        Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();

        RenderContext.flushDeferred();

        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
    }
    //?}

    //Enable depthMask if we have something special to render, see MixinWeatherRenderer for newer versions
    //? if <1.21.4 {
    @ModifyArg(method = {"renderSnowAndRain", "renderWorldBorder"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;depthMask(Z)V", ordinal = 0, remap = false))
    private boolean allowDepthMask(boolean original) {
        return original || RenderContext.hasDeferred() && !ShaderHelper.isIrisShaderEnabled();
    }
    //?}
}
