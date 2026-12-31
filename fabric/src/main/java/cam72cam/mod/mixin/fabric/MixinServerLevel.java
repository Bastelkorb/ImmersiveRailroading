package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric's own event for this does not exist in all Minecraft versions */
@Mixin(ServerLevel.class)
public class MixinServerLevel {
    @Inject(method = "save", at = @At("HEAD"))
    private void beforeSave(ProgressListener progress, boolean flush, boolean skip, CallbackInfo ci) {
        if (!skip) {
            CommonEvents.Hooks.worldSave((ServerLevel) (Object) this);
        }
    }
}
