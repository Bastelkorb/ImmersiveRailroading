package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Event for a new world of the client */
@Mixin(ClientWorld.class)
public class MixinClientWorld {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void load(CallbackInfo ci) {
        CommonEvents.Hooks.worldLoad((ClientWorld) (Object) this);
    }
}
