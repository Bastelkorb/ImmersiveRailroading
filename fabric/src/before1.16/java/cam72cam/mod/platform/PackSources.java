package cam72cam.mod.platform;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.resources.UnopenedResourcePack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.server.packs.Pack;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackCompatibility;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.repository.UnopenedPack;

import java.util.Map;
import java.util.function.Consumer;

public final class PackSources {
    private PackSources() {
    }

    /** Has to happen before the repository is reloaded the next time */
    public static void add(PackRepository<?> repository, Consumer<Consumer<UnopenedPack>> source) {
        repository.addSource(new RepositorySource() {
            @Override
            @SuppressWarnings("unchecked")
            public <T extends UnopenedPack> void loadPacks(Map<String, T> packs, UnopenedPack.UnopenedPackConstructor<T> constructor) {
                source.accept(pack -> packs.put(pack.getId(), (T) pack));
            }
        });
    }

    /** A pack that is always on, and comes before all others */
    public static UnopenedPack alwaysOn(Pack pack, PackType type) {
        Component none = new TextComponent("");
        return type == PackType.CLIENT_RESOURCES
               ? Client.alwaysOn(pack, none)
               : new UnopenedPack(pack.getName(), true, () -> pack, none, none, PackCompatibility.COMPATIBLE, UnopenedPack.Position.TOP, true);
    }

    /** The client has its own class for them */
    @Environment(EnvType.CLIENT)
    private static class Client {
        private static UnopenedPack alwaysOn(Pack pack, Component none) {
            return new UnopenedResourcePack(pack.getName(), true, () -> pack, none, none, PackCompatibility.COMPATIBLE, UnopenedPack.Position.TOP, true, null);
        }
    }
}
