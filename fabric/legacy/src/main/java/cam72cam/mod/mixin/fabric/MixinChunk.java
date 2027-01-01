package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import net.minecraft.entity.Entity;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Event for entities which move to another chunk */
@Mixin(Chunk.class)
public class MixinChunk {
    @Shadow
    @Final
    public int chunkX;
    @Shadow
    @Final
    public int chunkZ;

    @Inject(method = "addEntity", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/Entity;updateNeeded:Z"))
    private void enter(Entity entity, CallbackInfo ci) {
        CommonEvents.Hooks.entityEnteringChunk(entity, this.chunkX, this.chunkZ);
    }
}
