package cam72cam.mod.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;

import java.nio.file.Path;

/** Access to the mod loader. Everything that UMC needs to know about Fabric Loader goes through here. */
public final class Platform {
    private static volatile MinecraftServer server;

    private Platform() {
    }

    /** Physical client (as opposed to a dedicated server) */
    public static boolean isClient() {
        return FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT;
    }

    /** Logical client: any thread of a physical client that is not the integrated server's main thread */
    public static boolean isLogicalClient() {
        MinecraftServer current = server;
        return isClient() && (current == null || !current.isSameThread());
    }

    public static Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static boolean isDevelopment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    public static boolean isModLoaded(String modID) {
        return FabricLoader.getInstance().isModLoaded(modID);
    }

    /** Currently running (integrated or dedicated) server or null */
    public static MinecraftServer currentServer() {
        return server;
    }

    static void setCurrentServer(MinecraftServer current) {
        server = current;
    }
}
