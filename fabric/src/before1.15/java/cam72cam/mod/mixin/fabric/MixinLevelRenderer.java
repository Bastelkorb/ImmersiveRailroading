package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.platform.client.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no event for the outline of blocks in these versions */
@Mixin(LevelRenderer.class)
public class MixinLevelRenderer {
    @Inject(method = "renderHitOutline", at = @At("HEAD"))
    private void onOutline(Camera camera, HitResult hit, int pass, CallbackInfo ci) {
        if (pass == 0 && hit.getType() == HitResult.Type.BLOCK) {
            ClientEvents.Hooks.mouseover(new PoseStack(), Minecraft.getInstance().getFrameTime());
        }
    }
}
