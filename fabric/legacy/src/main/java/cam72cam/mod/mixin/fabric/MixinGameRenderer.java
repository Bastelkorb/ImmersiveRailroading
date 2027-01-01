package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dragging with the mouse and drawing at the block it points at */
@Mixin(GameRenderer.class)
public class MixinGameRenderer {
    @Inject(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseInput;updateMouse()V", shift = At.Shift.AFTER))
    private void mouseMoved(CallbackInfo ci) {
        MinecraftClient client = MinecraftClient.getInstance();
        ClientEvents.Hooks.mouseMoved(client.mouse.x, client.mouse.y);
    }

    @Inject(method = "renderWorld(IFJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/WorldRenderer;drawBlockOutline(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/util/hit/BlockHitResult;IF)V"))
    private void mouseover(int pass, float partialTicks, long time, CallbackInfo ci) {
        ClientEvents.Hooks.mouseover(partialTicks);
    }
}
