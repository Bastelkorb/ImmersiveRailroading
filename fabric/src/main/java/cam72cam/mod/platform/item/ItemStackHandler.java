package cam72cam.mod.platform.item;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * Item storage backed by a list of stacks.
 * <p>
 * The saved format (<code>Size</code> and <code>Items</code> with a <code>Slot</code> index per entry) is the one that
 * Forge and NeoForge versions of the mod write, so that data of both can be read.
 */
public class ItemStackHandler implements IItemHandlerModifiable {
    private NonNullList<ItemStack> stacks;

    public ItemStackHandler(int size) {
        this.stacks = NonNullList.withSize(size, ItemStack.EMPTY);
    }

    /** Resizes the storage, all contents are lost */
    public void setSize(int size) {
        stacks = NonNullList.withSize(size, ItemStack.EMPTY);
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
        int space = Math.min(getSlotLimit(slot), stack.getMaxStackSize());
        if (!existing.isEmpty()) {
            if (!ItemStack./*? if >=1.20.5 {*/isSameItemSameComponents/*?} else {*//*isSameItemSameTags*//*?}*/(stack, existing)) {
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
                existing.grow(moved);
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

        int moved = Math.min(Math.min(amount, existing.getMaxStackSize()), existing.getCount());
        ItemStack result = Stacks.withCount(existing, moved);
        if (!simulate) {
            stacks.set(slot, moved == existing.getCount() ? ItemStack.EMPTY : Stacks.withCount(existing, existing.getCount() - moved));
            onContentsChanged(slot);
        }
        return result;
    }

    @Override
    public int getSlotLimit(int slot) {
        return 99;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return true;
    }

    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        ListTag items = new ListTag();
        for (int i = 0; i < stacks.size(); i++) {
            if (!stacks.get(i).isEmpty()) {
                CompoundTag item = new CompoundTag();
                item.putInt("Slot", i);
                //? if >=1.20.5 {
                items.add(stacks.get(i).save(provider, item));
                //?} else {
                /*items.add(stacks.get(i).save(item));
                *///?}
            }
        }
        CompoundTag nbt = new CompoundTag();
        nbt.put("Items", items);
        nbt.putInt("Size", stacks.size());
        return nbt;
    }

    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag nbt) {
        setSize(nbt.contains("Size", Tag.TAG_INT) ? nbt.getInt("Size") : stacks.size());
        ListTag items = nbt.getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < items.size(); i++) {
            CompoundTag item = items.getCompound(i);
            int slot = item.getInt("Slot");
            if (slot >= 0 && slot < stacks.size()) {
                //? if >=1.20.5 {
                ItemStack.parse(provider, item).ifPresent(stack -> stacks.set(slot, stack));
                //?} else {
                /*stacks.set(slot, ItemStack.of(item));
                *///?}
            }
        }
    }

    protected void onContentsChanged(int slot) {
    }
}
