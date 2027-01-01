package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.world.ChunkManager;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Event for new entities, and lets them move in chunks that are only kept loaded for them */
@Mixin(World.class)
public class MixinWorld {
    @Inject(method = "spawnEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getChunk(II)Lnet/minecraft/world/chunk/Chunk;"), cancellable = true)
    private void entityJoin(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (!CommonEvents.Hooks.entityJoin((World) (Object) this, entity)) {
            cir.setReturnValue(false);
        }
    }

    /** The chunks around it do not have to be loaded then */
    @WrapOperation(method = "checkChunk(Lnet/minecraft/entity/Entity;Z)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;isRegionLoaded(IIIIIIZ)Z"))
    private boolean isForced(World world, int minX, int minY, int minZ, int maxX, int maxY, int maxZ, boolean empty, Operation<Boolean> original,
                             Entity entity, boolean tick) {
        return original.call(world, minX, minY, minZ, maxX, maxY, maxZ, empty)
                || !world.isClient && ChunkManager.isForced(world, MathHelper.floor(entity.x) >> 4, MathHelper.floor(entity.z) >> 4);
    }
}
