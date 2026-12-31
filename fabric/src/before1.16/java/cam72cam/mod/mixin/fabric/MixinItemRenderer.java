package cam72cam.mod.mixin.fabric;

import cam72cam.mod.render.ItemRender;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom renderers are not told what the item is drawn for in these versions */
@Mixin(ItemRenderer.class)
public class MixinItemRenderer {
    @Inject(method = "render", at = @At("HEAD"))
    private void rememberMode(ItemStack stack, ItemTransforms.TransformType mode, boolean leftHand, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay, BakedModel model, CallbackInfo ci) {
        ItemRender.renderedMode = mode;
    }
}
