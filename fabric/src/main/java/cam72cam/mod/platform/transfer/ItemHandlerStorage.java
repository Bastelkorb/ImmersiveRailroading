package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.item.IItemHandlerModifiable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
//? if >=1.19.4 {
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedSlottedStorage;
//?} else {
/*import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
*///?}
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.stream.IntStream;

/** Makes one of our inventories accessible for the pipes, hoppers... of other mods */
public final class ItemHandlerStorage extends /*? if >=1.19.4 {*/CombinedSlottedStorage/*?} else {*//*CombinedStorage*//*?}*/<ItemVariant, SingleSlotStorage<ItemVariant>> {
    public ItemHandlerStorage(IItemHandlerModifiable handler) {
        super(slots(handler));
    }

    private static List<SingleSlotStorage<ItemVariant>> slots(IItemHandlerModifiable handler) {
        return IntStream.range(0, handler.getSlots()).<SingleSlotStorage<ItemVariant>>mapToObj(i -> new Slot(handler, i)).toList();
    }

    private static final class Slot extends SnapshotParticipant<ItemStack> implements SingleSlotStorage<ItemVariant> {
        private final IItemHandlerModifiable handler;
        private final int slot;

        private Slot(IItemHandlerModifiable handler, int slot) {
            this.handler = handler;
            this.slot = slot;
        }

        @Override
        public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            int offered = (int) Math.min(maxAmount, resource.toStack().getMaxStackSize());
            if (offered == 0) {
                return 0;
            }
            if (handler.insertItem(slot, resource.toStack(offered), true).getCount() == offered) {
                return 0;
            }
            updateSnapshots(transaction);
            return offered - handler.insertItem(slot, resource.toStack(offered), false).getCount();
        }

        @Override
        public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
            StoragePreconditions.notBlankNotNegative(resource, maxAmount);
            int wanted = (int) Math.min(maxAmount, Integer.MAX_VALUE);
            if (wanted == 0 || !resource.matches(handler.getStackInSlot(slot)) || handler.extractItem(slot, wanted, true).isEmpty()) {
                return 0;
            }
            updateSnapshots(transaction);
            return handler.extractItem(slot, wanted, false).getCount();
        }

        @Override
        public boolean isResourceBlank() {
            return handler.getStackInSlot(slot).isEmpty();
        }

        @Override
        public ItemVariant getResource() {
            return ItemVariant.of(handler.getStackInSlot(slot));
        }

        @Override
        public long getAmount() {
            return handler.getStackInSlot(slot).getCount();
        }

        @Override
        public long getCapacity() {
            ItemStack stack = handler.getStackInSlot(slot);
            int limit = handler.getSlotLimit(slot);
            return stack.isEmpty() ? limit : Math.min(limit, stack.getMaxStackSize());
        }

        @Override
        protected ItemStack createSnapshot() {
            return handler.getStackInSlot(slot).copy();
        }

        @Override
        protected void readSnapshot(ItemStack snapshot) {
            // Slot filters may refuse to set some stacks (like the empty one), taking out what was inserted always works
            ItemStack current = handler.getStackInSlot(slot);
            int surplus = snapshot.isEmpty() ? current.getCount()
                                             : ItemStack./*? if >=1.20.5 {*/isSameItemSameComponents/*?} else {*//*isSameItemSameTags*//*?}*/(current, snapshot) ? current.getCount() - snapshot.getCount() : 0;
            while (surplus > 0) {
                int removed = handler.extractItem(slot, surplus, false).getCount();
                if (removed == 0) {
                    break;
                }
                surplus -= removed;
            }
            if (!ItemStack.matches(handler.getStackInSlot(slot), snapshot)) {
                handler.setStackInSlot(slot, snapshot);
            }
        }
    }
}
