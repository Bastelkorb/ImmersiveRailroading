package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.fluid.FluidStack;
import cam72cam.mod.platform.fluid.IFluidHandler;
import net.minecraft.core.Registry;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import java.util.HashMap;
import java.util.Map;

/**
 * Tank inside of an item. Works on its own copy of the item.
 * Only the buckets of all fluids are known, as Fabric has no common interface for others before 1.16.
 */
public final class ContainerFluidHandler implements IFluidHandler {
    private static final int BUCKET = 1000;
    private static final Map<Item, Fluid> FLUIDS = new HashMap<>();

    private ItemStack stack;

    private ContainerFluidHandler(ItemStack stack) {
        this.stack = stack;
    }

    /** @return null if the item can not contain fluids */
    public static synchronized ContainerFluidHandler of(ItemStack stack) {
        // A stack of several buckets would need space for the other ones
        if (stack.isEmpty() || stack.getCount() != 1) {
            return null;
        }
        return stack.getItem() == Items.BUCKET || content(stack) != Fluids.EMPTY ? new ContainerFluidHandler(stack.copy()) : null;
    }

    private static Fluid content(ItemStack stack) {
        // Buckets with fish would lose them
        if (stack.getItem().getClass() != BucketItem.class) {
            return Fluids.EMPTY;
        }
        return FLUIDS.computeIfAbsent(stack.getItem(), item -> {
            for (Fluid fluid : Registry.FLUID) {
                if (fluid != Fluids.EMPTY && fluid.getBucket() == item && fluid.isSource(fluid.defaultFluidState())) {
                    return fluid;
                }
            }
            return Fluids.EMPTY;
        });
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
        Fluid fluid = content(stack);
        return fluid == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(fluid, BUCKET);
    }

    @Override
    public int getTankCapacity(int tank) {
        return BUCKET;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack fluid) {
        return !fluid.hasData() && fluid.getFluid().getBucket() != Items.AIR;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (stack.getItem() != Items.BUCKET || resource.getAmount() < BUCKET || !isFluidValid(0, resource)) {
            return 0;
        }
        if (action.execute()) {
            stack = new ItemStack(resource.getFluid().getBucket());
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
