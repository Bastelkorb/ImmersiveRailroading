package cam72cam.mod.platform;

import net.minecraft.nbt.CompoundTag;

/**
 * Entity that needs more data on the client than vanilla's add entity packet carries.
 * The data is sent directly after the add entity packet, before anything else about the entity.
 */
public interface SpawnDataEntity {
    /** Server side, must return a tag that is not modified afterwards */
    CompoundTag writeSpawnData();

    /** Client side */
    void readSpawnData(CompoundTag data);
}
