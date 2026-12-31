package cam72cam.mod.mixin.fabric;

import cam72cam.mod.render.ItemRender;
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
    private static final String WORLD = "renderStatic(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/resources/model/BakedModel;Lnet/minecraft/client/renderer/block/model/ItemTransforms$TransformType;Z)V";
    private static final String GUI = "renderGuiItem(Lnet/minecraft/world/item/ItemStack;IILnet/minecraft/client/resources/model/BakedModel;)V";

    @Inject(method = WORLD, at = @At("HEAD"))
    private void rememberMode(ItemStack stack, BakedModel model, ItemTransforms.TransformType mode, boolean leftHand, CallbackInfo ci) {
        ItemRender.renderedMode = mode;
    }

    @Inject(method = GUI, at = @At("HEAD"))
    private void rememberGui(ItemStack stack, int x, int y, BakedModel model, CallbackInfo ci) {
        ItemRender.renderedMode = ItemTransforms.TransformType.GUI;
    }

    /** Items on the ground are drawn without any of the methods above */
    @Inject(method = {WORLD, GUI}, at = @At("RETURN"))
    private void forgetMode(CallbackInfo ci) {
        ItemRender.renderedMode = ItemTransforms.TransformType.GROUND;
    }
}
