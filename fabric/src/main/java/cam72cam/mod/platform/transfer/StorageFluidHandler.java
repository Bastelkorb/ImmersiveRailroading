package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.fluid.FluidStack;
import cam72cam.mod.platform.fluid.IFluidHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;

import static cam72cam.mod.platform.transfer.FluidHandlerStorage.DROPLETS_PER_MB;
import static cam72cam.mod.platform.transfer.FluidHandlerStorage.toMilliBuckets;

/**
 * Tanks of a foreign block or item.
 * Only whole milli buckets are moved: an amount which is refused or rounded down on the other side is never lost.
 */
public class StorageFluidHandler implements IFluidHandler {
    private final Storage<FluidVariant> storage;

    public StorageFluidHandler(Storage<FluidVariant> storage) {
        this.storage = storage;
    }

    protected Storage<FluidVariant> storage() {
        return storage;
    }

    private List<StorageView<FluidVariant>> views() {
        return views(storage());
    }

    static <T> List<StorageView<T>> views(Storage<T> storage) {
        List<StorageView<T>> views = new ArrayList<>();
        if (storage != null) {
            //? if >=1.19 {
            storage.forEach(views::add);
            //?} else {
            /*try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
                storage.iterable(transaction).forEach(views::add);
            }
            *///?}
        }
        return views;
    }

    @Override
    public int getTanks() {
        return Math.max(1, views().size());
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        List<StorageView<FluidVariant>> views = views();
        return tank < views.size() && !views.get(tank).isResourceBlank()
               ? new FluidStack(views.get(tank).getResource(), toMilliBuckets(views.get(tank).getAmount()))
               : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        List<StorageView<FluidVariant>> views = views();
        // Empty containers, like buckets, do not have any view
        return tank < views.size() ? toMilliBuckets(views.get(tank).getCapacity()) : 1000;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        if (stack.isEmpty() || storage() == null) {
            return false;
        }
        if (getFluidInTank(tank).isSameFluid(stack)) {
            return true;
        }
        try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
            return storage().insert(stack.getVariant(), Long.MAX_VALUE, transaction) > 0;
        }
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return resource.isEmpty() ? 0 : move(resource.getVariant(), resource.getAmount(), action, true);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) {
            return FluidStack.EMPTY;
        }
        int moved = move(resource.getVariant(), resource.getAmount(), action, false);
        return moved == 0 ? FluidStack.EMPTY : resource.withAmount(moved);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (int i = 0; i < getTanks(); i++) {
            FluidStack drained = drain(getFluidInTank(i).withAmount(maxDrain), action);
            if (!drained.isEmpty()) {
                return drained;
            }
        }
        return FluidStack.EMPTY;
    }

    private int move(FluidVariant variant, int milliBuckets, FluidAction action, boolean insert) {
        Storage<FluidVariant> storage = storage();
        if (storage == null) {
            return 0;
        }
        long wanted = milliBuckets * DROPLETS_PER_MB;
        // The second attempt is needed if the storage moves an amount that is not a multiple of a milli bucket
        for (int attempt = 0; attempt < 2 && wanted > 0; attempt++) {
            try (Transaction transaction = Transaction.openNested(Transaction.getCurrentUnsafe())) {
                long moved = insert ? storage.insert(variant, wanted, transaction) : storage.extract(variant, wanted, transaction);
                if (moved % DROPLETS_PER_MB == 0) {
                    if (action.execute()) {
                        transaction.commit();
                    }
                    return toMilliBuckets(moved);
                }
                wanted = moved - moved % DROPLETS_PER_MB;
            }
        }
        return 0;
    }
}
