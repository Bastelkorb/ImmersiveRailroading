package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalLongRef;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The levels keep track of their entities themselves before 1.17 */
@Mixin(ServerLevel.class)
public class MixinServerLevelEntities {
    @Inject(method = {"addEntity", "loadFromChunk"}, at = @At("HEAD"), cancellable = true)
    private void onJoin(Entity entity, CallbackInfoReturnable<Boolean> ci) {
        if (!CommonEvents.Hooks.entityJoin((ServerLevel) (Object) this, entity)) {
            ci.setReturnValue(false);
        }
    }

    @Inject(method = "addPlayer", at = @At("HEAD"))
    private void onPlayerJoin(ServerPlayer player, CallbackInfo ci) {
        CommonEvents.Hooks.entityJoin((ServerLevel) (Object) this, player);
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
