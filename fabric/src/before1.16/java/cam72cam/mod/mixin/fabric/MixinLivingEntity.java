package cam72cam.mod.mixin.fabric;

import cam72cam.mod.entity.SeatEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Our stock moves the passengers to the place where they get off, Minecraft must not look for another one */
@Mixin(LivingEntity.class)
public class MixinLivingEntity {
    @Inject(method = "findStandUpPosition", at = @At("HEAD"), cancellable = true)
    private void keepPosition(Entity vehicle, CallbackInfo ci) {
        if (vehicle instanceof SeatEntity) {
            ci.cancel();
        }
    }
}
