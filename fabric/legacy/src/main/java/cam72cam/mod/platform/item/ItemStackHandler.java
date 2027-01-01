package cam72cam.mod.platform.item;

import net.minecraft.util.collection.DefaultedList;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.item.ItemStack;

/**
 * Item storage backed by a list of stacks.
 * <p>
 * The saved format (<code>Size</code> and <code>Items</code> with a <code>Slot</code> index per entry) is the one that
 * Forge and NeoForge versions of the mod write, so that data of both can be read.
 */
public class ItemStackHandler implements IItemHandlerModifiable {
    private DefaultedList<ItemStack> stacks;

    public ItemStackHandler(int size) {
        this.stacks = DefaultedList.ofSize(size, ItemStack.EMPTY);
    }

    /** Resizes the storage, all contents are lost */
    public void setSize(int size) {
        stacks = DefaultedList.ofSize(size, ItemStack.EMPTY);
    }

    private void checkSlot(int slot) {
        if (slot < 0 || slot >= stacks.size()) {
            throw new IndexOutOfBoundsException("Slot " + slot + " not in valid range - [0," + stacks.size() + ")");
        }
    }

    @Override
    public int getSlots() {
        return stacks.size();
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        checkSlot(slot);
        return stacks.get(slot);
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        checkSlot(slot);
        stacks.set(slot, stack);
        onContentsChanged(slot);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        checkSlot(slot);
        if (!isItemValid(slot, stack)) {
            return stack;
        }

        ItemStack existing = stacks.get(slot);
        int space = Math.min(getSlotLimit(slot), stack.getMaxCount());
        if (!existing.isEmpty()) {
            if (!Stacks.sameItemAndData(stack, existing)) {
                return stack;
            }
            space -= existing.getCount();
        }
        if (space <= 0) {
            return stack;
        }

        int moved = Math.min(space, stack.getCount());
        if (!simulate) {
            if (existing.isEmpty()) {
                stacks.set(slot, Stacks.withCount(stack, moved));
            } else {
                existing.increment(moved);
            }
            onContentsChanged(slot);
        }
        return moved == stack.getCount() ? ItemStack.EMPTY : Stacks.withCount(stack, stack.getCount() - moved);
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        if (amount <= 0) {
            return ItemStack.EMPTY;
        }
        checkSlot(slot);
        ItemStack existing = stacks.get(slot);
        if (existing.isEmpty()) {
            return ItemStack.EMPTY;
        }

        int moved = Math.min(Math.min(amount, existing.getMaxCount()), existing.getCount());
        ItemStack result = Stacks.withCount(existing, moved);
        if (!simulate) {
            stacks.set(slot, moved == existing.getCount() ? ItemStack.EMPTY : Stacks.withCount(existing, existing.getCount() - moved));
            onContentsChanged(slot);
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 64;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }

    public NbtCompound serializeNBT(Object provider) {
        NbtList items = new NbtList();
        for (int i = 0; i < stacks.size(); i++) {
            if (!stacks.get(i).isEmpty()) {
                NbtCompound item = new NbtCompound();
                item.putInt("Slot", i);
                stacks.get(i).toNbt(item);
                items.add(item);
            }
        }
        NbtCompound nbt = new NbtCompound();
        nbt.put("Items", items);
        nbt.putInt("Size", stacks.size());
        return nbt;
    }

    public void deserializeNBT(Object provider, NbtCompound nbt) {
        setSize(nbt.contains("Size", 3) ? nbt.getInt("Size") : stacks.size());
        NbtList items = nbt.getList("Items", 10);
        for (int i = 0; i < items.size(); i++) {
            NbtCompound item = items.getCompound(i);
            int slot = item.getInt("Slot");
            if (slot >= 0 && slot < stacks.size()) {
                stacks.set(slot, new ItemStack(item));
            }
        }
    }

    protected void onContentsChanged(int slot) {
    }
}
