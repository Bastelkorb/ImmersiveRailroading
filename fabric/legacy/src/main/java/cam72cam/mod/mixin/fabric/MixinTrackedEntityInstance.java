package cam72cam.mod.mixin.fabric;

import cam72cam.mod.platform.SpawnDataEntity;
import cam72cam.mod.platform.SpawnEntityPacket;
import net.minecraft.entity.Entity;
import net.minecraft.network.Packet;
import net.minecraft.entity.TrackedEntityInstance;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Our entities need more data when they are created on the client */
@Mixin(TrackedEntityInstance.class)
public class MixinTrackedEntityInstance {
    @Shadow
    @Final
    private Entity trackedEntity;

    @Inject(method = "method_2182", at = @At("HEAD"), cancellable = true)
    private void createPacket(CallbackInfoReturnable<Packet<?>> cir) {
        if (this.trackedEntity instanceof SpawnDataEntity) {
            cir.setReturnValue(new SpawnEntityPacket(this.trackedEntity).toPacket());
        }
    }
}
