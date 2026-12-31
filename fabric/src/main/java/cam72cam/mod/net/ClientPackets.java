package cam72cam.mod.net;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//? if >=1.20.5
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** The part of {@link Packet} that must not be loaded by a dedicated server */
@Environment(EnvType.CLIENT)
final class ClientPackets {
    private ClientPackets() {
    }

    //? if >=1.20.5 {
    static void registerReceiver(CustomPacketPayload.Type<Packet.Message> type) {
        ClientPlayNetworking.registerGlobalReceiver(type, (msg, context) -> Packet.receive(msg, context.player()));
    }
    //?} else {
    /*static void registerReceiver(net.minecraft.resources.ResourceLocation name) {
        ClientPlayNetworking.registerGlobalReceiver(name, (client, handler, buffer, responseSender) -> {
            Packet.Message message = new Packet.Message(buffer);
            client.execute(() -> {
                if (client.player != null) {
                    Packet.receive(message, client.player);
                }
            });
        });
    }
    *///?}

    static void send(Packet.Message message) {
        ClientPlayNetworking.send(/*? if >=1.20.5 {*/message/*?} else {*//*message.location, message.encode()*//*?}*/);
    }
}
