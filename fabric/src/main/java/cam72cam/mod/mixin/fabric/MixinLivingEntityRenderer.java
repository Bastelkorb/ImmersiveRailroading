package cam72cam.mod.mixin.fabric;

import cam72cam.mod.entity.SeatEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntityRenderer.class)
public class MixinLivingEntityRenderer {
    /** Some of the passengers stand */
    @ModifyExpressionValue(
            //? if >=1.15 {
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0)
            //?} else {
            /*method = "render(Lnet/minecraft/world/entity/LivingEntity;DDDFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z")
            *///?}
    )
    private boolean shouldSit(boolean original, @Local(argsOnly = true) LivingEntity entity) {
        return original && !(entity.getVehicle() instanceof SeatEntity seat && !seat.shouldRiderSit());
    }
}
