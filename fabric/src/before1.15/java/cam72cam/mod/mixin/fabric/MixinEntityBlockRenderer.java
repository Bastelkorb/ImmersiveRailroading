package cam72cam.mod.mixin.fabric;

import cam72cam.mod.render.ItemRender;
import net.minecraft.client.renderer.EntityBlockRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no registry for custom item renderers in these versions */
@Mixin(EntityBlockRenderer.class)
public class MixinEntityBlockRenderer {
    @Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
    private void renderOwn(ItemStack stack, CallbackInfo ci) {
        if (ItemRender.renderCustom(stack)) {
            ci.cancel();
        }
    }
}
