package cam72cam.mod.platform.fluid;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** The game only knows blocks of fluids before 1.13 and Fabric has no registry for them either, so this is everything there is */
public final class FluidType {
    private static final Map<String, FluidType> TYPES = new LinkedHashMap<>();

    public static final FluidType EMPTY = new FluidType("empty", Items.AIR, 0);
    public static final FluidType WATER = new FluidType("water", Items.WATER_BUCKET, 1000);
    public static final FluidType LAVA = new FluidType("lava", Items.LAVA_BUCKET, 3000);

    public final String name;
    public final Item bucket;
    public final int density;
    /** Sprite on the atlas of the blocks */
    public final String still;

    private FluidType(String name, Item bucket, int density) {
        this.name = name;
        this.bucket = bucket;
        this.density = density;
        this.still = "minecraft:blocks/" + name + "_still";
        TYPES.put(name, this);
    }

    /** @return {@link #EMPTY} if there is no such fluid */
    public static FluidType get(String name) {
        return TYPES.getOrDefault(name.startsWith("minecraft:") ? name.substring("minecraft:".length()) : name, EMPTY);
    }

    public static Collection<FluidType> all() {
        return Collections.unmodifiableCollection(TYPES.values());
    }

    @Override
    public String toString() {
        return name;
    }
}
