package cam72cam.mod.mixin.fabric;

import cam72cam.mod.platform.SpawnDataEntity;
import cam72cam.mod.platform.SpawnDataPayload;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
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

    /** Directly after the add entity packet, which is the first one */
    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "sendPairingData", at = @At(value = "INVOKE", target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V", ordinal = 0, shift = At.Shift.AFTER, remap = false))
    private void sendSpawnData(ServerPlayer player, Consumer<Packet<ClientGamePacketListener>> consumer, CallbackInfo ci) {
        if (entity instanceof SpawnDataEntity spawned) {
            consumer.accept((Packet) ServerPlayNetworking.createS2CPacket(new SpawnDataPayload(entity.getId(), spawned.writeSpawnData())));
        }
    }
}
