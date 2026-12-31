package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntityAccess;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.level.entity.PersistentEntitySectionManager$Callback")
public class MixinPersistentEntitiesCallback {
    @Shadow
    @Final
    private EntityAccess entity;

    @Shadow
    private long currentSectionKey;

    @Inject(method = "onMove", at = @At("HEAD"))
    private void beforeMove(CallbackInfo ci, @Share("previous") LocalLongRef previous) {
        previous.set(currentSectionKey);
    }

    @Inject(method = "onMove", at = @At("TAIL"))
    private void afterMove(CallbackInfo ci, @Share("previous") LocalLongRef previous) {
        if (previous.get() != currentSectionKey && entity instanceof Entity moved) {
            CommonEvents.Hooks.entityChangedSection(moved, previous.get(), currentSectionKey);
        }
    }
}
