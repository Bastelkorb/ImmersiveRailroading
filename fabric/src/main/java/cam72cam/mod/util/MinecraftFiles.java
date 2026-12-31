package cam72cam.mod.util;

import cam72cam.mod.platform.Platform;
//? if >=1.16
import net.minecraft.world.level.storage.LevelResource;
import cam72cam.mod.world.World;

import java.io.File;

public class MinecraftFiles {
    /** Get base game (.minecraft) directory */
    public static File getMinecraftDir() {
        return Platform.gameDir().toFile();
    }

    /** Get config directory */
    public static File getConfigDir() {
        return Platform.configDir().toFile();
    }

    /**
     * Get given world's save folder
     * @return Null on Client, the world's folder on server
     */
    public static File getSaveDir(World world) {
        if (world.internal.getServer() != null) {
            return /*? if >=1.16 {*/world.internal.getServer().getWorldPath(LevelResource.ROOT).toFile()/*?} else {*//*((net.minecraft.server.level.ServerLevel) world.internal).getLevelStorage().getFolder()*//*?}*/;
        }
        return null;
    }
}
