package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The levels keep track of their entities themselves before 1.17 */
@Mixin(ClientLevel.class)
public class MixinClientLevelEntities {
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void onJoin(int id, Entity entity, CallbackInfo ci) {
        // The own player only gets it afterwards. It would be known by an id that belongs to someone else.
        entity.setId(id);
        if (!CommonEvents.Hooks.entityJoin((ClientLevel) (Object) this, entity)) {
            ci.cancel();
        }
    }

    @Inject(method = "updateChunkPos", at = @At("HEAD"))
    private void beforeMove(Entity entity, CallbackInfo ci, @Share("previous") LocalLongRef previous) {
        previous.set(SectionPos.asLong(entity.xChunk, entity.yChunk, entity.zChunk));
    }

    @Inject(method = "updateChunkPos", at = @At("RETURN"))
    private void afterMove(Entity entity, CallbackInfo ci, @Share("previous") LocalLongRef previous) {
        long current = SectionPos.asLong(entity.xChunk, entity.yChunk, entity.zChunk);
        if (previous.get() != current) {
            CommonEvents.Hooks.entityChangedSection(entity, previous.get(), current);
        }
    }
}
