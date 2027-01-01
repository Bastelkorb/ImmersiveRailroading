package cam72cam.mod.platform;

import net.minecraft.entity.EntityTracker;
import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.entity.SeatEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.Entity;
import net.minecraft.network.Packet;
import net.minecraft.network.packet.s2c.play.CustomPayloadS2CPacket;
import net.minecraft.util.PacketByteBuf;
import net.minecraft.world.World;

/** Creates one of our entities on the client, replaces the game's own packet for that */
public final class SpawnEntityPacket {
    public static final String CHANNEL = "umc:spawn";

    public final int id;
    private final boolean seat;
    private final java.util.UUID uuid;
    private final double x, y, z;
    private final float yaw, pitch, headYaw;
    private final net.minecraft.nbt.NbtCompound data;

    public SpawnEntityPacket(Entity entity) {
        this.id = entity.getEntityId();
        this.seat = entity instanceof SeatEntity;
        this.uuid = entity.getUuid();
        this.x = entity.x;
        this.y = entity.y;
        this.z = entity.z;
        this.yaw = entity.yaw;
        this.pitch = entity.pitch;
        this.headYaw = entity.getHeadRotation();
        this.data = ((SpawnDataEntity) entity).writeSpawnData();
    }

    public SpawnEntityPacket(PacketByteBuf buffer) {
        this.id = buffer.readVarInt();
        this.seat = buffer.readBoolean();
        this.uuid = buffer.readUuid();
        this.x = buffer.readDouble();
        this.y = buffer.readDouble();
        this.z = buffer.readDouble();
        this.yaw = buffer.readFloat();
        this.pitch = buffer.readFloat();
        this.headYaw = buffer.readFloat();
        this.data = buffer.readNbtCompound();
    }

    public Packet<?> toPacket() {
        PacketByteBuf buffer = new PacketByteBuf(Unpooled.buffer());
        buffer.writeVarInt(id);
        buffer.writeBoolean(seat);
        buffer.writeUuid(uuid);
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeFloat(yaw);
        buffer.writeFloat(pitch);
        buffer.writeFloat(headYaw);
        buffer.writeNbtCompound(data);
        return new CustomPayloadS2CPacket(CHANNEL, buffer);
    }

    /** Client side, the entity still has to be added to the world */
    @Environment(EnvType.CLIENT)
    public Entity create(World world) {
        Entity entity = seat ? new SeatEntity(world) : new ModdedEntity(world);
        EntityTracker.method_12766(entity, x, y, z);
        entity.refreshPositionAndAngles(x, y, z, yaw, pitch);
        entity.setHeadYaw(headYaw);
        entity.setEntityId(id);
        entity.setUuid(uuid);
        ((SpawnDataEntity) entity).readSpawnData(data);
        return entity;
    }
}
