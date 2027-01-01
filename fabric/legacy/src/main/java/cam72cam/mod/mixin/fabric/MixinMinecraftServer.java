package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Event for new worlds of the server, before any chunk of them is loaded */
@Mixin(MinecraftServer.class)
public class MixinMinecraftServer {
    @Shadow
    public ServerWorld[] worlds;

    @Inject(method = "prepareWorlds", at = @At("HEAD"))
    private void load(CallbackInfo ci) {
        for (ServerWorld world : this.worlds) {
            CommonEvents.Hooks.worldLoad(world);
        }
    }
}
