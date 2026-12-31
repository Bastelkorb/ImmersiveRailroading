package cam72cam.mod.platform;

import cam72cam.immersiverailroading.ImmersiveRailroading;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.platform.client.UMCFabricClient;
import cam72cam.mod.text.Command;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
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
    }

    private static void registerEvents() {
        ServerLifecycleEvents.SERVER_STARTING.register(Platform::setCurrentServer);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ModCore.serverStarted());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Platform.setCurrentServer(null));
        ServerLifecycleEvents.BEFORE_SAVE.register((server, flush, force) -> server.getAllLevels().forEach(CommonEvents.Hooks::worldSave));

        ServerWorldEvents.LOAD.register((server, level) -> CommonEvents.Hooks.worldLoad(level));
        ServerWorldEvents.UNLOAD.register((server, level) -> CommonEvents.Hooks.worldUnload(level));
        ServerTickEvents.START_WORLD_TICK.register(CommonEvents.Hooks::worldTick);
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> CommonEvents.Hooks.chunkLoad(chunk));

        PlayerBlockBreakEvents.BEFORE.register((level, player, pos, state, blockEntity) -> CommonEvents.Hooks.blockBreak(level, pos, player));
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> Command.registration(dispatcher));
    }
}
