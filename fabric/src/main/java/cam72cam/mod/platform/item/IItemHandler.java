package cam72cam.mod.platform.item;

import net.minecraft.world.item.ItemStack;

/** Slot based item storage */
public interface IItemHandler {
    int getSlots();

    /** The stack must not be modified */
    ItemStack getStackInSlot(int slot);

    /** @return the part of the stack that did not fit */
    ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

    /** @return the extracted stack */
    ItemStack extractItem(int slot, int amount, boolean simulate);

    int getSlotLimit(int slot);

    boolean isItemValid(int slot, ItemStack stack);
}
