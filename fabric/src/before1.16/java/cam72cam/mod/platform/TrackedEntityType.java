package cam72cam.mod.platform;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/**
 * Entity type with its own tracking range, which the builder of these versions does not know.
 * The builder also insists on entries in the data fixer, which mods do not have.
 */
public final class TrackedEntityType<T extends Entity> extends EntityType<T> {
    private final int range;
    private final int interval;

    /** @param range in chunks */
    public TrackedEntityType(EntityFactory<T> factory, int range, int interval, boolean fireImmune) {
        this(factory, range, interval, fireImmune, EntityDimensions.scalable(0.6F, 1.8F));
    }

    public TrackedEntityType(EntityFactory<T> factory, int range, int interval, boolean fireImmune, EntityDimensions size) {
        super(factory, MobCategory.MISC, true, true, fireImmune, true, size);
        this.range = range;
        this.interval = interval;
    }

    @Override
    public int chunkRange() {
        return range;
    }

    @Override
    public int updateInterval() {
        return interval;
    }
}
