package cam72cam.mod.mixin.fabric;

import cam72cam.mod.entity.SeatEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Passengers may also stand */
@Mixin(LivingEntityRenderer.class)
public class MixinLivingEntityRenderer {
    @WrapOperation(method = "render(Lnet/minecraft/entity/LivingEntity;DDDFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/LivingEntity;hasMount()Z", ordinal = 0))
    private boolean isSitting(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !(entity.getVehicle() instanceof SeatEntity && !((SeatEntity) entity.getVehicle()).shouldRiderSit());
    }
}
