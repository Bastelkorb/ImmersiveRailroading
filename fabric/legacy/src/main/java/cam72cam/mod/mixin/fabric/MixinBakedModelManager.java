package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.render.model.BakedModelManager;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.registry.MutableRegistry;
import net.minecraft.util.registry.Registry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the models of the mods to the ones from the resource packs */
@Mixin(BakedModelManager.class)
public class MixinBakedModelManager {
    @Shadow
    private Registry<ModelIdentifier, BakedModel> bakedModels;

    @Inject(method = "reload", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/block/BlockModelShapes;reload()V"))
    private void modelsBaked(ResourceManager manager, CallbackInfo ci) {
        ClientEvents.Hooks.modelsBaked((MutableRegistry<ModelIdentifier, BakedModel>) this.bakedModels);
    }
}
