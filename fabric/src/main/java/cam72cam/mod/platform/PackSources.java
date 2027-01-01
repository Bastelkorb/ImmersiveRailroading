package cam72cam.mod.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
//? if >=1.19.3
import net.minecraft.world.flag.FeatureFlagSet;
//? if >=1.20.2 || <1.19.3 {
import net.minecraft.server.packs.repository.PackCompatibility;
//?} else {
/*import net.minecraft.SharedConstants;
*///?}
//? if >=1.20.5 {
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
//?}
import java.util.List;
import java.util.Optional;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Consumer;

public final class PackSources {
    private PackSources() {
    }

    /** Has to happen before the repository is reloaded the next time */
    public static void add(PackRepository repository, Consumer<Consumer<Pack>> source) {
        Set<RepositorySource> sources = new LinkedHashSet<>(repository.sources);
        sources.add(/*? if >=1.19.3 {*/source::accept/*?} else {*//*(consumer, constructor) -> source.accept(consumer)*//*?}*/);
        repository.sources = sources;
    }

    /** A pack that is always on, and comes before all others */
    public static Pack alwaysOn(PackResources pack, PackType type) {
        //? if >=1.20.5 {
        PackLocationInfo info = new PackLocationInfo(pack.packId(), Component.literal(""), PackSource.BUILT_IN, Optional.empty());
        return new Pack(
                info,
                new Pack.ResourcesSupplier() {
                    //? if >=26.3 {
                    /*@Override
                    public net.minecraft.server.packs.PackMetadataResources openMetadata(PackLocationInfo location) {
                        return pack;
                    }

                    @Override
                    public java.util.stream.Stream<PackResources> openResources(PackLocationInfo location, Pack.Metadata metadata) {
                        return java.util.stream.Stream.of(pack);
                    }
                    *///?} else {
                    @Override
                    public PackResources openPrimary(PackLocationInfo location) {
                        return pack;
                    }

                    @Override
                    public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
                        return pack;
                    }
                    //?}
                },
                new Pack.Metadata(Component.literal(""), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of()),
                new PackSelectionConfig(true, Pack.Position.TOP, true)
        );
        //?} else if >=1.20.2 {
        /*return Pack.create(pack.packId(), Component.literal(""), true,
                new Pack.ResourcesSupplier() {
                    @Override
                    public PackResources openPrimary(String id) {
                        return pack;
                    }

                    @Override
                    public PackResources openFull(String id, Pack.Info info) {
                        return pack;
                    }
                },
                new Pack.Info(Component.literal(""), PackCompatibility.COMPATIBLE, FeatureFlagSet.of(), List.of()),
                Pack.Position.TOP, true, PackSource.BUILT_IN);
        *///?} else if >=1.19.3 {
        /*return Pack.create(pack.packId(), Component.literal(""), true, id -> pack,
                new Pack.Info(Component.literal(""), SharedConstants.getCurrentVersion().getPackVersion(type), FeatureFlagSet.of()),
                type, Pack.Position.TOP, true, PackSource.BUILT_IN);
        *///?} else {
        /*return new Pack(pack.getName(), true, () -> pack, Component.literal(""), Component.literal(""),
                PackCompatibility.COMPATIBLE, Pack.Position.TOP, true, PackSource.BUILT_IN);
        *///?}
    }
}
