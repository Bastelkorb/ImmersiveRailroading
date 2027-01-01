package cam72cam.mod.platform;

import cam72cam.immersiverailroading.ImmersiveRailroading;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.platform.client.UMCFabricClient;
import net.fabricmc.api.ModInitializer;
import net.legacyfabric.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.legacyfabric.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.world.ServerWorld;

/** Common entrypoint, connects the events of Legacy Fabric to UMC */
public class UMCFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        CommonEvents.Hooks.subscribeInternal();
        if (Platform.isClient()) {
            UMCFabricClient.subscribeInternal();
        }

        // Fires the CONSTRUCT phase, in which everything subscribes to the registry events
        new ModCore();
        ModCore.register(new ImmersiveRailroading());

        CommonEvents.Hooks.registerContent();
        registerEvents();
    }

    private static void registerEvents() {
        ServerLifecycleEvents.SERVER_STARTING.register(Platform::setCurrentServer);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ModCore.serverStarted());

        // Loading, saving and breaking of blocks are done by mixins
        // ServerWorldEvents.UNLOAD comes each time that the worlds are saved
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            for (ServerWorld world : server.worlds) {
                if (world != null) {
                    CommonEvents.Hooks.worldUnload(world);
                }
            }
            Platform.setCurrentServer(null);
        });
        ServerTickEvents.START_WORLD_TICK.register(CommonEvents.Hooks::worldTick);
    }
}
