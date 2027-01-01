package cam72cam.mod.platform;

import cam72cam.immersiverailroading.ImmersiveRailroading;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.platform.client.UMCFabricClient;
import cam72cam.mod.text.Command;
import net.fabricmc.api.ModInitializer;
//? if >=1.19 {
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
//?} else {
/*import net.fabricmc.fabric.api.command.v1.CommandRegistrationCallback;
*///?}
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;

/** Common entrypoint, connects Fabric's events to UMC */
public class UMCFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SpawnDataPayload.register();

        CommonEvents.Hooks.subscribeInternal();
        if (Platform.isClient()) {
            UMCFabricClient.subscribeInternal();
        }

        // Fires the CONSTRUCT phase, in which everything subscribes to the registry events
        new ModCore();
        ModCore.register(new ImmersiveRailroading());

        CommonEvents.Hooks.registerContent();
        registerEvents();
        //? if >=1.21.11
        /*cam72cam.mod.world.ChunkManager.register();*/
        //? if <1.17 {
        /*cam72cam.mod.platform.transfer.EnergyHandlerStorage.register();
        *///?}
    }

    private static void registerEvents() {
        ServerLifecycleEvents.SERVER_STARTING.register(Platform::setCurrentServer);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ModCore.serverStarted());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Platform.setCurrentServer(null));

        ServerWorldEvents.LOAD.register((server, level) -> CommonEvents.Hooks.worldLoad(level));
        ServerWorldEvents.UNLOAD.register((server, level) -> CommonEvents.Hooks.worldUnload(level));
        ServerTickEvents.START_WORLD_TICK.register(CommonEvents.Hooks::worldTick);
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk/*? if >=26.1 {*//*, generated*//*?}*/) -> CommonEvents.Hooks.chunkLoad(chunk));

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> CommonEvents.Hooks.blockBreak(level, pos, player));
        CommandRegistrationCallback.EVENT.register((dispatcher, /*? if >=1.19 {*/context, /*?}*/selection) -> Command.registration(dispatcher));
    }
}
