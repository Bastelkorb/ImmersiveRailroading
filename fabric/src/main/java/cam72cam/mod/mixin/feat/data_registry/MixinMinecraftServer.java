package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.event.platform.LoadDatapackEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
//? if >=1.19.3 {
import net.minecraft.world.level.WorldDataConfiguration;
//?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Datapack loading callback
 */
@Mixin(MinecraftServer.class)
public class MixinMinecraftServer {
    //? if >=1.16 {
    @Inject(method = "configurePackRepository", at = @At("HEAD"))
    private static void callback(PackRepository repo, /*? if >=1.20.5 {*/WorldDataConfiguration config, boolean forceModData, boolean flags/*?} else if >=1.19.3 {*//*net.minecraft.world.level.DataPackConfig config, boolean safeMode, net.minecraft.world.flag.FeatureFlagSet flags*//*?} else {*//*net.minecraft.world.level.DataPackConfig config, boolean safeMode*//*?}*/, CallbackInfoReturnable</*? if >=1.19.3 {*/WorldDataConfiguration/*?} else {*//*net.minecraft.world.level.DataPackConfig*//*?}*/> cir) {
        BuiltinPack.loadServerResource(new LoadDatapackEvent(repo));
    }
    //?} else {
    /*@org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private PackRepository<net.minecraft.server.packs.repository.UnopenedPack> packRepository;

    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.world.item.crafting.RecipeManager recipes;

    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.tags.TagManager tags;

    @Inject(method = "loadDataPacks", at = @At("HEAD"))
    private void onLoadDataPacks(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        // See MixinReloadableServerResources for newer versions
        ((cam72cam.mod.mixin.accessor.ARecipeManager) recipes).umc$setTagManager(tags);
        BuiltinPack.loadServerResource(new LoadDatapackEvent(packRepository));
    }
    *///?}
}
