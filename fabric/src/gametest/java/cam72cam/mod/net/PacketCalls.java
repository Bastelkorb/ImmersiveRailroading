package cam72cam.mod.net;

import cam72cam.mod.serialization.TagCompound;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

import java.util.function.Consumer;

/** Lets the server receive packets as if the client of a player had sent them */
public class PacketCalls {
    public static void receive(Packet packet, ServerPlayer player) {
        receive(packet, player, data -> {});
    }

    /** @param change What a modified client writes into the packet */
    public static void receive(Packet packet, ServerPlayer player, Consumer<TagCompound> change) {
        Packet.Message sent = new Packet.Message(packet);
        CompoundTag data = Packet.Message.write(sent).copy();
        change.accept(new TagCompound(data));
        Packet.receive(new Packet.Message(data, Packet.Message.unpackRawBytes(sent)), player);
    }
}
