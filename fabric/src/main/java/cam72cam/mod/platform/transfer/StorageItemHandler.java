package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.item.IItemHandlerModifiable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.SlottedStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Inventory of a foreign block (chests, machines...) */
public final class StorageItemHandler implements IItemHandlerModifiable {
    private final Storage<ItemVariant> storage;

    public StorageItemHandler(Storage<ItemVariant> storage) {
        this.storage = storage;
    }

    private StorageView<ItemVariant> view(int slot) {
        if (storage instanceof SlottedStorage<ItemVariant> slotted) {
            return slot < slotted.getSlotCount() ? slotted.getSlot(slot) : null;
        }
        List<StorageView<ItemVariant>> views = new ArrayList<>();
        storage.forEach(views::add);
        return slot < views.size() ? views.get(slot) : null;
    }

    private Storage<ItemVariant> target(int slot) {
        return storage instanceof SlottedStorage<ItemVariant> slotted ? slotted.getSlot(slot) : storage;
    }

    @Override
    public int getSlots() {
        if (storage instanceof SlottedStorage<ItemVariant> slotted) {
            return slotted.getSlotCount();
        }
        int count = 0;
        for (StorageView<ItemVariant> ignored : storage) {
            count++;
        }
        // One slot is always needed to be able to insert something
        return Math.max(1, count);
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
            return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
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
        return insertItem(slot, stack.copyWithCount(1), true).isEmpty();
    }
}
