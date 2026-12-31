package cam72cam.mod.mixin.fabric;

import cam72cam.mod.platform.SpawnDataEntity;
import cam72cam.mod.platform.SpawnDataPayload;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
//? if >=1.20.2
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
    //? if >=1.20.2 {
    @Inject(method = "handleCustomPayload(Lnet/minecraft/network/protocol/common/custom/CustomPacketPayload;)V", at = @At("HEAD"), cancellable = true)
    private void readSpawnData(CustomPacketPayload payload, CallbackInfo ci) {
        if (payload instanceof SpawnDataPayload spawnData) {
            if (level.getEntity(spawnData.entityId()) instanceof SpawnDataEntity entity) {
                entity.readSpawnData(spawnData.data());
            }
            ci.cancel();
        }
    }
    //?} else {
    /*@Inject(method = "handleCustomPayload", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V", shift = At.Shift.AFTER), cancellable = true)
    private void readSpawnData(net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket packet, CallbackInfo ci) {
        if (packet.getIdentifier().equals(SpawnDataPayload.ID)) {
            SpawnDataPayload spawnData = new SpawnDataPayload(packet.getData());
            //? if >=1.19.4 {
            if (level.getEntity(spawnData.entityId()) instanceof SpawnDataEntity entity) {
                entity.readSpawnData(spawnData.data());
            }
            //?} else {
            /^spawnData$immersiverailroading.put(spawnData.entityId(), spawnData.data());
            ^///?}
            ci.cancel();
        }
    }
    *///?}

    //? if <1.19.4 {
    /*/^* Data of the entities that are about to be added, see MixinServerEntity ^/
    @org.spongepowered.asm.mixin.Unique
    private final java.util.Map<Integer, net.minecraft.nbt.CompoundTag> spawnData$immersiverailroading = new java.util.HashMap<>();

    //? if >=1.17 {
    @Inject(method = "handleAddEntity", at = @At("TAIL"))
    private void entityAdded(net.minecraft.network.protocol.game.ClientboundAddEntityPacket packet, CallbackInfo ci) {
        net.minecraft.nbt.CompoundTag data = spawnData$immersiverailroading.remove(packet.getId());
        if (data != null && level.getEntity(packet.getId()) instanceof SpawnDataEntity entity) {
            entity.readSpawnData(data);
        }
    }
    //?} else {
    /^/^¹ The game only creates its own types of entities here ¹^/
    @Inject(method = "handleAddEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V", shift = At.Shift.AFTER), cancellable = true)
    private void addEntity(net.minecraft.network.protocol.game.ClientboundAddEntityPacket packet, CallbackInfo ci) {
        net.minecraft.nbt.CompoundTag data = spawnData$immersiverailroading.remove(packet.getId());
        if (data == null) {
            return;
        }
        net.minecraft.world.entity.Entity entity = packet.getType().create(level);
        entity.setPacketCoordinates(packet.getX(), packet.getY(), packet.getZ());
        entity.moveTo(packet.getX(), packet.getY(), packet.getZ(), packet.getyRot() * 360 / 256f, packet.getxRot() * 360 / 256f);
        entity.setId(packet.getId());
        entity.setUUID(packet.getUUID());
        level.putNonPlayerEntity(packet.getId(), entity);
        ((SpawnDataEntity) entity).readSpawnData(data);
        ci.cancel();
    }
    ^///?}
    *///?}

    //? if <1.18 {
    /*/^* The game only knows its own types of block entities here ^/
    @Inject(method = "handleBlockEntityData", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V", shift = At.Shift.AFTER), cancellable = true)
    private void updateTile(net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket packet, CallbackInfo ci) {
        if (level.getBlockEntity(packet.getPos()) instanceof cam72cam.mod.block.tile.TileEntity tile) {
            tile.load(/^? if >=1.16 && <1.17 {^//^tile.getBlockState(), ^//^?}^/packet.getTag());
            ci.cancel();
        }
    }
    *///?}
}
