package cam72cam.mod.platform;

import cam72cam.mod.ModCore;
import net.fabricmc.api.DedicatedServerModInitializer;

/** Dedicated server entrypoint, there are no resource packs to wait for */
public class UMCFabricServer implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        ModCore.initialize();
        ModCore.finish();
    }
}
