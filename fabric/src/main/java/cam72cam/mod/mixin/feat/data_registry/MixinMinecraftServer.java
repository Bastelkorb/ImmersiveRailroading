package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.event.platform.LoadDatapackEvent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.world.level.WorldDataConfiguration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Datapack loading callback
 */
@Mixin(MinecraftServer.class)
public class MixinMinecraftServer {
    @Inject(method = "configurePackRepository", at = @At("HEAD"))
    private static void callback(PackRepository repo, /*? if >=1.20.5 {*/WorldDataConfiguration config, boolean forceModData, boolean flags/*?} else {*//*net.minecraft.world.level.DataPackConfig config, boolean safeMode, net.minecraft.world.flag.FeatureFlagSet flags*//*?}*/, CallbackInfoReturnable<WorldDataConfiguration> cir) {
        BuiltinPack.loadServerResource(new LoadDatapackEvent(repo));
    }
}
