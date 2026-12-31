package cam72cam.mod.platform.transfer;

import net.fabricmc.fabric.api.transfer.v1.context.ContainerItemContext;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.base.SingleStackStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.world.item.ItemStack;

/** Tank inside of an item (buckets...). Works on its own copy of the item. */
public final class ContainerFluidHandler extends StorageFluidHandler {
    private final Slot slot;
    private final ContainerItemContext context;

    private ContainerFluidHandler(Slot slot) {
        super(null);
        this.slot = slot;
        this.context = ContainerItemContext.ofSingleSlot(slot);
    }

    /** @return null if the item can not contain fluids */
    public static ContainerFluidHandler of(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        ContainerFluidHandler handler = new ContainerFluidHandler(new Slot(stack.copy()));
        return handler.storage() == null ? null : handler;
    }

    @Override
    protected Storage<FluidVariant> storage() {
        // A bucket is a different item after it was filled, so this has to be looked up every time
        return context.find(FluidStorage.ITEM);
    }

    public ItemStack getContainer() {
        return slot.stack;
    }

    private static final class Slot extends SingleStackStorage {
        private ItemStack stack;

        private Slot(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        protected ItemStack getStack() {
            return stack;
        }

        @Override
        protected void setStack(ItemStack stack) {
            this.stack = stack;
        }
    }
}
