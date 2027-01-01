package cam72cam.mod.platform.fluid;

import net.minecraft.nbt.NbtCompound;

import java.util.Objects;

/** Immutable amount (in milli buckets) of a fluid with its data */
public final class FluidStack {
    public static final FluidStack EMPTY = new FluidStack(FluidType.EMPTY, null, 0);

    private final FluidType fluid;
    private final NbtCompound data;
    private final int amount;

    private FluidStack(FluidType fluid, NbtCompound data, int amount) {
        this.fluid = fluid;
        this.data = data;
        this.amount = amount;
    }

    public FluidStack(FluidType fluid, int amount) {
        this(fluid, null, amount);
    }

    public FluidType getFluid() {
        return isEmpty() ? FluidType.EMPTY : fluid;
    }

    public int getAmount() {
        return isEmpty() ? 0 : amount;
    }

    public boolean isEmpty() {
        return amount <= 0 || fluid == FluidType.EMPTY;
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

    /** The same format as in the versions for Forge */
    public NbtCompound save(Object provider) {
        NbtCompound tag = new NbtCompound();
        if (isEmpty()) {
            return tag;
        }
        tag.putString("FluidName", fluid.name);
        tag.putInt("Amount", amount);
        if (hasData()) {
            tag.put("Tag", data.copy());
        }
        return tag;
    }

    public static FluidStack parse(Object provider, NbtCompound tag) {
        int amount = tag.getInt("Amount");
        FluidType fluid = FluidType.get(tag.getString("FluidName"));
        if (amount <= 0 || fluid == FluidType.EMPTY) {
            return EMPTY;
        }
        return new FluidStack(fluid, tag.contains("Tag", 10) ? (NbtCompound) tag.getCompound("Tag").copy() : null, amount);
    }

    @Override
    public String toString() {
        return getAmount() + " " + getFluid();
    }
}
