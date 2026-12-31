package cam72cam.mod.event.platform;

import cam72cam.mod.platform.PackSources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;


/**
 * Fired when datapacks are reloaded, useful when injecting your dynamic datapack implementations.
 */
public class LoadDatapackEvent {
    private final PackRepository infos;

    public LoadDatapackEvent(PackRepository infos) {
        this.infos = infos;
    }

    public void addDataPack(PackResources pack) {
        PackSources.add(infos, consumer -> consumer.accept(PackSources.alwaysOn(pack, PackType.SERVER_DATA)));
    }
}
