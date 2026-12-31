package cam72cam.mod.mixin.fabric;

import cam72cam.mod.block.BlockType;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Our blocks have the color of the grass for the grass in them (rail beds), minecraft would use it for all particles.
 * The particles are metal or stone, treat them like the ones of the grass block that are not tinted either.
 */
@Mixin(TerrainParticle.class)
public class MixinTerrainParticle {
    //? if >=1.17 {
    @ModifyExpressionValue(
            method = "<init>(Lnet/minecraft/client/multiplayer/ClientLevel;DDDDDDLnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean untinted(boolean isGrass, ClientLevel level, double x, double y, double z, double dx, double dy, double dz, BlockState state, BlockPos pos) {
        return isGrass || state.getBlock() instanceof BlockType.BlockInternal;
    }
    //?} else if <1.16 {
    /*@org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private BlockState blockState;

    @org.spongepowered.asm.mixin.injection.Inject(method = "multiplyColor", at = @At("HEAD"), cancellable = true)
    private void untinted(BlockPos pos, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (blockState.getBlock() instanceof BlockType.BlockInternal) {
            ci.cancel();
        }
    }
    *///?} else {
    /*@org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private BlockState blockState;

    // Both of them
    @ModifyExpressionValue(method = "init*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Lnet/minecraft/world/level/block/Block;)Z"))
    private boolean untinted(boolean isGrass) {
        return isGrass || blockState.getBlock() instanceof BlockType.BlockInternal;
    }
    *///?}
}
