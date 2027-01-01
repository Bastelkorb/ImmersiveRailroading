package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.event.platform.GeneratedEntries;
import cam72cam.mod.event.platform.RegisterAdvancementEvent;
import cam72cam.mod.event.platform.RegisterRecipeEvent;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.RegistryLoadTask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Used for posting <code>RegisterRecipeEvent</code> and <code>RegisterAdvancementEvent</code> since 26.3,
 * see MixinRecipePreparation and MixinAdvancement for older versions
 * @see RegisterRecipeEvent
 * @see RegisterAdvancementEvent
 */
@Mixin(RegistryDataLoader.class)
public class MixinRegistryDataLoader {
    /** Runs as soon as all of the registries have been loaded */
    @ModifyExpressionValue(method = "lambda$load$0", at = @At(value = "INVOKE",
            target = "Ljava/util/concurrent/CompletableFuture;allOf([Ljava/util/concurrent/CompletableFuture;)Ljava/util/concurrent/CompletableFuture;", remap = false))
    private static CompletableFuture<Void> addGenerated(CompletableFuture<Void> loaded, @Local(ordinal = 2) List<RegistryLoadTask<?>> loadTasks,
                                                        @Local(ordinal = 1, argsOnly = true) List<HolderLookup.RegistryLookup<?>> contextRegistries,
                                                        @Local(argsOnly = true) Executor executor) {
        return loaded.thenRunAsync(() -> GeneratedEntries.add(loadTasks, contextRegistries), executor);
    }
}
