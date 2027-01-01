package cam72cam.mod.net;

import cam72cam.mod.serialization.TagCompound;
import io.netty.buffer.Unpooled;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.PacketByteBuf;

import java.util.function.Consumer;

/** Lets the server receive packets as if the client of a player had sent them */
public class PacketCalls {
    public static void receive(Packet packet, ServerPlayerEntity player) {
        receive(packet, player, data -> {});
    }

    /** @param change What a modified client writes into the packet */
    public static void receive(Packet packet, ServerPlayerEntity player, Consumer<TagCompound> change) {
        PacketByteBuf sent = new Packet.Message(packet).encode();
        NbtCompound data = sent.readNbtCompound();
        change.accept(new TagCompound(data));
        PacketByteBuf changed = new PacketByteBuf(Unpooled.buffer());
        changed.writeNbtCompound(data);
        changed.writeByteArray(sent.readByteArray());
        Packet.receive(new Packet.Message(changed), PacketDirection.ClientToServer, player);
    }
}
