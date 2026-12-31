package cam72cam.mod.mixin.fabric;

import cam72cam.mod.entity.SeatEntity;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
//? if >=1.21.4 {
/*import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
*///?} else {
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
//?}
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(/*? if >=1.21.4 {*//*HumanoidMobRenderer*//*?} else {*/LivingEntityRenderer/*?}*/.class)
public class MixinLivingEntityRenderer {
    /** Some of the passengers stand */
    @ModifyExpressionValue(
            //? if >=1.21.4 {
            /*method = "extractHumanoidRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z")
            *///?} else if >=1.15 {
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0)
            //?} else {
            /*method = "render(Lnet/minecraft/world/entity/LivingEntity;DDDFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z")
            *///?}
    )
    private /*? if >=1.21.4 {*//*static *//*?}*/boolean shouldSit(boolean original, @Local(argsOnly = true) LivingEntity entity) {
        return original && !(entity.getVehicle() instanceof SeatEntity seat && !seat.shouldRiderSit());
    }
}
