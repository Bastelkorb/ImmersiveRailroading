package cam72cam.mod.world;

import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongArrays;
import cam72cam.mod.entity.ModdedEntity;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArraySet;
import net.minecraft.core.SectionPos;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

/**
 * Track UMC Entities and handle inter chunk collision
 * <p>
 * Internal, don't use outside UMC!
 * @see cam72cam.mod.mixin.feat.large_entity_collision.MixinEntitySectionStorage
 */
public class WorldEntityTracker {
    //Good enough for now...We'd assume there's no more ridiculous ones
    //Horizontal distance (48 blocks)
    private static final int HORIZONTAL_SEARCH_RADIUS_CHUNKS = 3;
    //Vertical distance (32 blocks)
    private static final int VERTICAL_SEARCH_RADIUS_CHUNKS = 2;
    private final Long2ObjectOpenHashMap<Set<WeakReference<ModdedEntity>>> umcEntities = new Long2ObjectOpenHashMap<>();

    private final ReadWriteLock lock = new ReentrantReadWriteLock();

    public WorldEntityTracker() {}

    public void join(ModdedEntity entity) {
        long chunk = SectionPos.of(entity.blockPosition()).asLong();

        lock.writeLock().lock();
        try {
            Set<WeakReference<ModdedEntity>> moddedEntities = umcEntities.get(chunk);
            if (moddedEntities == null) {
                moddedEntities = new ObjectArraySet<>();
                umcEntities.put(chunk, moddedEntities);
            }
            moddedEntities.removeIf(ref -> ref.get() == null);
            moddedEntities.add(new WeakReference<>(entity));
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void leave(ModdedEntity entity) {
        long chunk = SectionPos.of(entity.blockPosition()).asLong();

        lock.writeLock().lock();
        try {
            if (!umcEntities.containsKey(chunk)) {
                return;
            }
            Set<WeakReference<ModdedEntity>> moddedEntities = umcEntities.get(chunk);
            moddedEntities.removeIf(ref -> ref.get() == null || ref.get() == entity);

            if (moddedEntities.isEmpty()) {
                umcEntities.remove(chunk);
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void move(ModdedEntity entity, long oldSection, long newSection) {
        lock.writeLock().lock();
        try {
            if (!umcEntities.containsKey(oldSection)) {
                //Newly added, no need to process here
                //Let join handle it
                return;
            }

            // remove from old section
            Set<WeakReference<ModdedEntity>> moddedEntities = umcEntities.get(oldSection);
            if (moddedEntities != null) {
                moddedEntities.removeIf(ref -> ref.get() == null || ref.get() == entity);
                if (moddedEntities.isEmpty()) {
                    umcEntities.remove(oldSection);
                }
            }

            moddedEntities = umcEntities.get(newSection);
            if (moddedEntities == null) {
                moddedEntities = new ObjectArraySet<>();
                umcEntities.put(newSection, moddedEntities);
            }

            moddedEntities.removeIf(ref -> ref.get() == null);
            moddedEntities.add(new WeakReference<>(entity));
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Sections outside of this area (section coordinates), with entities that may be large enough to reach into it */
    public long[] querySectionsAround(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
        lock.readLock().lock();
        try {
            if (umcEntities.isEmpty()) {
                return LongArrays.EMPTY_ARRAY;
            }
            LongArrayList result = new LongArrayList();
            for (long pos : umcEntities.keySet()) {
                int x = SectionPos.x(pos);
                int y = SectionPos.y(pos);
                int z = SectionPos.z(pos);
                boolean inside = x >= minX && x <= maxX && y >= minY && y <= maxY && z >= minZ && z <= maxZ;
                if (!inside
                        && x >= minX - HORIZONTAL_SEARCH_RADIUS_CHUNKS && x <= maxX + HORIZONTAL_SEARCH_RADIUS_CHUNKS
                        && y >= minY - VERTICAL_SEARCH_RADIUS_CHUNKS && y <= maxY + VERTICAL_SEARCH_RADIUS_CHUNKS
                        && z >= minZ - HORIZONTAL_SEARCH_RADIUS_CHUNKS && z <= maxZ + HORIZONTAL_SEARCH_RADIUS_CHUNKS) {
                    result.add(pos);
                }
            }
            return result.toLongArray();
        } finally {
            lock.readLock().unlock();
        }
    }

    public Set<ModdedEntity> queryEntities(long pos) {
        lock.readLock().lock();
        try {
            Set<WeakReference<ModdedEntity>> refs = umcEntities.get(pos);
            if (refs == null || refs.isEmpty()) {
                return Collections.emptySet();
            }
            return refs.stream()
                       .map(WeakReference::get)
                       .filter(Objects::nonNull)
                       .collect(Collectors.toSet());
        } finally {
            lock.readLock().unlock();
        }
    }
}
