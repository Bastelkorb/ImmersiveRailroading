package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.energy.IEnergyStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.StoragePreconditions;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import team.reborn.energy.api.EnergyStorage;

/** Makes one of our energy storages accessible for the cables, generators... of other mods */
public final class EnergyHandlerStorage extends SnapshotParticipant<Integer> implements EnergyStorage {
    private final IEnergyStorage handler;

    public EnergyHandlerStorage(IEnergyStorage handler) {
        this.handler = handler;
    }

    @Override
    public boolean supportsInsertion() {
        return handler.canReceive();
    }

    @Override
    public boolean supportsExtraction() {
        return handler.canExtract();
    }

    @Override
    public long insert(long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notNegative(maxAmount);
        int offered = (int) Math.min(Integer.MAX_VALUE, maxAmount);
        if (!handler.canReceive() || handler.receiveEnergy(offered, true) <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        return handler.receiveEnergy(offered, false);
    }

    @Override
    public long extract(long maxAmount, TransactionContext transaction) {
        StoragePreconditions.notNegative(maxAmount);
        int wanted = (int) Math.min(Integer.MAX_VALUE, maxAmount);
        if (!handler.canExtract() || handler.extractEnergy(wanted, true) <= 0) {
            return 0;
        }
        updateSnapshots(transaction);
        return handler.extractEnergy(wanted, false);
    }

    @Override
    public long getAmount() {
        return handler.getEnergyStored();
    }

    @Override
    public long getCapacity() {
        return handler.getMaxEnergyStored();
    }

    @Override
    protected Integer createSnapshot() {
        return handler.getEnergyStored();
    }

    @Override
    protected void readSnapshot(Integer snapshot) {
        int difference = snapshot - handler.getEnergyStored();
        if (difference > 0) {
            handler.receiveEnergy(difference, false);
        } else if (difference < 0) {
            handler.extractEnergy(-difference, false);
        }
    }
}
