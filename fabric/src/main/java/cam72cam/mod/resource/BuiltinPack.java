package cam72cam.mod.resource;

import cam72cam.mod.platform.Platform;
import cam72cam.mod.platform.PackSources;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
import java.util.concurrent.ConcurrentHashMap;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.platform.LoadDatapackEvent;
//? if >=1.18.2 {
import com.mojang.logging.LogUtils;
//?}
import net.minecraft.FileUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.*;
//? if >=1.21.4 {
/*import net.minecraft.server.packs.metadata.MetadataSectionType;
*///?} else {
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
//?}
import net.minecraft.server.packs.repository.PackSource;
//? if >=1.19.3
import net.minecraft.server.packs.resources.IoSupplier;

import org.jetbrains.annotations.Nullable;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.*;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Utilities for wrapping resources, only available within UMC mods' namespaces.
 * <p>
 * Should be called as soon as possible!
 * <p>
 * When handling request, static resources added via <code>put</code> have the highest priority,
 * then <code>redirect</code>, then<code>conditional</code>.
 * */
public class BuiltinPack {
    private static final Map<Identifier, byte[]> directResources = new ConcurrentHashMap<>();
    //Stringified identifier, longer is better
    private static final TreeMap<String, String> redirectors =
            new TreeMap<>((a, b) -> {
                int d = Integer.compare(b.length(), a.length());
                return  d != 0 ? d : a.compareTo(b);
            });
    private static final List<Function<Identifier, byte[]>> generators = new LinkedList<>();
    private static final Map<Identifier, byte[]> generatorMemento = new ConcurrentHashMap<>();
    private static final HashSet<String> extraNamespaces = new HashSet<>();

    static {
        addNamespace("universalmodcore");
    }

    /**
     * Registers a static client resource.
     * <p>
     * The given bytes are returned as-is whenever this identifier is requested.
     * If the same identifier is registered again, the latest value wins.
     */
    public static void put(Identifier resource, byte[] content) {
        directResources.put(resource, content);
    }

    /**
     * Registers a conditional client resource generator.
     * <p>
     * The function is called with the requested identifier and should return:
     * <ul>
     *   <li>resource bytes, if this generator wants to provide it</li>
     *   <li>{@code null}, if it does not handle this identifier</li>
     * </ul>
     * Generated results are cached after the first successful generation, until next resource reload.
     */
    public static void conditional(Function<Identifier, byte[]> func) {
        generators.add(func);
    }

    /**
     * Registers a client resource path redirect.
     * <p>
     * Any requested identifier whose string form starts with {@code requestedPrefix}
     * will be remapped back to {@code actualPrefix} (simple replacement).
     * This is mainly intended for compatibility aliases (e.g. cross-version path changes).
     */
    public static void redirect(Identifier requestedPrefix, Identifier actualPrefix) {
        //Namespaces will be redirected!
        String requested = requestedPrefix.toString();
        String actual = actualPrefix.toString();
        if (actual.startsWith(requested)) {
            throw new IllegalArgumentException("Attempting to redirect to child folders, this is not allowed! Redirect with full file name instead!");
        }
        redirectors.put(requested, actual);
    }

    /**
     * Registers a file or folder as a resource pack to the game.
     */
    public static PackResources attach(File path) {
        if (path.isDirectory()) {
            return new UMCFolderPack(path);
        } else {
            return new UMCFilePack(path);
        }
    }

    /**
     * Internal
     */
    public static void loadClientResources() {
        List<PackResources> packs = new ArrayList<>();

        for (ModCore.Mod mod : ModCore.instance.getLoadedMods()) {
            BuiltinPack.loadModResource(mod, packs);
        }

        PackResources pack = new InternalResourcePack();
        //Ensure people will get our result first via getResourceStream() and getLastResourceStream()
        packs.add(0, pack);
        packs.add(pack);

        PackSources.add(Minecraft.getInstance().getResourcePackRepository(), (consumer) -> {
            for (PackResources pack1 : packs) {
                consumer.accept(PackSources.alwaysOn(pack1, PackType.CLIENT_RESOURCES));
            }
        });
    }

    /**
     * Registers a static datapack entry
     */
    public static void putData(Identifier resource, byte[] content) {
        InternalDataPack.data.put(resource.internal, content);
    }

    /**
     * Add a processable namespace other than loaded mods
     */
    public static void addNamespace(String namespace) {
        extraNamespaces.add(namespace);
    }

    /**
     * Internal
     */
    public static void loadServerResource(LoadDatapackEvent event) {
        event.addDataPack(new InternalDataPack());
    }

    private static void loadModResource(ModCore.Mod mod, List<PackResources> packs) {
        File configDir = Platform.configDir().toFile();
        configDir.mkdirs();

        // Ensure people will get our result first via getResourceStream() and getLastResourceStream()
        // (Also injects last modified time access)
        // BUG: sounds can still be overridden by resource packs
        FabricLoader.getInstance().getModContainer(mod.modID())
                    // UMC is provided by the mod which contains it, whose resources must not be added twice
                    .filter(container -> container.getMetadata().getId().equals(mod.modID()))
                    .filter(container -> container.getOrigin().getKind() == ModOrigin.Kind.PATH)
                    .ifPresent(container -> {
                        for (Path path : container.getOrigin().getPaths()) {
                            // There are several folders in a development environment
                            if (Files.isRegularFile(path) || Files.isDirectory(path.resolve(PackType.CLIENT_RESOURCES.getDirectory()))) {
                                packs.add(BuiltinPack.attach(path.toFile()));
                            }
                        }
                    });

        File folder = new File(configDir, mod.modID());
        if (folder.exists()) {
            if (folder.isDirectory()) {
                File[] files = folder.listFiles(file -> file.getName().endsWith(".zip"));
                for (File file : files) {
                    packs.add(BuiltinPack.attach(file));
                }

                File[] folders = folder.listFiles(File::isDirectory);
                for (File dir : folders) {
                    packs.add(BuiltinPack.attach(dir));
                }
            }
        } else {
            folder.mkdirs();
        }
    }

    /**
     * Internal
     */
    public static void reload() {
        generatorMemento.clear();
    }

    /**
     * Internal, Client side assets loading
     */
    private static class InternalResourcePack extends GeneratedPack {
        public InternalResourcePack() {
            super(null);
        }

        @Override
        protected InputStream open(String resourcePath) {
            Identifier ident = nameToLocation(resourcePath);

            try {
                if (directResources.containsKey(ident)) {
                    return new ByteArrayInputStream(directResources.get(ident));
                }

                for (Map.Entry<String, String> entry : redirectors.entrySet()) {
                    String src = ident.toString();
                    if (src.startsWith(entry.getKey())) {
                        Identifier redirect = handleRedirect(ident, entry.getKey(), entry.getValue());
                        return redirect.getResourceStream();
                    }
                }

                //It must already have been populated in hasResourceName if exists
                if (generatorMemento.containsKey(ident)) {
                    return new ByteArrayInputStream(generatorMemento.get(ident));
                }
            } catch (Exception ignored) {}
            return null;
        }

        @Override
        protected boolean contains(String resourcePath) {
            if (resourcePath.endsWith("mcmeta") && !"pack.mcmeta".equals(resourcePath)) {
                //We don't handle resource metadata
                return false;
            }

            Identifier ident = nameToLocation(resourcePath);

            if (directResources.containsKey(ident)) {
                return true;
            }

            for (Map.Entry<String, String> entry : redirectors.entrySet()) {
                //Check if it's start with any of the [to]s
                if (ident.toString().startsWith(entry.getKey())
                        && handleRedirect(ident, entry.getKey(), entry.getValue()).canLoad()) {
                    return true;
                }
            }

            if (generatorMemento.containsKey(ident)) {
                return true;
            }

            synchronized (generators) {
                for (Function<Identifier, byte[]> generator : generators) {
                    byte[] stream = generator.apply(ident);
                    if (stream != null) {
                        generatorMemento.put(ident, stream);
                        return true;
                    }
                }
            }

            return false;
        }

        @Override
        protected void list(PackType type, String namespace, String folder, BiConsumer<ResourceLocation, byte[]> output) {
            //TODO list all redirect/conditional resources, may need new parameters in API?
            for (Map<Identifier, byte[]> resources : List.of(directResources, generatorMemento)) {
                resources.forEach((location, content) -> {
                    if (location.getDomain().equals(namespace) && location.getPath().startsWith(folder)) {
                        output.accept(location.internal, content);
                    }
                });
            }
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            Set<String> collect = ModCore.instance.getLoadedMods().stream().map(ModCore.Mod::modID).collect(Collectors.toSet());
            collect.addAll(extraNamespaces);
            return collect;
        }

        @Nullable
        @Override
        public <T> T getMetadataSection(/*? if >=1.21.4 {*//*MetadataSectionType*//*?} else {*/MetadataSectionSerializer/*?}*/<T> p_195760_1_) throws IOException {
            //? if >=26.1 {
            /*return net.minecraft.server.packs.resources.ResourceMetadata.fromJsonStream(new ByteArrayInputStream("{}".getBytes())).getSection(p_195760_1_).orElse(null);
            *///?} else {
            return AbstractPackResources.getMetadataFromStream(p_195760_1_, new ByteArrayInputStream("{}".getBytes())/*? if >=1.21.11 {*//*, location()*//*?}*/);
            //?}
        }
    }

    /**
     * Internal, Server side assets loading
     */
    public static InputStream loadServerSideResource(Identifier ident) throws IOException {
        if (directResources.containsKey(ident)) {
            return new ByteArrayInputStream(directResources.get(ident));
        }

        for (Map.Entry<String, String> entry : redirectors.entrySet()) {
            String src = ident.toString();
            if (src.startsWith(entry.getKey())) {
                Identifier redirect = handleRedirect(ident, entry.getKey(), entry.getValue());
                return redirect.getResourceStream();
            }
        }

        if (generatorMemento.containsKey(ident)) {
            return new ByteArrayInputStream(generatorMemento.get(ident));
        }

        synchronized (generators) {
            for (Function<Identifier, byte[]> generator : generators) {
                byte[] stream = generator.apply(ident);
                if (stream != null) {
                    generatorMemento.put(ident, stream);
                    return new ByteArrayInputStream(generatorMemento.get(ident));
                }
            }
        }

        return null;
    }

    /**
     * Internal, Server side data loading
     */
    public static class InternalDataPack extends GeneratedPack {
        static Map<ResourceLocation, byte[]> data = new HashMap<>();

        public InternalDataPack() {
            // Entries of unknown packs mark their registry, and with it every world, as experimental.
            // Clients do not list this pack as known, so its entries are still sent to them.
            super(ModCore.MODID);
        }

        @Override
        protected InputStream open(String resourcePath) throws IOException {
            if("pack.mcmeta".equals(resourcePath)) {
                return new ByteArrayInputStream("""
                                                {
                                                    "pack": {
                                                        "description": {"text":"UMC Generated Resources"},
                                                		"pack_format": 9999,
                                                        "supported_formats": [0, 9999],
                                                		"min_format": 0,
                                                        "max_format": 9999
                                                    }
                                                }
                                                """.getBytes());
            }

            return new ByteArrayInputStream(data.get(nameToLocation(resourcePath).internal));
        }

        @Override
        protected boolean contains(String resourcePath) {
            return "pack.mcmeta".equals(resourcePath) || data.containsKey(nameToLocation(resourcePath).internal);
        }

        @Override
        protected void list(PackType type, String namespace, String folder, BiConsumer<ResourceLocation, byte[]> output) {
            data.forEach((location, content) -> {
                if (location.getNamespace().equals(namespace) && location.getPath().startsWith(folder)) {
                    output.accept(location, content);
                }
            });
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            Set<String> collect = ModCore.instance.getLoadedMods().stream().map(ModCore.Mod::modID).collect(Collectors.toSet());
            collect.addAll(extraNamespaces);
            return collect;
        }
    }

    //? if >=1.19.3 {
    private static class UMCFolderPack extends PathPackResources {
        private final Path root;

        public UMCFolderPack(File folder) {
            //? if >=1.20.5 {
            super(new PackLocationInfo(folder.getName(),
                                       Component.literal(folder.getName()),
                                       PackSource.BUILT_IN,
                                       Optional.empty()),
                  folder.toPath());
            //?} else {
            /*super(folder.getName(), folder.toPath(), true);
            *///?}
            this.root = folder.toPath();
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType p_249352_, ResourceLocation p_251715_) {
            Path path = this.root.resolve(p_249352_.getDirectory()).resolve(p_251715_.getNamespace());
            return getResource(p_251715_, path);
        }

        public static IoSupplier<InputStream> getResource(ResourceLocation p_250145_, Path p_251046_) {
            try {
                List<String> list = FileUtil.decomposePath(p_250145_.getPath())./*? if >=1.20.5 {*/getPartialOrThrow()/*?} else {*//*getOrThrow(false, error -> {})*//*?}*/;
                Path path = FileUtil.resolvePath(p_251046_, list);
                return Files.exists(path)
                       ? new Identifier.IoInputStreamMod(IoSupplier.create(path), path.toFile().lastModified())
                       : null;
            } catch (IllegalStateException|IndexOutOfBoundsException e) {
                /*? if >=1.18.2 {*/LogUtils/*?} else {*//*org.apache.logging.log4j.LogManager*//*?}*/.getLogger().error("Invalid path {}", p_250145_);
                return null;
            }
        }
    }

    private static class UMCFilePack extends FilePackResources {
        private final File path;

        public UMCFilePack(File fileIn) {
            //? if >=1.20.5 {
            super(new PackLocationInfo(fileIn.getName(),
                                       Component.literal(fileIn.getName()),
                                       PackSource.BUILT_IN,
                                       Optional.empty()),
                  new SharedZipFileAccess(fileIn), "");
            //?} else if >=1.20.2 {
            /*super(fileIn.getName(), new SharedZipFileAccess(fileIn), true, "");
            *///?} else {
            /*super(fileIn.getName(), fileIn, true);
            *///?}
            this.path = fileIn;
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType p_249605_, ResourceLocation p_252147_) {
            IoSupplier<InputStream> found = super.getResource(p_249605_, p_252147_);
            return found != null ? new Identifier.IoInputStreamMod(found, path.lastModified()) : null;
        }
    }
    //?} else {
    /*private static class UMCFolderPack extends FolderPackResources {
        public UMCFolderPack(File folder) {
            super(folder);
        }

        @Override
        protected InputStream getResource(String name) throws IOException {
            return new Identifier.InputStreamMod(super.getResource(name), new File(this.file, name).lastModified());
        }
    }

    private static class UMCFilePack extends FilePackResources {
        public UMCFilePack(File file) {
            super(file);
        }

        @Override
        protected InputStream getResource(String name) throws IOException {
            return new Identifier.InputStreamMod(super.getResource(name), this.file.lastModified());
        }
    }
    *///?}

    private static Identifier handleRedirect(Identifier src, String requestedPrefix, String actualPrefix) {
        //Replace [requestedPrefix] with [actualPrefix] to redirect the request back
        String suffix = src.toString().substring(requestedPrefix.length());
        return new Identifier(actualPrefix + suffix);
    }

    static String locationToName(PackType type, ResourceLocation path) {
        String pattern = type == PackType.CLIENT_RESOURCES ? "assets/%s/%s" : "data/%s/%s";
        return String.format(pattern, path.getNamespace(), path.getPath());
    }

    private static Identifier nameToLocation(String path) {
        if(path.startsWith("assets/")) {
            //assets/[domain]/[path] -> domain:path
            path = path.substring(7);
            int x = path.indexOf('/');
            return new Identifier(path.substring(0, x), path.substring(x + 1));
        } else if(path.startsWith("data/")) {
            //data/[domain]/[path] -> domain:path
            path = path.substring(5);
            int x = path.indexOf('/');
            return new Identifier(path.substring(0, x), path.substring(x + 1));
        }
        return new Identifier("universalmodcore", "invalid");
    }
}
