package cam72cam.mod.mixin.fabric;

import cam72cam.mod.platform.SpawnDataEntity;
import cam72cam.mod.platform.SpawnDataPayload;
import java.util.function.Consumer;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerEntity.class)
public class MixinServerEntity {
    @Shadow
    @Final
    private Entity entity;

    /**
     * Directly after the add entity packet, which is the first one.
     * Before 1.19.4 packets are not bundled and the client may tick in between, so the data has to be there in advance.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "sendPairingData", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V", ordinal = 0, /*? if >=1.19.4 {*/shift = At.Shift.AFTER, /*?}*/remap = false))
    private void sendSpawnData(/*? if >=1.20 {*/ServerPlayer player, /*?}*/Consumer<Packet<ClientGamePacketListener>> consumer, CallbackInfo ci) {
        if (entity instanceof SpawnDataEntity spawned) {
            consumer.accept((Packet) new SpawnDataPayload(entity.getId(), spawned.writeSpawnData()).toPacket());
        }
    }
}
