package cam72cam.mod.mixin.feat.global_renderer;

import cam72cam.mod.math.Vec3d;
import cam72cam.mod.render.GlobalRender;
import cam72cam.mod.render.common.TransparentParts;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
//? if >=1.21
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
//? if <1.21.11
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
//? if >=1.19.3 {
import org.joml.Matrix4f;
//?} else {
/*import com.mojang.math.Matrix4f;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public class MixinRenderGlobal {
    //? if <1.15 {
    /*@Inject(method = "renderEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;setupDestroyState()V"))
    public void injectRenderGlobal(Camera camera, net.minecraft.client.renderer.culling.Culler culler, float partialTicks, CallbackInfo ci) {
        com.mojang.blaze3d.platform.Lighting.turnOff();
        RenderType.cutoutMipped().setupRenderState();
        Vec3d pos = GlobalRender.getCameraPos(partialTicks);
        GlobalRender.renderGlobalFuncs(new RenderState().translate(-pos.x, -pos.y, -pos.z), partialTicks);
        RenderType.cutoutMipped().clearRenderState();
        com.mojang.blaze3d.platform.Lighting.turnOn();
        TransparentParts.end(Vec3d.ZERO);
    }

    @Inject(method = "renderEntities", at = @At("HEAD"))
    private void beginTransparentParts(CallbackInfo ci) {
        TransparentParts.begin();
    }
    *///?} else {
    //For GlobalRender
    //? if >=1.21.11 {
    /*// Entities and block entities belong to the main pass, method_62214 is its lambda
    @Inject(method = /^? if >=26.1 {^//^"lambda$addMainPass$0"^//^?} else {^/"method_62214"/^?}^/,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;checkPoseStack(Lcom/mojang/blaze3d/vertex/PoseStack;)V", ordinal = 0))
    private void injectRenderGlobal(CallbackInfo ci, @Local PoseStack pose) {
        DeltaTracker delta = net.minecraft.client.Minecraft.getInstance().getDeltaTracker();
    *///?} else if >=1.21.4 {
    /*// Entities and block entities belong to the main pass, method_62214 is its lambda
    @Inject(method = "method_62214",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;checkPoseStack(Lcom/mojang/blaze3d/vertex/PoseStack;)V", ordinal = 1))
    private void injectRenderGlobal(CallbackInfo ci, @Local(argsOnly = true) DeltaTracker delta, @Local PoseStack pose) {
    *///?} else {
    @Inject(method = "renderLevel",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;checkPoseStack(Lcom/mojang/blaze3d/vertex/PoseStack;)V", ordinal = 1))
    //? if >=1.21 {
    public void injectRenderGlobal(DeltaTracker delta, boolean outline, Camera camera, GameRenderer gameRenderer,
                                   LightTexture lightTexture, Matrix4f matrix4f1, Matrix4f matrix, CallbackInfo ci,
                                   @Local PoseStack pose) {
    //?} else if >=1.20.5 {
    /*public void injectRenderGlobal(float partialTicks, long finish, boolean outline, Camera camera, GameRenderer gameRenderer,
                                   LightTexture lightTexture, Matrix4f matrix4f1, Matrix4f matrix, CallbackInfo ci,
                                   @Local PoseStack pose) {
    *///?} else {
    /*public void injectRenderGlobal(PoseStack pose, float partialTicks, long finish, boolean outline, Camera camera, GameRenderer gameRenderer,
                                   LightTexture lightTexture, Matrix4f matrix, CallbackInfo ci) {
    *///?}
    //?}
        //? if >=1.21
        float partialTicks = delta.getGameTimeDeltaPartialTick(false);
        //? if <1.21.11
        RenderType.cutoutMipped().setupRenderState();
        Vec3d pos = GlobalRender.getCameraPos(partialTicks);
        RenderState state = new RenderState(pose).translate(-pos.x, -pos.y, -pos.z);
        GlobalRender.renderGlobalFuncs(state.clone(), partialTicks);
        //? if <1.21.11
        RenderType.cutoutMipped().clearRenderState();
    }

    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void beginTransparentParts(CallbackInfo ci) {
        TransparentParts.begin();
    }

    // Everything that hides something has been drawn, translucent blocks come next
    //? if >=1.21.11 {
    /*@Inject(method = /^? if >=26.1 {^//^"lambda$addMainPass$0"^//^?} else {^/"method_62214"/^?}^/,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;checkPoseStack(Lcom/mojang/blaze3d/vertex/PoseStack;)V", ordinal = /^? if >=26.1 {^//^1^//^?} else {^/2/^?}^/))
    *///?} else {
    @Inject(method = /*? if >=1.21.4 {*//*"method_62214"*//*?} else {*/"renderLevel"/*?}*/,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;endBatch()V", ordinal = 0, shift = At.Shift.AFTER))
    //?}
    private void drawTransparentParts(CallbackInfo ci) {
        //? if <1.17 {
        /*if (TransparentParts.isWaiting()) {
            // The last entity may still be missing
            net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
            RenderType.cutout().setupRenderState();
            com.mojang.blaze3d.platform.Lighting.turnBackOn();
            TransparentParts.end(Vec3d.ZERO);
            com.mojang.blaze3d.platform.Lighting.turnOff();
            RenderType.cutout().clearRenderState();
        }
        *///?}
        TransparentParts.end(Vec3d.ZERO);
    }
    //?}
}
