package cam72cam.mod.platform.client;

import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.platform.SpawnEntityPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.legacyfabric.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.legacyfabric.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.legacyfabric.fabric.api.client.rendering.v1.HudRenderCallback;

/** Client entrypoint, connects the client events of Legacy Fabric to UMC. Everything it has no event for is done by mixins. */
@Environment(EnvType.CLIENT)
public class UMCFabricClient implements ClientModInitializer {
    /** Called before anything is registered, unlike the entrypoint itself */
    public static void subscribeInternal() {
        ClientEvents.Hooks.subscribeInternal();
    }

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(client -> ClientEvents.Hooks.tick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientEvents.Hooks.tickPost());
        HudRenderCallback.EVENT.register((client, partialTicks) -> ClientEvents.Hooks.overlay(partialTicks));

        ClientPlayNetworking.registerGlobalReceiver(SpawnEntityPacket.CHANNEL, (client, handler, buffer, sender) -> {
            SpawnEntityPacket packet = new SpawnEntityPacket(buffer);
            client.submit(() -> {
                if (client.world != null) {
                    client.world.addEntity(packet.id, packet.create(client.world));
                }
            });
        });
    }
}
