package cam72cam.mod.world;

import cam72cam.mod.ModCore;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.math.Vec3i;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Keeps the chunks around moving entities loaded, which is enforced by MixinServerChunkProvider.
 * The chunks are saved with the world, so that trains continue after a restart without any player around.
 */
public class ChunkManager {
    private static final String NAME = "universalmodcore_chunks";

    public static void setup() {
        CommonEvents.World.TICK.subscribe(ChunkManager::onWorldTick);
    }

    /** The chunks of one world, each with the number of ticks until it may be unloaded */
    public static class ForcedChunks extends PersistentState {
        private final Map<Long, Integer> chunks = new HashMap<>();
        private boolean restored = false;

        /** Called by minecraft */
        public ForcedChunks(String name) {
            super(name);
        }

        @Override
        public void fromNbt(NbtCompound nbt) {
            int[] positions = nbt.getIntArray("chunks");
            for (int i = 0; i + 1 < positions.length; i += 2) {
                chunks.put(net.minecraft.util.math.ChunkPos.getIdFromCoords(positions[i], positions[i + 1]), 100);
            }
        }

        @Override
        public NbtCompound toNbt(NbtCompound nbt) {
            int[] positions = new int[chunks.size() * 2];
            int i = 0;
            for (long pos : chunks.keySet()) {
                positions[i++] = x(pos);
                positions[i++] = z(pos);
            }
            nbt.putIntArray("chunks", positions);
            return nbt;
        }
    }

    private static int x(long pos) {
        return (int) pos;
    }

    private static int z(long pos) {
        return (int) (pos >> 32);
    }

    private static ForcedChunks get(World world) {
        // There is none until the world has been initialized
        if (world.isClient || world.getPersistentStateManager() == null) {
            return null;
        }
        ForcedChunks chunks = (ForcedChunks) world.getOrCreateState(ForcedChunks.class, name(world));
        if (chunks == null) {
            chunks = new ForcedChunks(name(world));
            world.replaceState(name(world), chunks);
        }
        return chunks;
    }

    /** All dimensions share the same folder */
    private static String name(World world) {
        return NAME + "_" + world.dimension.getDimensionType().getId();
    }

    public static boolean isForced(World world, int x, int z) {
        ForcedChunks chunks = get(world);
        return chunks != null && chunks.chunks.containsKey(net.minecraft.util.math.ChunkPos.getIdFromCoords(x, z));
    }

    public static List<net.minecraft.util.math.ChunkPos> getForced(World world) {
        ForcedChunks chunks = get(world);
        return chunks == null ? Collections.emptyList() : chunks.chunks.keySet().stream()
                .map(pos -> new net.minecraft.util.math.ChunkPos(x(pos), z(pos))).collect(Collectors.toList());
    }

    public static boolean hasForced(World world) {
        ForcedChunks chunks = get(world);
        return chunks != null && !chunks.chunks.isEmpty();
    }

    static void flagEntityPos(cam72cam.mod.world.World world, Vec3i inPos) {
        ForcedChunks chunks = get(world.internal);
        if (chunks == null) {
            return;
        }

        int x = inPos.x >> 4;
        int z = inPos.z >> 4;
        long pos = net.minecraft.util.math.ChunkPos.getIdFromCoords(x, z);
        Integer ticks = chunks.chunks.get(pos);
        if (ticks == null) {
            ModCore.debug("NEW CHUNK %s %s", x, z);
            chunks.markDirty();
            load(world.internal, pos);
        }
        // max 5s before unload
        chunks.chunks.put(pos, Math.max(10, Math.min(100, ticks == null ? 0 : ticks + 1)));
    }

    private static void load(World world, long pos) {
        ((ServerWorld) world).getChunkProvider().getOrGenerateChunks(x(pos), z(pos));
    }

    private static void onWorldTick(World world) {
        ForcedChunks chunks = get(world);
        if (chunks == null || chunks.chunks.isEmpty()) {
            return;
        }

        if (!chunks.restored) {
            chunks.restored = true;
            for (Long pos : chunks.chunks.keySet().toArray(new Long[0])) {
                ModCore.debug("RESTORED CHUNK %s %s", x(pos), z(pos));
                load(world, pos);
            }
        }

        ServerWorld server = (ServerWorld) world;
        for (Iterator<Map.Entry<Long, Integer>> iterator = chunks.chunks.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<Long, Integer> entry = iterator.next();
            if (entry.getValue() > 0) {
                entry.setValue(entry.getValue() - 1);
                continue;
            }

            int x = x(entry.getKey());
            int z = z(entry.getKey());
            iterator.remove();
            chunks.markDirty();
            ModCore.debug("UNFORCED CHUNK %s %s", x, z);
            if (!server.getPlayerWorldManager().method_12808(x, z)) {
                Chunk current = server.getChunkProvider().getLoadedChunk(x, z);
                if (current != null) {
                    server.getChunkProvider().unload(current);
                }
            }
        }
    }
}
