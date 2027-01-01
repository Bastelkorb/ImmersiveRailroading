package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.CommonEvents;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.server.network.ServerPlayerInteractionManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Event for a player who breaks a block */
@Mixin(ServerPlayerInteractionManager.class)
public class MixinServerPlayerInteractionManager {
    @Shadow
    public World world;
    @Shadow
    public ServerPlayerEntity player;

    /** After the game has checked whether the player is allowed to */
    @Inject(method = "method_10766", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;syncWorldEvent(Lnet/minecraft/entity/player/PlayerEntity;ILnet/minecraft/util/math/BlockPos;I)V"), cancellable = true)
    private void breakBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (!CommonEvents.Hooks.blockBreak(this.world, pos, this.player)) {
            // The client has removed it already
            this.player.networkHandler.sendPacket(new BlockUpdateS2CPacket(this.world, pos));
            BlockEntity entity = this.world.getBlockEntity(pos);
            BlockEntityUpdateS2CPacket update = entity == null ? null : entity.getUpdatePacket();
            if (update != null) {
                this.player.networkHandler.sendPacket(update);
            }
            cir.setReturnValue(false);
        }
    }
}
