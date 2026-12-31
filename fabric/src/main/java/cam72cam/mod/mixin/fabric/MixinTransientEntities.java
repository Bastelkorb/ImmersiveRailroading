package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.TransientEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TransientEntitySectionManager.class)
public class MixinTransientEntities {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void onJoin(EntityAccess access, CallbackInfo ci) {
        if (access instanceof Entity entity && !CommonEvents.Hooks.entityJoin(entity.level(), entity)) {
            ci.cancel();
        }
    }
}
