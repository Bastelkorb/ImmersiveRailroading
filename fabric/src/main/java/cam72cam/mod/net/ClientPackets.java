package cam72cam.mod.net;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The part of {@link Packet} that must not be loaded by a dedicated server */
@Environment(EnvType.CLIENT)
final class ClientPackets {
    private ClientPackets() {
    }

    static void registerReceiver(CustomPacketPayload.Type<Packet.Message> type) {
        ClientPlayNetworking.registerGlobalReceiver(type, (msg, context) -> Packet.receive(msg, context.player()));
    }

    static void send(Packet.Message message) {
        ClientPlayNetworking.send(message);
    }
}
