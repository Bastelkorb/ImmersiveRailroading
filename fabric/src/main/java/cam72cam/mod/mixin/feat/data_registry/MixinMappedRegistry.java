package cam72cam.mod.mixin.feat.data_registry;

//? if >=1.21.4 {
/*import cam72cam.mod.util.RegistryUtil;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/^* Remembers the content of the item tags for the recipes, which are loaded before the registry knows the tags ^/
@Mixin(MappedRegistry.class)
public class MixinMappedRegistry {
    @Inject(method = "prepareTagReload", at = @At("HEAD"))
    private <T> void rememberItemTags(TagLoader.LoadResult<T> loaded, CallbackInfoReturnable<Registry.PendingTags<T>> cir) {
        if (loaded.key().equals(Registries.ITEM)) {
            Map<ResourceLocation, Collection<Holder<T>>> tags = new HashMap<>();
            loaded.tags().forEach((tag, items) -> tags.put(tag.location(), items));
            RegistryUtil.pendingItemTags = tags;
        }
    }
}
*///?}
