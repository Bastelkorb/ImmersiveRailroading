package cam72cam.mod.platform.fluid;

import cam72cam.mod.platform.Nbt;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/** A single tank. Saved below the key <code>Fluid</code> like the Forge and NeoForge versions of the mod do it. */
public class FluidTank implements IFluidHandler {
    private FluidStack fluid = FluidStack.EMPTY;
    private int capacity;

    public FluidTank(int capacity) {
        this.capacity = capacity;
    }

    public FluidStack getFluid() {
        return fluid;
    }

    public void setFluid(FluidStack fluid) {
        this.fluid = fluid.isEmpty() ? FluidStack.EMPTY : fluid;
    }

    public int getFluidAmount() {
        return fluid.getAmount();
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public void onContentsChanged() {
    }

    public CompoundTag writeToNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        if (!fluid.isEmpty()) {
            nbt.put("Fluid", fluid.save(provider));
        }
        return nbt;
    }

    public void readFromNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        // Old versions wrote the fluid directly into the tag
        fluid = FluidStack.parse(provider, nbt.contains("Fluid") ? Nbt.getCompound(nbt, "Fluid") : nbt);
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return fluid;
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return true;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || (!fluid.isEmpty() && !fluid.isSameFluid(resource))) {
            return 0;
        }
        int moved = Math.min(capacity - fluid.getAmount(), resource.getAmount());
        if (moved <= 0) {
            return 0;
        }
        if (action.execute()) {
            fluid = resource.withAmount(fluid.getAmount() + moved);
            onContentsChanged();
        }
        return moved;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return resource.isEmpty() || !resource.isSameFluid(fluid) ? FluidStack.EMPTY : drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int moved = Math.min(fluid.getAmount(), maxDrain);
        if (moved <= 0) {
            return FluidStack.EMPTY;
        }
        FluidStack result = fluid.withAmount(moved);
        if (action.execute()) {
            setFluid(fluid.withAmount(fluid.getAmount() - moved));
            onContentsChanged();
        }
        return result;
    }
}
