package cam72cam.mod.net;

import net.legacyfabric.fabric.api.client.networking.v1.ClientPlayNetworking;

/** Client side of {@link Packet} */
class ClientPackets {
    static void registerReceiver() {
        ClientPlayNetworking.registerGlobalReceiver(Packet.CHANNEL, (client, handler, buffer, responseSender) -> {
            Packet.Message message = new Packet.Message(buffer);
            client.submit(() -> {
                if (client.player != null) {
                    Packet.receive(message, PacketDirection.ServerToClient, client.player);
                }
            });
        });
    }

    static void send(Packet.Message message) {
        ClientPlayNetworking.send(Packet.CHANNEL, message.encode());
    }
}
