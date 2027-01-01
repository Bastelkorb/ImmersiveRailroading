package cam72cam.mod.mixin.fabric;

import cam72cam.mod.render.ItemRender;
import net.minecraft.client.render.item.ItemRenderer;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.json.ModelTransformation;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells our models what is drawn, and where */
@Mixin(ItemRenderer.class)
public class MixinItemRenderer {
    @Inject(method = "method_12459(Lnet/minecraft/item/ItemStack;Lnet/minecraft/client/render/model/BakedModel;Lnet/minecraft/client/render/model/json/ModelTransformation$Mode;Z)V", at = @At("HEAD"))
    private void prepare(ItemStack stack, BakedModel model, ModelTransformation.Mode mode, boolean leftHand, CallbackInfo ci) {
        if (model instanceof ItemRender.BakedItemModel) {
            ((ItemRender.BakedItemModel) model).prepare(stack, mode);
        }
    }

    @Inject(method = "method_12456(Lnet/minecraft/item/ItemStack;IILnet/minecraft/client/render/model/BakedModel;)V", at = @At("HEAD"))
    private void prepareGui(ItemStack stack, int x, int y, BakedModel model, CallbackInfo ci) {
        if (model instanceof ItemRender.BakedItemModel) {
            ((ItemRender.BakedItemModel) model).prepare(stack, ModelTransformation.Mode.GUI);
        }
    }
}
