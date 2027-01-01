package cam72cam.mod.resource;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
//? if >=1.19.3 {
import net.minecraft.server.packs./*? if >=26.3 {*//*AbstractPackMetadataResources*//*?} else {*/AbstractPackResources/*?}*/;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.IoSupplier;
//?} else {
/*//? if >=1.16
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.PackResources;

import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
*///?}
//? if >=1.20.5 {
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.repository.KnownPack;
import net.minecraft.server.packs.repository.PackSource;
import java.util.Optional;
//?}

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.function.BiConsumer;

/** A resource or data pack whose files are created while the game runs. Hides how the versions of Minecraft ask for them. */
//? if >=26.3 {
/*abstract class GeneratedPack extends AbstractPackMetadataResources implements PackResources {
*///?} else if >=1.19.3 {
abstract class GeneratedPack extends AbstractPackResources {
//?} else {
/*abstract class GeneratedPack implements PackResources {
*///?}
    private static final String NAME = "UMC Generated Resources";

    /** @param known used as the id of a pack which the clients may know as well, otherwise null */
    GeneratedPack(String known) {
        //? if >=1.20.5 {
        super(new PackLocationInfo(NAME, Component.literal(NAME), PackSource.BUILT_IN,
                                   known == null ? Optional.empty() : Optional.of(new KnownPack(known, "generated", "1"))));
        //?} else if >=1.19.3 {
        /*super(NAME, true);
        *///?}
    }

    /** @param path starts with assets/ or data/, unless the file belongs to the pack itself */
    protected abstract boolean contains(String path);

    protected abstract InputStream open(String path) throws IOException;

    /** Hands out all files below the folder */
    protected abstract void list(PackType type, String namespace, String folder, BiConsumer<ResourceLocation, byte[]> output);

    @Override
    public void close() {
        // There is nothing to close
    }

    //? if >=1.19.3 {
    @Override
    public IoSupplier<InputStream> getRootResource(String... names) {
        String path = String.join("/", names);
        return contains(path) ? () -> open(path) : null;
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        String path = BuiltinPack.locationToName(type, location);
        return contains(path) ? () -> open(path) : null;
    }

    @Override
    public void listResources(PackType type, String namespace, String folder, PackResources.ResourceOutput output) {
        list(type, namespace, folder + "/", (location, content) -> output.accept(location, () -> new ByteArrayInputStream(content)));
    }
    //?} else {
    /*@Override
    public String getName() {
        return NAME;
    }

    private InputStream find(String path) throws IOException {
        InputStream found = contains(path) ? open(path) : null;
        if (found == null) {
            throw new FileNotFoundException(path);
        }
        return found;
    }

    @Override
    public InputStream getRootResource(String path) throws IOException {
        return find(path);
    }

    @Override
    public InputStream getResource(PackType type, ResourceLocation location) throws IOException {
        return find(BuiltinPack.locationToName(type, location));
    }

    @Override
    public boolean hasResource(PackType type, ResourceLocation location) {
        return contains(BuiltinPack.locationToName(type, location));
    }

    //? if <1.15 {
    /^@Override
    public Collection<ResourceLocation> getResources(PackType type, String folder, int maxDepth, Predicate<String> filter) {
        List<ResourceLocation> found = new ArrayList<>();
        getNamespaces(type).forEach(namespace -> found.addAll(getResources(type, namespace, folder, maxDepth, filter)));
        return found;
    }
    ^///?}

    //? if >=1.15
    @Override
    public Collection<ResourceLocation> getResources(PackType type, String namespace, String folder, int maxDepth, Predicate<String> filter) {
        List<ResourceLocation> found = new ArrayList<>();
        list(type, namespace, folder + "/", (location, content) -> {
            String path = location.getPath();
            if (filter.test(path.substring(path.lastIndexOf('/') + 1))) {
                found.add(location);
            }
        });
        return found;
    }

    @Override
    public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) throws IOException {
        return AbstractPackResources.getMetadataFromStream(serializer, find("pack.mcmeta"));
    }
    *///?}
}
