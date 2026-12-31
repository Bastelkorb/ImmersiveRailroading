package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import java.util.Map;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBakery.class)
public class MixinModelBakery {
    //? if >=1.21.4 {
    /*@Inject(method = "bakeModels", at = @At("RETURN"))
    private void onBaked(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<ModelBakery.BakingResult> cir) {
        ClientEvents.Hooks.modelsBaked(cir.getReturnValue().blockStateModels());
    }
    *///?} else {
    @Shadow
    @Final
    private Map</*? if >=1.21 {*/ModelResourceLocation/*?} else {*//*net.minecraft.resources.ResourceLocation*//*?}*/, BakedModel> bakedTopLevelModels;

    @Inject(method = /*? if >=1.19.3 {*/"bakeModels"/*?} else {*//*"uploadTextures"*//*?}*/, at = @At("TAIL"))
    private void onBaked(/*? if >=1.19.3 || <1.15 {*/CallbackInfo ci/*?} else {*//*org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.client.renderer.texture.AtlasSet> cir*//*?}*/) {
        ClientEvents.Hooks.modelsBaked(bakedTopLevelModels);
    }
    //?}
}
