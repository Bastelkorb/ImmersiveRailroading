package cam72cam.mod.platform.item;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.inventory.slot.Slot;
import net.minecraft.item.ItemStack;

/** Menu slot which shows a slot of an item handler */
public class SlotItemHandler extends Slot {
    private static final Inventory EMPTY = new SimpleInventory("[Null]", true, 0);

    private final IItemHandlerModifiable handler;
    private final int index;

    public SlotItemHandler(IItemHandlerModifiable handler, int index, int x, int y) {
        super(EMPTY, index, x, y);
        this.handler = handler;
        this.index = index;
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return !stack.isEmpty() && handler.isItemValid(index, stack);
    }

    @Override
    public ItemStack getStack() {
        return handler.getStackInSlot(index);
    }

    @Override
    public void setStack(ItemStack stack) {
        handler.setStackInSlot(index, stack);
        markDirty();
    }

    @Override
    public int getMaxStackAmount() {
        return handler.getSlotLimit(index);
    }

    @Override
    public int getMaxStackAmount(ItemStack stack) {
        return Math.min(getMaxStackAmount(), stack.getMaxCount());
    }

    @Override
    public boolean canTakeItems(PlayerEntity player) {
        return !handler.extractItem(index, 1, true).isEmpty();
    }

    @Override
    public ItemStack takeStack(int amount) {
        return handler.extractItem(index, amount, false);
    }
}
