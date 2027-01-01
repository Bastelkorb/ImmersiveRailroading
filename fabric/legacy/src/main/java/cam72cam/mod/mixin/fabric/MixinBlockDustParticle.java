package cam72cam.mod.mixin.fabric;

import cam72cam.mod.block.BlockType;
import net.minecraft.block.BlockState;
import net.minecraft.client.particle.BlockDustParticle;
import net.minecraft.util.math.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The color of our blocks is the one of the grass in them (rail beds), the particles are metal or stone */
@Mixin(BlockDustParticle.class)
public class MixinBlockDustParticle {
    @Shadow
    @Final
    private BlockState state;

    @Inject(method = "method_12261", at = @At("HEAD"), cancellable = true)
    private void untinted(BlockPos pos, CallbackInfo ci) {
        if (state.getBlock() instanceof BlockType.BlockInternal) {
            ci.cancel();
        }
    }
}
