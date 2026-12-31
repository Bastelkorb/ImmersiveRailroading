package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.item.IItemHandlerModifiable;
import cam72cam.mod.platform.item.Stacks;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;

/** Inventory of a foreign block (chests, machines...) */
public final class StorageItemHandler implements IItemHandlerModifiable {
    private final Container container;
    private final Direction side;

    /** @param side null for access to everything */
    public StorageItemHandler(Container container, Direction side) {
        this.container = container;
        this.side = side;
    }

    private int[] slots() {
        return side != null && container instanceof WorldlyContainer worldly ? worldly.getSlotsForFace(side) : null;
    }

    /** @return the slot of the container, -1 if there is no such slot */
    private int slot(int slot) {
        int[] slots = slots();
        int count = slots == null ? container.getContainerSize() : slots.length;
        if (slot < 0 || slot >= count) {
            return -1;
        }
        return slots == null ? slot : slots[slot];
    }

    @Override
    public int getSlots() {
        int[] slots = slots();
        return slots == null ? container.getContainerSize() : slots.length;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        int target = slot(slot);
        return target < 0 ? ItemStack.EMPTY : container.getItem(target);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        int target = slot(slot);
        if (target >= 0) {
            container.setItem(target, stack);
            container.setChanged();
        }
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        int target = slot(slot);
        if (stack.isEmpty() || target < 0 || !isItemValid(slot, stack)) {
            return stack;
        }
        ItemStack existing = container.getItem(target);
        if (!existing.isEmpty() && !Stacks.sameItemAndData(existing, stack)) {
            return stack;
        }
        int space = Math.min(container.getMaxStackSize(), stack.getMaxStackSize()) - existing.getCount();
        int moved = Math.min(space, stack.getCount());
        if (moved <= 0) {
            return stack;
        }
        if (!simulate) {
            container.setItem(target, Stacks.withCount(stack, existing.getCount() + moved));
            container.setChanged();
        }
        return moved == stack.getCount() ? ItemStack.EMPTY : Stacks.withCount(stack, stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        int target = slot(slot);
        if (target < 0 || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = container.getItem(target);
        if (existing.isEmpty() || side != null && container instanceof WorldlyContainer worldly && !worldly.canTakeItemThroughFace(target, existing, side)) {
            return ItemStack.EMPTY;
        }
        int moved = Math.min(Math.min(amount, existing.getMaxStackSize()), existing.getCount());
        if (simulate) {
            return Stacks.withCount(existing, moved);
        }
        ItemStack result = container.removeItem(target, moved);
        container.setChanged();
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return container.getMaxStackSize();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        int target = slot(slot);
        return target >= 0 && container.canPlaceItem(target, stack)
                && (side == null || !(container instanceof WorldlyContainer worldly) || worldly.canPlaceItemThroughFace(target, stack, side));
    }
}
