package cam72cam.mod.mixin.fabric;

import cam72cam.mod.platform.SpawnDataEntity;
import cam72cam.mod.platform.SpawnDataPayload;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public class MixinClientPacketListener {
    @Shadow
    private ClientLevel level;

    /**
     * The receivers of the Fabric API run after all packets that are already waiting.
     * Those may tick or remove the entity, which has to be complete by then.
     */
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", at = @At("HEAD"), cancellable = true)
    private void readSpawnData(CustomPacketPayload payload, CallbackInfo ci) {
        if (payload instanceof SpawnDataPayload spawnData) {
            if (level.getEntity(spawnData.entityId()) instanceof SpawnDataEntity entity) {
                entity.readSpawnData(spawnData.data());
            }
            ci.cancel();
        }
    }
}
