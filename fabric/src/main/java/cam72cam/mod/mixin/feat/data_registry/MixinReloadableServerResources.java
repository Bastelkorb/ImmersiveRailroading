package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.mixin.accessor.ARecipeManager;
//? if >=1.18.2 {
import net.minecraft.server.ReloadableServerResources;
//?} else {
/*import net.minecraft.server.ServerResources;
*///?}
import net.minecraft.tags.TagManager;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(/*? if >=1.18.2 {*/ReloadableServerResources/*?} else {*//*ServerResources*//*?}*/.class)
public class MixinReloadableServerResources {
    @Shadow
    @Final
    private RecipeManager recipes;

    @Shadow
    @Final
    private TagManager tagManager;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void shareTags(CallbackInfo ci) {
        ((ARecipeManager) recipes).umc$setTagManager(tagManager);
    }
}
