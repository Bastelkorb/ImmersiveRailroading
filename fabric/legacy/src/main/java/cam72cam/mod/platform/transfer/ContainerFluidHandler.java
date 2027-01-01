package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.fluid.FluidStack;
import cam72cam.mod.platform.fluid.FluidType;
import cam72cam.mod.platform.fluid.IFluidHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/**
 * Tank inside of an item. Works on its own copy of the item.
 * Only the buckets are known, as Fabric has no common interface for others in this version.
 */
public final class ContainerFluidHandler implements IFluidHandler {
    private static final int BUCKET = 1000;

    private ItemStack stack;

    private ContainerFluidHandler(ItemStack stack) {
        this.stack = stack;
    }

    /** @return null if the item can not contain fluids */
    public static ContainerFluidHandler of(ItemStack stack) {
        // A stack of several buckets would need space for the other ones
        if (stack.isEmpty() || stack.getCount() != 1) {
            return null;
        }
        return stack.getItem() == Items.BUCKET || content(stack) != FluidType.EMPTY ? new ContainerFluidHandler(stack.copy()) : null;
    }

    private static FluidType content(ItemStack stack) {
        for (FluidType fluid : FluidType.all()) {
            if (fluid != FluidType.EMPTY && fluid.bucket == stack.getItem()) {
                return fluid;
            }
        }
        return FluidType.EMPTY;
    }

    public ItemStack getContainer() {
        return stack;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        FluidType fluid = content(stack);
        return fluid == FluidType.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid, BUCKET);
    }

    @Override
    public int getTankCapacity(int tank) {
        return BUCKET;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return !fluid.hasData() && fluid.getFluid() != FluidType.EMPTY;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (stack.getItem() != Items.BUCKET || resource.getAmount() < BUCKET || !isFluidValid(0, resource)) {
            return 0;
        }
        if (action.execute()) {
            stack = new ItemStack(resource.getFluid().bucket);
        }
        return BUCKET;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return resource.isSameFluid(getFluidInTank(0)) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack content = getFluidInTank(0);
        if (content.isEmpty() || maxDrain < BUCKET) {
            return FluidStack.EMPTY;
        }
        if (action.execute()) {
            stack = new ItemStack(Items.BUCKET);
        }
        return content;
    }
}
