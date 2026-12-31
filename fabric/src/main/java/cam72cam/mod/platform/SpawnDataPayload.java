package cam72cam.mod.platform;

import cam72cam.mod.ModCore;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.resources.ResourceLocation;
//? if >=1.20.5 {
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
//?} else {
/*import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
*///?}
//? if >=1.20.2
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
//? if >=1.20.2 && <1.20.5
/*import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;*/

/** Carries {@link SpawnDataEntity#writeSpawnData()} to the client */
public record SpawnDataPayload(int entityId, CompoundTag data) /*? if >=1.20.2 {*/implements CustomPacketPayload/*?}*/ {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ModCore.MODID, "spawn_data");

    //? if >=1.20.5 {
    public static final Type<SpawnDataPayload> TYPE = new Type<>(ID);

    private static final StreamCodec<RegistryFriendlyByteBuf, SpawnDataPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SpawnDataPayload::entityId,
            ByteBufCodecs.TRUSTED_COMPOUND_TAG, SpawnDataPayload::data,
            SpawnDataPayload::new
    );

    @Override
    public Type<SpawnDataPayload> type() {
        return TYPE;
    }
    //?} else if >=1.20.2 {
    /*public SpawnDataPayload(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), (CompoundTag) buffer.readNbt(net.minecraft.nbt.NbtAccounter.unlimitedHeap()));
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeNbt(data);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }
    *///?} else {
    /*public SpawnDataPayload(FriendlyByteBuf buffer) {
        this(buffer.readVarInt(), /^? if >=1.16 {^/buffer.readNbt(net.minecraft.nbt.NbtAccounter.UNLIMITED)/^?} else {^//^unlimited(buffer)^//^?}^/);
    }
    *///?}
    //? if <1.16 {
    /*private static CompoundTag unlimited(FriendlyByteBuf buffer) {
        try {
            return net.minecraft.nbt.NbtIo.read(new java.io.DataInputStream(new io.netty.buffer.ByteBufInputStream(buffer)), net.minecraft.nbt.NbtAccounter.UNLIMITED);
        } catch (java.io.IOException e) {
            throw new io.netty.handler.codec.DecoderException(e);
        }
    }
    *///?}

    static void register() {
        //? if >=1.20.5 {
        PayloadTypeRegistry.playS2C().register(TYPE, CODEC);
        //?} else if >=1.20.2 {
        /*var known = new java.util.HashMap<>(ClientboundCustomPayloadPacket.KNOWN_TYPES);
        known.put(ID, SpawnDataPayload::new);
        ClientboundCustomPayloadPacket.KNOWN_TYPES = java.util.Map.copyOf(known);
        *///?}
    }

    public Packet<?> toPacket() {
        //? if >=1.20.5 {
        return ServerPlayNetworking.createS2CPacket(this);
        //?} else if >=1.20.2 {
        /*return new ClientboundCustomPayloadPacket(this);
        *///?} else {
        /*FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        buffer.writeVarInt(entityId);
        buffer.writeNbt(data);
        return ServerPlayNetworking.createS2CPacket(ID, buffer);
        *///?}
    }
}
