package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.world.ChunkManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.entity.Entity;
import net.minecraft.server.world.ServerWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Saves the data of the mods with the world, and keeps trains going without any player */
@Mixin(ServerWorld.class)
public class MixinServerWorld {
    @Inject(method = "save", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/chunk/ServerChunkProvider;saveAllChunks(Z)Z", shift = At.Shift.AFTER))
    private void save(CallbackInfo ci) {
        CommonEvents.Hooks.worldSave((ServerWorld) (Object) this);
    }

    @WrapOperation(method = "tickEntities", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z", ordinal = 0))
    private boolean isIdle(List<?> players, Operation<Boolean> original) {
        return original.call(players) && !ChunkManager.hasForced((ServerWorld) (Object) this);
    }

    /** The entities of a chunk which has been loaded */
    @WrapOperation(method = "method_8537", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ServerWorld;method_12781(Lnet/minecraft/entity/Entity;)Z"))
    private boolean entityJoin(ServerWorld world, Entity entity, Operation<Boolean> original) {
        return original.call(world, entity) && CommonEvents.Hooks.entityJoin(world, entity);
    }
}
