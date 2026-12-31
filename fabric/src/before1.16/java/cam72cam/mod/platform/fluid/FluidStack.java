package cam72cam.mod.platform.fluid;

import net.minecraft.core.Registry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.Objects;

/** Immutable amount (in milli buckets) of a fluid with its data */
public final class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(Fluids.EMPTY, null, 0);

    private final Fluid fluid;
    private final CompoundTag data;
    private final int amount;

    private FluidStack(Fluid fluid, CompoundTag data, int amount) {
        this.fluid = fluid instanceof FlowingFluid flowing ? flowing.getSource() : fluid;
        this.data = data;
        this.amount = amount;
    }

    public FluidStack(Fluid fluid, int amount) {
        this(fluid, null, amount);
    }

    public Fluid getFluid() {
        return isEmpty() ? Fluids.EMPTY : fluid;
    }

    public int getAmount() {
        return isEmpty() ? 0 : amount;
    }

    public boolean isEmpty() {
        return amount <= 0 || fluid == Fluids.EMPTY;
    }

    /** Whether there is more to it than the type of the fluid */
    public boolean hasData() {
        return !isEmpty() && data != null && !data.isEmpty();
    }

    public FluidStack withAmount(int amount) {
        return new FluidStack(fluid, data, amount);
    }

    public boolean isSameFluid(FluidStack other) {
        return getFluid() == other.getFluid() && hasData() == other.hasData() && (!hasData() || Objects.equals(data, other.data));
    }

    public CompoundTag save(Object provider) {
        CompoundTag tag = new CompoundTag();
        if (isEmpty()) {
            return tag;
        }
        tag.putString("id", Registry.FLUID.getKey(fluid).toString());
        tag.putInt("amount", amount);
        if (hasData()) {
            tag.put("tag", data.copy());
        }
        return tag;
    }

    /** Reads the current format as well as the one used by versions for Forge */
    public static FluidStack parse(Object provider, CompoundTag tag) {
        boolean legacy = !tag.contains("id") && tag.contains("FluidName");
        ResourceLocation id = ResourceLocation.tryParse(tag.getString(legacy ? "FluidName" : "id"));
        int amount = tag.getInt(legacy ? "Amount" : "amount");
        if (id == null || amount <= 0) {
            return EMPTY;
        }
        Fluid fluid = Registry.FLUID.get(id);
        if (fluid == Fluids.EMPTY) {
            return EMPTY;
        }
        String key = legacy ? "Tag" : "tag";
        return new FluidStack(fluid, tag.contains(key, 10) ? tag.getCompound(key).copy() : null, amount);
    }

    @Override
    public String toString() {
        return getAmount() + " " + Registry.FLUID.getKey(getFluid());
    }
}
