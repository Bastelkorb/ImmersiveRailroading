package cam72cam.mod.net;

import cam72cam.mod.platform.Platform;
import io.netty.buffer.Unpooled;
import net.legacyfabric.fabric.api.networking.v1.PlayerLookup;
import net.legacyfabric.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.PacketByteBuf;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import cam72cam.mod.ModCore;
import cam72cam.mod.ModEvent;
import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.entity.Player;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.serialization.SerializationException;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.serialization.TagSerializer;
import cam72cam.mod.world.World;
import net.minecraft.entity.player.ServerPlayerEntity;

/**
 * Packet abstraction and registration
 * @see TagSerializer
 */
public abstract class Packet {
    /** All packets share this, names have to be short in this version */
    static final String CHANNEL = "umc:packet";

    // Packet id -> Packet Constructor
    private static final Map<String, PacketDefinition> definitions = new HashMap<>();

    static {
        ServerPlayNetworking.registerGlobalReceiver(CHANNEL, (server, player, handler, buffer, responseSender) -> {
            Message message = new Message(buffer);
            server.submit(() -> receive(message, PacketDirection.ClientToServer, player));
        });
        if (Platform.isClient()) {
            ClientPackets.registerReceiver();
        }
    }

    // Received packet data
    private TagCompound data;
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
    }

    /** Called on the main thread of the receiving side */
    static void receive(Message msg, PacketDirection direction, PlayerEntity receiver) {
        PacketDefinition definition = definitions.get(msg.packet.id);
        if (direction == PacketDirection.ClientToServer ? !definition.direction.canSendToServer() : !definition.direction.canSendToClient()) {
            ModCore.warn("Ignoring packet %s from the wrong side", msg.packet.id);
            return;
        }
        Packet packet = msg.packet;
        World world = World.get(receiver.world);
        try {
            TagSerializer.deserialize(packet.data, packet, world);
        } catch (SerializationException | RuntimeException e) {
            // Whatever the other side has sent, it must not stop the game
            ModCore.catching(e);
            return;
        }
        // Never trust a client which tells who it is
        packet.world = world;
        Entity known = world.getEntity(receiver);
        packet.player = known instanceof Player ? (Player) known : new Player(receiver);
        packet.handle();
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
        for (ServerPlayerEntity player : PlayerLookup.around((ServerWorld) world.internal, pos.internal(), distance)) {
            message.send(player);
        }
    }

    /** Send from server to any player who is within viewing (entity tracker update) distance of the entity */
    public void sendToObserving(Entity entity) {
        if(!definitions.get(this.id).direction.canSendToClient()) {
            throw new IllegalStateException(String.format("Can't send C2S only packet %s to client side!", this.id));
        }
        int syncDist = EntityRegistry.getTrackingRange(entity.internal);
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
        for (ServerPlayerEntity player : PlayerLookup.all(server)) {
            message.send(player);
        }
    }

	/** Send from server to player */
	public void sendToPlayer(Player player) {
        if(!definitions.get(this.id).direction.canSendToClient()) {
            throw new IllegalStateException(String.format("Can't send C2S only packet %s to client side!", this.id));
        }
        new Message(this).send((ServerPlayerEntity) player.internal);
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
    public static class Message {
        final Packet packet;
        private final NbtCompound data;

        public Message(Packet packet) {
            this.packet = packet;
            TagCompound data = new TagCompound();
            data.setString("cam72cam.mod.pktid", packet.id);
            try {
                TagSerializer.serialize(data, packet);
            } catch (SerializationException e) {
                ModCore.catching(e);
            }
            this.data = data.internal;
        }

        Message(PacketByteBuf buffer) {
            this.data = buffer.readNbtCompound();
            TagCompound data = new TagCompound(this.data);
            this.packet = definitions.get(data.getString("cam72cam.mod.pktid")).supplier.get();
            packet.data = data;
            packet.raw = buffer.readByteArray();
        }

        PacketByteBuf encode() {
            PacketByteBuf buffer = new PacketByteBuf(Unpooled.buffer());
            buffer.writeNbtCompound(data);
            buffer.writeByteArray(packet.raw != null ? packet.raw : new byte[0]);
            return buffer;
        }

        void send(ServerPlayerEntity player) {
            ServerPlayNetworking.send(player, CHANNEL, encode());
        }
    }
}
