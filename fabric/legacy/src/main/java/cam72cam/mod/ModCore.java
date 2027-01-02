package cam72cam.mod;

import cam72cam.mod.config.ConfigFile;
import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.entity.RiderMovement;
import cam72cam.mod.entity.sync.EntitySync;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.gui.GuiRegistry;
import cam72cam.mod.input.Mouse;
import cam72cam.mod.net.Packet;
import cam72cam.mod.net.PacketDirection;
import cam72cam.mod.platform.Platform;
import cam72cam.mod.render.BlockRender;
import cam72cam.mod.render.Light;
import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.text.Command;
import cam72cam.mod.util.MinecraftFiles;
import cam72cam.mod.util.ModCoreCommand;
import cam72cam.mod.world.ChunkManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ReloadableResourceManagerImpl;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.SystemUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.lwjgl.opengl.GL11;

import java.io.File;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/** UMC Mod, do not touch... */
public class ModCore {
    public static final String MODID = "universalmodcore";
    public static final String NAME = "UniversalModCore";
    public static final String VERSION = "1.4.0";
    public static ModCore instance;

    private static final List<Mod> mods = new ArrayList<>();
    private final Logger logger;

    /** Register a mod, must happen before UMC is loaded! */
    public static void register(Mod ctr) {
        mods.add(ctr);
        proxy.event(ModEvent.CONSTRUCT, ctr);
    }

    /** Created by the platform entrypoint, before any other mod is registered */
    public ModCore() {
        instance = this;
        logger = LogManager.getLogger(NAME);
        info("Welcome to UniversalModCore!");
        ModCore.register(new Internal());
    }

    /** The resource manager and OpenGL are available from now on, but nothing has been loaded yet (client only) */
    public static void setupResources() {
        proxy.setup();
    }

    /** INIT Phase */
    public static void initialize() {
        proxy.event(ModEvent.INITIALIZE);
        // The recipe book is created between this and the next phase
        CommonEvents.Hooks.registerRecipes();
    }

    private static boolean loaded = false;

    /** SETUP and FINALIZE Phase */
    public static void finish() {
        proxy.event(ModEvent.SETUP);
        proxy.event(ModEvent.FINALIZE);

        for (Mod mod : mods) {
            File modDir = cacheFile(new Identifier(mod.modID(), "foo")).getParentFile();
            File[] files = modDir.listFiles();
            if (files != null) {
                for (File file : files) {
                    if (!usedCacheFiles.contains(file)) {
                        ModCore.warn("Removing file cache entry: %s", file);
                        FileUtils.deleteQuietly(file);
                    }
                }
            }
        }
        loaded = true;
    }

    /** Has every phase before START been completed? */
    public static boolean isLoaded() {
        return loaded;
    }

    /** START Phase */
    public static void serverStarted() {
        proxy.event(ModEvent.START);
    }

    /** Implement this to create a UMC mod */
    public static abstract class Mod {
        public abstract String modID();

        /** Called both server and client side with a given event */
        public abstract void commonEvent(ModEvent event);
        /** Called client side with a given event */
        public abstract void clientEvent(ModEvent event);
        /** Called server side with a given event */
        public abstract void serverEvent(ModEvent event);

        /** Get config file for filename */
        public final Path getConfig(String fname) {
            return Platform.configDir().resolve(fname);
        }

        /* Standard logging functions */

        public static void debug(String msg, Object...params) {
            ModCore.debug(msg, params);
        }
        public static void info(String msg, Object...params) {
            ModCore.info(msg, params);
        }
        public static void warn(String msg, Object...params) {
            ModCore.warn(msg, params);
        }
        public static void error(String msg, Object...params) {
            ModCore.error(msg, params);
        }
        public static void catching(Throwable ex) {
            ModCore.catching(ex);
        }
    }

    /** Returns -1 if server side */
    public int getGPUTextureSize() {
        return proxy.getGPUTextureSize();
    }

    public List<Mod> getLoadedMods() {
        return mods;
    }

    /** Ids of all mods that use this */
    public static List<String> modIDs() {
        List<String> ids = new ArrayList<>();
        mods.forEach(mod -> ids.add(mod.modID()));
        return ids;
    }

    private static Proxy proxy = Platform.isClient() ? new ClientProxy() : new ServerProxy();
    /** Fires off the events which exist on this side */
    public static class Proxy {
        public void event(ModEvent event) {
            mods.forEach(m -> event(event, m));
        }
        public void event(ModEvent event, Mod m) {
            m.commonEvent(event);
        }

        public void setup() {
        }

        public int getGPUTextureSize() {
            return -1;
        }
    }

    public static class ClientProxy extends Proxy {
        static int MaxTextureSize = -1;

        @Override
        public void setup() {
            MaxTextureSize = GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
            ModCore.info("Detected GL_MAX_TEXTURE_SIZE as: %s", MaxTextureSize);
            BuiltinPack.loadClientResources();
        }

        @Override
        public void event(ModEvent event, Mod m) {
            super.event(event, m);
            m.clientEvent(event);
        }

        @Override
        public int getGPUTextureSize() {
            return Math.min(GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE), 8196);
        }
    }

    public static class ServerProxy extends Proxy {
        public void event(ModEvent event, Mod m) {
            super.event(event, m);
            m.serverEvent(event);
        }
    }


    public static class Internal extends Mod {
        public int skipN = 1;

        @Override
        public String modID() {
            return "universalmodcoreinternal";
        }

        @Override
        public void commonEvent(ModEvent event) {
            switch (event) {
                case CONSTRUCT:
                    Packet.register(EntitySync.EntitySyncPacket::new, PacketDirection.ServerToClient);
                    Packet.register(ModdedEntity.PassengerPositionsPacket::new, PacketDirection.ServerToClient);
                    Packet.register(ModdedEntity.PassengerSeatPacket::new, PacketDirection.ServerToClient);
                    RiderMovement.register();
                    Packet.register(Mouse.MousePressPacket::new, PacketDirection.ClientToServer);
                    Command.register(new ModCoreCommand());
                    Light.register();
                    ConfigFile.sync(Config.class);
                    break;
                case INITIALIZE:
                    ChunkManager.setup();
                    break;
                case SETUP:
//                    World.MAX_ENTITY_RADIUS = Math.max(World.MAX_ENTITY_RADIUS, 32);

                    GuiRegistry.registration();
                    break;
                case FINALIZE:
                    break;
                case START:
                    Command.registration();
                    break;
            }
        }

        @Override
        public void clientEvent(ModEvent event) {
            switch (event) {
                case SETUP:
                    ClientEvents.Hooks.modelsCreated();
                    ((ReloadableResourceManagerImpl) MinecraftClient.getInstance().getResourceManager()).registerListener(resourceManager -> {
                        if (skipN > 0) {
                            skipN--;
                            return;
                        }
                        mods.forEach(mod -> mod.clientEvent(ModEvent.RELOAD));
                        BuiltinPack.reload();
                        ClientEvents.fireReload();
                    });
                    BlockRender.onPostColorSetup();
                    ClientEvents.fireReload();
                    break;
            }

        }

        @Override
        public void serverEvent(ModEvent event) {
        }
    }

    public static void debug(String msg, Object... params) {
        if (Config.DebugLogging) {
            if (instance == null || instance.logger == null) {
                System.out.println("DEBUG: " + String.format(msg, params));
                return;
            }

            instance.logger.info(String.format(msg, params));
        }
    }

    public static void info(String msg, Object... params) {
        if (instance == null || instance.logger == null) {
            System.out.println("INFO: " + String.format(msg, params));
            return;
        }

        instance.logger.info(String.format(msg, params));
    }

    public static void warn(String msg, Object... params) {
        if (instance == null || instance.logger == null) {
            System.out.println("WARN: " + String.format(msg, params));
            return;
        }

        instance.logger.warn(String.format(msg, params));
    }

    public static void error(String msg, Object... params) {
        if (instance == null || instance.logger == null) {
            System.out.println("ERROR: " + String.format(msg, params));
            return;
        }

        instance.logger.error(String.format(msg, params));
    }

    public static void catching(Throwable ex, String msg, Object... params) {
        error(msg, params);
        catching(ex);
    }

    public static void catching(Throwable ex) {
        if (instance == null || instance.logger == null) {
            ex.printStackTrace();
            return;
        }

        instance.logger.error("Exception", ex);
    }

    private static final List<File> usedCacheFiles = new ArrayList<>();

    /** Get a file for name in the UMC cache dir */
    public static synchronized File cacheFile(Identifier id) {
        File configDir = MinecraftFiles.getConfigDir();
        File cacheDir = Paths.get(configDir.getParentFile().getPath(), "cache", id.getDomain()).toFile();
        cacheDir.mkdirs();

        // https://stackoverflow.com/questions/1155107/is-there-a-cross-platform-java-method-to-remove-filename-special-chars#comment96425990_17745189
        String path = id.getPath().replaceAll("(?U)[^\\w\\._]+", ".");
        if (SystemUtils.IS_OS_WINDOWS) {
            // In a world with linux, who needs windows or gates?
            path = StringUtils.right(path, 250 - cacheDir.getAbsolutePath().length()); // Windows default max *Path* len is 256
        } else {
            path = StringUtils.right(path, 250); // Most FS's allow up to 255
        }
        File f = new File(cacheDir, path);
        usedCacheFiles.add(f);
        return f;
    }

    /* Loader Utils */
    public static String loaderBrand() {
        return "fabric";
    }

    public static int mcVersion() {
        return 11202;
    }

    public static String semanticVersion() {
        return "1.12.2-fabric";
    }

    public static boolean isDevelopmentEnvironment() {
        return Platform.isDevelopment();
    }
}
