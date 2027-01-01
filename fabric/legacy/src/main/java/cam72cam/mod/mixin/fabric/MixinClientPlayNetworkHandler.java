package cam72cam.mod.mixin.fabric;

import cam72cam.mod.block.tile.TileEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The game only accepts updates for its own block entities */
@Mixin(ClientPlayNetworkHandler.class)
public class MixinClientPlayNetworkHandler {
    @Inject(method = "onBlockEntityUpdate", at = @At("TAIL"))
    private void update(BlockEntityUpdateS2CPacket packet, CallbackInfo ci) {
        net.minecraft.client.world.ClientWorld world = MinecraftClient.getInstance().world;
        BlockEntity entity = world != null && world.blockExists(packet.getPos()) ? world.getBlockEntity(packet.getPos()) : null;
        if (entity instanceof TileEntity) {
            ((TileEntity) entity).handleUpdateTag(packet.getNbt());
        }
    }
}
