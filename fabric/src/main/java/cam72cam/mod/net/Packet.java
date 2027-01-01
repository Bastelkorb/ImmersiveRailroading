package cam72cam.mod.net;

import cam72cam.mod.platform.Platform;
//? if >=1.20.5
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import cam72cam.mod.ModCore;
import cam72cam.mod.ModEvent;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.Player;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.serialization.SerializationException;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.serialization.TagSerializer;
import cam72cam.mod.world.World;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
//? if >=1.20.5
import net.minecraft.network.codec.ByteBufCodecs;
//? if >=1.20.5
import net.minecraft.network.codec.StreamCodec;
//? if >=1.20.5
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Packet abstraction and registration
 * @see TagSerializer
 */
public abstract class Packet {
    public static final String VERSION = "1.0";
    // Packet id -> Packet Constructor
    private static final Map<String, PacketDefinition> definitions = new HashMap<>();

    // Received packet data
    private TagCompound data = new TagCompound();
    // Received extra binary data, aiming at bypassing nbt size limits
    protected byte[] raw;

    protected final String id = this.getClass().getName();

    /** Who received this packet (client) or sent it (server) */
    private Player player;
    private World world;

    /** Entrypoint of registering a packet (Do in {@link ModEvent#CONSTRUCT} phase) */
    public static void register(Supplier<? extends Packet> sup, PacketDirection dir) {
        Packet packet = sup.get();
        if (definitions.containsKey(packet.id)) {
            //Already registered, goodbye
            return;
        }
        definitions.put(packet.id, new PacketDefinition(packet.id, sup, dir));
        ResourceLocation name = ResourceLocation.fromNamespaceAndPath(ModCore.MODID, sup.get().getClass().getName().toLowerCase(Locale.ROOT).replace("$", "."));
        //? if >=1.20.5 {
        CustomPacketPayload.Type<Message> type = new CustomPacketPayload.Type<>(name);
        if (dir.canSendToClient()) {
            PayloadTypeRegistry.playS2C().register(type, Message.codec);
            if (Platform.isClient()) {
                ClientPackets.registerReceiver(type);
            }
        }
        if (dir.canSendToServer()) {
            PayloadTypeRegistry.playC2S().register(type, Message.codec);
            ServerPlayNetworking.registerGlobalReceiver(type, (msg, context) -> receive(msg, context.player()));
        }
        //?} else {
        /*if (dir.canSendToClient() && Platform.isClient()) {
            ClientPackets.registerReceiver(name);
        }
        if (dir.canSendToServer()) {
            ServerPlayNetworking.registerGlobalReceiver(name, (server, player, handler, buffer, responseSender) -> {
                Message message = new Message(buffer);
                server.execute(() -> receive(message, player));
            });
        }
        *///?}
    }

    /** Called on the main thread of the receiving side */
    static void receive(Message msg, net.minecraft.world.entity.player.Player receiver) {
        Packet newPacket = copyFreshPacket(msg);
        World world = World.get(receiver.level());
        try {
            TagSerializer.deserialize(msg.packet.data, newPacket, world);
        } catch (SerializationException | RuntimeException e) {
            // Whatever the other side has sent, it must not stop the game
            ModCore.catching(e);
            return;
        }
        // Never trust a client which tells who it is
        newPacket.world = world;
        newPacket.player = world.getEntity(receiver) instanceof Player known ? known : new Player(receiver);
        newPacket.handle();
    }

    //The identical packet object is used for networking in singleplayer
    //Good optimization but bad for UMC
    //Create a new copy to avoid modifying original packet object
    private static Packet copyFreshPacket(Message msg) {
        Packet newPacket;
        try {
            Constructor<? extends Packet> constructor =
                    msg.packet.getClass().getDeclaredConstructor();
            constructor.setAccessible(true);
            newPacket = constructor.newInstance();
            newPacket.raw = msg.packet.raw;
        } catch (InstantiationException | IllegalAccessException |
                 InvocationTargetException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
        return newPacket;
    }

    /** Called after deserialization */
    protected abstract void handle();

    /** Only valid during handle */
    protected final World getWorld() {
        return world;
    }

    /** Only valid during handle */
    protected final Player getPlayer() {
        return player;
    }

    /** Send from server to all players around this pos */
    public void sendToAllAround(World world, Vec3d pos, double distance) {
        if(!definitions.get(this.id).direction.canSendToClient()) {
            throw new IllegalStateException(String.format("Can't send C2S only packet %s to client side!", this.id));
        }
        Message message = new Message(this);
        for (ServerPlayer player : PlayerLookup.around((ServerLevel) world.internal, pos.internal(), distance)) {
            message.send(player);
        }
    }

    /** Send from server to any player who is within viewing (entity tracker update) distance of the entity */
    public void sendToObserving(Entity entity) {
        if(!definitions.get(this.id).direction.canSendToClient()) {
            throw new IllegalStateException(String.format("Can't send C2S only packet %s to client side!", this.id));
        }
        int syncDist = entity.internal.getType().clientTrackingRange();
        this.sendToAllAround(entity.getWorld(), entity.getPosition(), syncDist);
    }

    /** Send from client to server */
    public void sendToServer() {
        if(!definitions.get(this.id).direction.canSendToServer()) {
            throw new IllegalStateException(String.format("Can't send S2C only packet %s to server side!", this.id));
        }
        ClientPackets.send(new Message(this));
    }

    /** Broadcast to all players from server */
    public void sendToAll() {
        if(!definitions.get(this.id).direction.canSendToClient()) {
            throw new IllegalStateException(String.format("Can't send C2S only packet %s to client side!", this.id));
        }
        MinecraftServer server = Platform.currentServer();
        if (server == null) {
            return;
        }
        Message message = new Message(this);
        for (ServerPlayer player : PlayerLookup.all(server)) {
            message.send(player);
        }
    }

    /** Send from server to player */
    public void sendToPlayer(Player player) {
        if(!definitions.get(this.id).direction.canSendToClient()) {
            throw new IllegalStateException(String.format("Can't send C2S only packet %s to client side!", this.id));
        }
        new Message(this).send((ServerPlayer) player.internal);
    }

    private static class PacketDefinition {
        final String id;
        final Supplier<? extends Packet> supplier;
        final PacketDirection direction;

        public PacketDefinition(String id, Supplier<? extends Packet> supplier, PacketDirection direction) {
            this.id = id;
            this.supplier = supplier;
            this.direction = direction;
        }
    }

    /** Payload construct.  Do not use directly */
    public static class Message /*? if >=1.20.5 {*/implements CustomPacketPayload/*?}*/ {
        Packet packet;
        ResourceLocation location;
        //? if >=1.20.5 {
        CustomPacketPayload.Type<Message> type;

        public static StreamCodec<FriendlyByteBuf, Message> codec = StreamCodec.composite(
                ByteBufCodecs.COMPOUND_TAG, Message::write,
                ByteBufCodecs.BYTE_ARRAY, Message::unpackRawBytes,
                Message::new
        );
        //?} else {
        /*Message(FriendlyByteBuf buffer) {
            this(buffer.readNbt(), buffer.readByteArray());
        }

        FriendlyByteBuf encode() {
            FriendlyByteBuf buffer = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            buffer.writeNbt(write(this));
            buffer.writeByteArray(unpackRawBytes(this));
            return buffer;
        }
        *///?}

        public Message(Packet pkt) {
            this.packet = pkt;
            initLocation();

            //Set up data in advance for single player
            packet.data.setString("cam72cam.mod.pktid", packet.id);
            try {
                TagSerializer.serialize(packet.data, packet);
            } catch (SerializationException e) {
                ModCore.catching(e);
            }
        }

        public Message(CompoundTag buff, byte[] bytes) {
            fromTag(buff);
            this.packet.raw = bytes;
            initLocation();
        }

        void send(ServerPlayer player) {
            ServerPlayNetworking.send(player, /*? if >=1.20.5 {*/this/*?} else {*//*location, encode()*//*?}*/);
        }

        private void initLocation() {
            this.location = ResourceLocation.fromNamespaceAndPath(ModCore.MODID, packet.getClass().getName().toLowerCase(Locale.ROOT).replace("$", "."));
            //? if >=1.20.5 {
            this.type = new Type<>(location);
            //?}
        }

        public void fromTag(CompoundTag buf) {
            TagCompound data = new TagCompound(buf);
            String cls = data.getString("cam72cam.mod.pktid");
            packet = definitions.get(cls).supplier.get();
            packet.data = data;
        }

        public static CompoundTag write(Message message) {
            return message.packet.data.internal;
        }

        public static byte[] unpackRawBytes(Message message) {
            if (message.packet.raw != null) {
                return message.packet.raw;
            }
            return new byte[0];
        }

        //? if >=1.20.5 {
        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return type;
        }
        //?}
    }
}
