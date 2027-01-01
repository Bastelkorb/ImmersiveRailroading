package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.item.IItemHandlerModifiable;
import cam72cam.mod.platform.item.Stacks;
import net.minecraft.util.math.Direction;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;

/** Inventory of a foreign block (chests, machines...) */
public final class StorageItemHandler implements IItemHandlerModifiable {
    private final Inventory container;
    private final Direction side;

    /** @param side null for access to everything */
    public StorageItemHandler(Inventory container, Direction side) {
        this.container = container;
        this.side = side;
    }

    private int[] slots() {
        return side != null && container instanceof SidedInventory worldly ? worldly.getAvailableSlots(side) : null;
    }

    /** @return the slot of the container, -1 if there is no such slot */
    private int slot(int slot) {
        int[] slots = slots();
        int count = slots == null ? container.getInvSize() : slots.length;
        if (slot < 0 || slot >= count) {
            return -1;
        }
        return slots == null ? slot : slots[slot];
    }

    @Override
    public int getSlots() {
        int[] slots = slots();
        return slots == null ? container.getInvSize() : slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        int target = slot(slot);
        return target < 0 ? ItemStack.EMPTY : container.getInvStack(target);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        int target = slot(slot);
        if (target >= 0) {
            container.setInvStack(target, stack);
            container.markDirty();
        }
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        int target = slot(slot);
        if (stack.isEmpty() || target < 0 || !isItemValid(slot, stack)) {
            return stack;
        }
        ItemStack existing = container.getInvStack(target);
        if (!existing.isEmpty() && !Stacks.sameItemAndData(existing, stack)) {
            return stack;
        }
        int space = Math.min(container.getInvMaxStackAmount(), stack.getMaxCount()) - existing.getCount();
        int moved = Math.min(space, stack.getCount());
        if (moved <= 0) {
            return stack;
        }
        if (!simulate) {
            container.setInvStack(target, Stacks.withCount(stack, existing.getCount() + moved));
            container.markDirty();
        }
        return moved == stack.getCount() ? ItemStack.EMPTY : Stacks.withCount(stack, stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        int target = slot(slot);
        if (target < 0 || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = container.getInvStack(target);
        if (existing.isEmpty() || side != null && container instanceof SidedInventory worldly && !worldly.canExtractInvStack(target, existing, side)) {
            return ItemStack.EMPTY;
        }
        int moved = Math.min(Math.min(amount, existing.getMaxCount()), existing.getCount());
        if (simulate) {
            return Stacks.withCount(existing, moved);
        }
        ItemStack result = container.takeInvStack(target, moved);
        container.markDirty();
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return container.getInvMaxStackAmount();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        int target = slot(slot);
        return target >= 0 && container.isValidInvStack(target, stack)
                && (side == null || !(container instanceof SidedInventory worldly) || worldly.canInsertInvStack(target, stack, side));
    }
}
