package cam72cam.mod.mixin.feat.data_registry;

//? if >=1.21.4 {
/*import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.event.platform.RegisterRecipeEvent;
import cam72cam.mod.util.RegistryUtil;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.SortedMap;

/^*
 * Used for posting <code>RegisterRecipeEvent</code> since 1.21.2, see MixinRecipeManager for older versions
 * @see RegisterRecipeEvent
 ^/
@Mixin(RecipeManager.class)
public class MixinRecipePreparation {
    @Shadow
    @Final
    private HolderLookup.Provider registries;

    @Inject(method = "prepare(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)Lnet/minecraft/world/item/crafting/RecipeMap;",
            at = @At(value = "INVOKE", target = "Ljava/util/SortedMap;forEach(Ljava/util/function/BiConsumer;)V", remap = false))
    private void addRecipes(CallbackInfoReturnable<RecipeMap> cir, @Local SortedMap<ResourceLocation, Recipe<?>> recipes) {
        // Tags are loaded, but not bound to the items yet
        RegistryUtil.recipeBuildingContext(RegistryUtil.pendingItemTags);
        try {
            CommonEvents.Hooks.recipes(new RegisterRecipeEvent(recipes, registries));
        } finally {
            RegistryUtil.recipeBuildingContext(null);
        }
    }
}
*///?}
