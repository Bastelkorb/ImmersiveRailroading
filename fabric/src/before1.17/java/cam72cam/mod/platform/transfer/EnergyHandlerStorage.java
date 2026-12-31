package cam72cam.mod.platform.transfer;

import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.platform.energy.IEnergyStorage;
import net.minecraft.core.Direction;
import team.reborn.energy.Energy;
import team.reborn.energy.EnergySide;
import team.reborn.energy.EnergyStorage;
import team.reborn.energy.EnergyTier;

/** Makes the energy storages of our blocks accessible for the cables, generators... of other mods */
public final class EnergyHandlerStorage implements EnergyStorage {
    private final TileEntity tile;

    private EnergyHandlerStorage(TileEntity tile) {
        this.tile = tile;
    }

    public static void register() {
        Energy.registerHolder(object -> object instanceof TileEntity tile && find(tile, EnergySide.UNKNOWN) != null,
                              object -> new EnergyHandlerStorage((TileEntity) object));
    }

    private static IEnergyStorage find(TileEntity tile, EnergySide side) {
        if (side != EnergySide.UNKNOWN) {
            return tile.getEnergyStorage(Direction.values()[side.ordinal()]);
        }
        for (Direction direction : Direction.values()) {
            IEnergyStorage handler = tile.getEnergyStorage(direction);
            if (handler != null) {
                return handler;
            }
        }
        return tile.getEnergyStorage(null);
    }

    @Override
    public double getStored(EnergySide side) {
        IEnergyStorage handler = find(tile, side);
        return handler == null ? 0 : handler.getEnergyStored();
    }

    @Override
    public void setStored(double amount) {
        IEnergyStorage handler = find(tile, EnergySide.UNKNOWN);
        if (handler == null) {
            return;
        }
        int difference = (int) amount - handler.getEnergyStored();
        if (difference > 0) {
            handler.receiveEnergy(difference, false);
        } else if (difference < 0) {
            handler.extractEnergy(-difference, false);
        }
    }

    @Override
    public double getMaxStoredPower() {
        IEnergyStorage handler = find(tile, EnergySide.UNKNOWN);
        return handler == null ? 0 : handler.getMaxEnergyStored();
    }

    @Override
    public EnergyTier getTier() {
        return EnergyTier.INFINITE;
    }

    @Override
    public double getMaxInput(EnergySide side) {
        IEnergyStorage handler = find(tile, side);
        return handler != null && handler.canReceive() ? handler.receiveEnergy(Integer.MAX_VALUE, true) : 0;
    }

    @Override
    public double getMaxOutput(EnergySide side) {
        IEnergyStorage handler = find(tile, side);
        return handler != null && handler.canExtract() ? handler.extractEnergy(Integer.MAX_VALUE, true) : 0;
    }
}
