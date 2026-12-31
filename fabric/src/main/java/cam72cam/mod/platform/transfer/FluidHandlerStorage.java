package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.fluid.FluidStack;
import cam72cam.mod.platform.fluid.IFluidHandler;
import cam72cam.mod.platform.fluid.IFluidHandler.FluidAction;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SingleSlotStorage;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;

/**
 * Makes one of our (single) tanks accessible for the pipes, pumps... of other mods.
 * Fabric counts in droplets, we only move whole milli buckets.
 */
public final class FluidHandlerStorage extends SnapshotParticipant<FluidStack> implements SingleSlotStorage<FluidVariant> {
    public static final long DROPLETS_PER_MB = FluidConstants.BUCKET / 1000;

    private final IFluidHandler handler;

    public FluidHandlerStorage(IFluidHandler handler) {
        this.handler = handler;
    }

    static int toMilliBuckets(long droplets) {
        return (int) Math.min(Integer.MAX_VALUE, droplets / DROPLETS_PER_MB);
    }

    @Override
    public long insert(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        FluidStack offered = new FluidStack(resource, toMilliBuckets(maxAmount));
        if (offered.isEmpty() || !handler.isFluidValid(0, offered) || handler.fill(offered, FluidAction.SIMULATE) <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        return handler.fill(offered, FluidAction.EXECUTE) * DROPLETS_PER_MB;
    }

    @Override
    public long extract(FluidVariant resource, long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notBlankNotNegative(resource, maxAmount);
        FluidStack wanted = new FluidStack(resource, toMilliBuckets(maxAmount));
        if (wanted.isEmpty() || handler.drain(wanted, FluidAction.SIMULATE).isEmpty()) {
            return 0;
        }
        updateSnapshots(transaction);
        return handler.drain(wanted, FluidAction.EXECUTE).getAmount() * DROPLETS_PER_MB;
    }

    @Override
    public boolean isResourceBlank() {
        return handler.getFluidInTank(0).isEmpty();
    }

    @Override
    public FluidVariant getResource() {
        return handler.getFluidInTank(0).getVariant();
    }

    @Override
    public long getAmount() {
        return handler.getFluidInTank(0).getAmount() * DROPLETS_PER_MB;
    }

    @Override
    public long getCapacity() {
        return handler.getTankCapacity(0) * DROPLETS_PER_MB;
    }

    @Override
    protected FluidStack createSnapshot() {
        return handler.getFluidInTank(0);
    }

    @Override
    protected void readSnapshot(FluidStack snapshot) {
        FluidStack current = handler.getFluidInTank(0);
        if (current.isSameFluid(snapshot) && current.getAmount() < snapshot.getAmount()) {
            handler.fill(snapshot.withAmount(snapshot.getAmount() - current.getAmount()), FluidAction.EXECUTE);
        } else {
            int keep = current.isSameFluid(snapshot) ? snapshot.getAmount() : 0;
            if (current.getAmount() > keep) {
                handler.drain(current.withAmount(current.getAmount() - keep), FluidAction.EXECUTE);
            }
            if (keep == 0 && !snapshot.isEmpty()) {
                handler.fill(snapshot, FluidAction.EXECUTE);
            }
        }
    }
}
