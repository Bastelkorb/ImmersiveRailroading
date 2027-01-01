package cam72cam.mod.platform;

import net.minecraft.nbt.NbtCompound;

/**
 * Entity that is not known to the game's own packets.
 * Clients create it from a {@link SpawnEntityPacket}, which carries all of its data.
 */
public interface SpawnDataEntity {
    /** Server side, must return a tag that is not modified afterwards */
    NbtCompound writeSpawnData();

    /** Client side */
    void readSpawnData(NbtCompound data);
}
