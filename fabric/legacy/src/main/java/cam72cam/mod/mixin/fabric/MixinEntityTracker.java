package cam72cam.mod.mixin.fabric;

import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.platform.SpawnDataEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game only tells clients about entities it knows */
@Mixin(EntityTracker.class)
public abstract class MixinEntityTracker {
    @Shadow
    public abstract void startTracking(Entity entity, int distance, int interval, boolean velocity);

    @Inject(method = "startTracking(Lnet/minecraft/entity/Entity;)V", at = @At("HEAD"), cancellable = true)
    private void track(Entity entity, CallbackInfo ci) {
        if (entity instanceof SpawnDataEntity) {
            this.startTracking(entity, EntityRegistry.getTrackingRange(entity), 20, false);
            ci.cancel();
        }
    }
}
