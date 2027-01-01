package cam72cam.mod.mixin.fabric;

import cam72cam.mod.world.ChunkManager;
import net.minecraft.world.chunk.ServerChunkProvider;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.chunk.Chunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the chunks loaded that trains are in */
@Mixin(ServerChunkProvider.class)
public class MixinServerChunkProvider {
    @Shadow
    @Final
    private ServerWorld world;

    @Inject(method = "unload(Lnet/minecraft/world/chunk/Chunk;)V", at = @At("HEAD"), cancellable = true)
    private void unload(Chunk chunk, CallbackInfo ci) {
        if (ChunkManager.isForced(this.world, chunk.chunkX, chunk.chunkZ)) {
            ci.cancel();
        }
    }
}
