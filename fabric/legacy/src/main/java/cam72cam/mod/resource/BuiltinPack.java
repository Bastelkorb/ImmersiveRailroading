package cam72cam.mod.resource;

import cam72cam.mod.platform.Platform;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.metadata.ModOrigin;
import cam72cam.mod.ModCore;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.ResourceMetadataProvider;
import net.minecraft.resource.AbstractFileResourcePack;
import net.minecraft.resource.DirectoryResourcePack;
import net.minecraft.resource.ResourcePack;
import net.minecraft.resource.ZipResourcePack;
import net.minecraft.util.MetadataSerializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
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
    private static final HashMap<Identifier, byte[]> directResources = new HashMap<>();
    //Stringified identifier, longer is better
    private static final TreeMap<String, String> redirectors =
            new TreeMap<>((a, b) -> {
                int d = Integer.compare(b.length(), a.length());
                return  d != 0 ? d : a.compareTo(b);
            });
    private static final List<Function<Identifier, byte[]>> generators = new LinkedList<>();
    private static final HashMap<Identifier, byte[]> generatorMemento = new HashMap<>();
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
    @Environment(EnvType.CLIENT)
    public static ResourcePack attach(File path) {
        if (path.isDirectory()) {
            return new DirectoryResourcePack(path) {
                @Override
                protected InputStream openFile(String name) throws IOException {
                    InputStream stream = super.openFile(name);
                    File file = this.method_13886(name);
                    return new Identifier.InputStreamMod(stream, file.lastModified());
                }
            };
        } else {
            return new ZipResourcePack(path) {
                @Override
                protected InputStream openFile(String name) throws IOException {
                    if (name.equals("pack.mcmeta") && !containsFile(name)) {
                        // Mods do not need one
                        return new java.io.ByteArrayInputStream("{\"pack\": {\"pack_format\": 3, \"description\": \"\"}}".getBytes(java.nio.charset.StandardCharsets.UTF_8));
                    }
                    return new Identifier.InputStreamMod(super.openFile(name), base.lastModified());
                }
            };
        }
    }

    /**
     * Registers a static datapack entry
     */
    public static void putData(Identifier resource, byte[] content) {
        //NO-OP below 1.12.2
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
    @Environment(EnvType.CLIENT)
    private static void loadModResource(ModCore.Mod mod, List<ResourcePack> packs) {
        File configDir = Platform.configDir().toFile();
        configDir.mkdirs();

        // Also injects last modified time access
        FabricLoader.getInstance().getModContainer(mod.modID())
                    // UMC is provided by the mod which contains it, whose resources must not be added twice
                    .filter(container -> container.getMetadata().getId().equals(mod.modID()))
                    .filter(container -> container.getOrigin().getKind() == ModOrigin.Kind.PATH)
                    .ifPresent(container -> {
                        for (Path path : container.getOrigin().getPaths()) {
                            // There are several folders in a development environment
                            if (Files.isRegularFile(path) || Files.isDirectory(path.resolve("assets"))) {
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
    @Environment(EnvType.CLIENT)
    public static void loadClientResources() {
        List<ResourcePack> packs = MinecraftClient.getInstance().resourcePacks;
        for (ModCore.Mod mod : ModCore.instance.getLoadedMods()) {
            loadModResource(mod, packs);
        }

        ResourcePack pack = new InternalPack();
        //Ensure people will get our result first via getResourceStream() and getLastResourceStream()
        packs.add(1, pack);
        packs.add(pack);
    }

    /**
     * Internal
     */
    public static void reload() {
        generatorMemento.clear();
    }

    /**
     * Internal, Client side
     */
    @Environment(EnvType.CLIENT)
    private static class InternalPack extends AbstractFileResourcePack {
        public InternalPack() {
            // Only used in messages
            super(new File(ModCore.MODID));
        }

        @Override
        protected InputStream openFile(String resourcePath) throws IOException {
            if("pack.mcmeta".equals(resourcePath)) {
                return new ByteArrayInputStream("{}".getBytes());
            }

            Identifier ident = nameToLocation(resourcePath);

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

            return null;
        }

        @Override
        protected boolean containsFile(String resourcePath) {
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
        public Set<String> getNamespaces() {
            Set<String> collect = ModCore.instance.getLoadedMods().stream().map(ModCore.Mod::modID).collect(Collectors.toSet());
            collect.addAll(extraNamespaces);
            return collect;
        }

        @Override
        public String getName() {
            return "UMC Generated Resources";
        }

        @Override
        public <T extends ResourceMetadataProvider> T parseMetadata(MetadataSerializer metadataSerializer, String metadataSectionName) throws IOException {
            return super.parseMetadata(metadataSerializer, metadataSectionName);
        }
    }

    /**
     * Internal
     */
    @Environment(EnvType.SERVER)
    public static InputStream loadServerSideResource(Identifier ident) throws IOException {
        if (ident.getPath().endsWith("mcmeta")) {
            //We don't handle resource metadata
            return null;
        }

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

    private static Identifier handleRedirect(Identifier src, String requestedPrefix, String actualPrefix) {
        //Replace [requestedPrefix] with [actualPrefix] to redirect the request back
        String suffix = src.toString().substring(requestedPrefix.length());
        return new Identifier(actualPrefix + suffix);
    }

    private static Identifier nameToLocation(String path) {
        if(path.startsWith("assets/")) {
            //assets/[domain]/[path] -> domain:path, for 1.12- path
            path = path.substring(7);
            int x = path.indexOf('/');
            return new Identifier(path.substring(0, x), path.substring(x + 1));
        }
        //Not possible to hit below 1.12, except for pack.mcmeta
        return new Identifier("universalmodcore", "invalid");
    }
}
