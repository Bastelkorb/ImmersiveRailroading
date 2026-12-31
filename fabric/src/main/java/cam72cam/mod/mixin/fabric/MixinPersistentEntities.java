package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PersistentEntitySectionManager.class)
public class MixinPersistentEntities {
    @Inject(method = "addEntity(Lnet/minecraft/world/level/entity/EntityAccess;Z)Z", at = @At("HEAD"), cancellable = true)
    private void onJoin(EntityAccess access, boolean existing, CallbackInfoReturnable<Boolean> ci) {
        if (access instanceof Entity entity && !CommonEvents.Hooks.entityJoin(entity.level(), entity)) {
            ci.setReturnValue(false);
        }
    }
}
