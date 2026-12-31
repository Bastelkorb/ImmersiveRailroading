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
    @Shadow
    @Final
    private Map</*? if >=1.21 {*/ModelResourceLocation/*?} else {*//*net.minecraft.resources.ResourceLocation*//*?}*/, BakedModel> bakedTopLevelModels;

    @Inject(method = "bakeModels", at = @At("TAIL"))
    private void onBaked(CallbackInfo ci) {
        ClientEvents.Hooks.modelsBaked(bakedTopLevelModels);
    }
}
