package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.item.IItemHandlerModifiable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
//? if >=1.19.4 {
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
//?} else {
/*import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
*///?}
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import cam72cam.mod.platform.item.Stacks;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Inventory of a foreign block (chests, machines...) */
public final class StorageItemHandler implements IItemHandlerModifiable {
    private final Storage<ItemVariant> storage;

    public StorageItemHandler(Storage<ItemVariant> storage) {
        this.storage = storage;
    }

    /** The slots, or null if the storage does not have any which can be used one by one */
    @SuppressWarnings("unchecked")
    private List<SingleSlotStorage<ItemVariant>> slots() {
        //? if >=1.19.4 {
        return storage instanceof SlottedStorage<ItemVariant> slotted ? slotted.getSlots() : null;
        //?} else {
        /*if (storage instanceof InventoryStorage inventory) {
            return inventory.getSlots();
        }
        if (storage instanceof CombinedStorage<?, ?> combined && combined.parts.stream().allMatch(part -> part instanceof SingleSlotStorage)) {
            return (List<SingleSlotStorage<ItemVariant>>) combined.parts;
        }
        return null;
        *///?}
    }

    private StorageView<ItemVariant> view(int slot) {
        List<? extends StorageView<ItemVariant>> views = slots();
        if (views == null) {
            views = StorageFluidHandler.views(storage);
        }
        return slot < views.size() ? views.get(slot) : null;
    }

    private Storage<ItemVariant> target(int slot) {
        List<SingleSlotStorage<ItemVariant>> slots = slots();
        return slots != null ? slots.get(slot) : storage;
    }

    @Override
    public int getSlots() {
        List<SingleSlotStorage<ItemVariant>> slots = slots();
        // One slot is always needed to be able to insert something
        return slots != null ? slots.size() : Math.max(1, StorageFluidHandler.views(storage).size());
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        StorageView<ItemVariant> view = view(slot);
        return view == null || view.isResourceBlank() || view.getAmount() <= 0
               ? ItemStack.EMPTY
               : view.getResource().toStack((int) Math.min(Integer.MAX_VALUE, view.getAmount()));
    }

    @Override
    public void setStackInSlot(int slot, ItemStack stack) {
        StorageView<ItemVariant> view = view(slot);
        try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            if (view != null && !view.isResourceBlank() && view.getAmount() > 0) {
                long amount = view.getAmount();
                if (view.extract(view.getResource(), amount, transaction) != amount) {
                    return;
                }
            }
            if (!stack.isEmpty() && target(slot).insert(ItemVariant.of(stack), stack.getCount(), transaction) != stack.getCount()) {
                return;
            }
            transaction.commit();
        }
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            int inserted = (int) target(slot).insert(ItemVariant.of(stack), stack.getCount(), transaction);
            if (!simulate) {
                transaction.commit();
            }
            return inserted == stack.getCount() ? ItemStack.EMPTY : Stacks.withCount(stack, stack.getCount() - inserted);
        }
    }

    @Override
    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        StorageView<ItemVariant> view = view(slot);
        if (amount <= 0 || view == null || view.isResourceBlank()) {
            return ItemStack.EMPTY;
        }
        ItemVariant resource = view.getResource();
        try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            int extracted = (int) view.extract(resource, Math.min(amount, resource.toStack().getMaxStackSize()), transaction);
            if (!simulate) {
                transaction.commit();
            }
            return extracted == 0 ? ItemStack.EMPTY : resource.toStack(extracted);
        }
    }

    @Override
    public int getSlotLimit(int slot) {
        StorageView<ItemVariant> view = view(slot);
        return view == null ? 64 : (int) Math.min(Integer.MAX_VALUE, view.getCapacity());
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return insertItem(slot, Stacks.withCount(stack, 1), true).isEmpty();
    }
}
