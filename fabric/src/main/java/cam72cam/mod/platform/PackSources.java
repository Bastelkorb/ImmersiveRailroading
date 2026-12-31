package cam72cam.mod.platform;

import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;

import java.util.LinkedHashSet;
import java.util.Set;

public final class PackSources {
    private PackSources() {
    }

    /** Has to happen before the repository is reloaded the next time */
    public static void add(PackRepository repository, RepositorySource source) {
        Set<RepositorySource> sources = new LinkedHashSet<>(repository.sources);
        sources.add(source);
        repository.sources = sources;
    }
}
