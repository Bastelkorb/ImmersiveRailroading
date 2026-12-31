package cam72cam.mod.platform.energy;

/** Energy storage, one unit equals one unit of Team Reborn Energy */
public interface IEnergyStorage {
    /** @return received amount */
    int receiveEnergy(int maxReceive, boolean simulate);

    /** @return extracted amount */
    int extractEnergy(int maxExtract, boolean simulate);

    int getEnergyStored();

    int getMaxEnergyStored();

    boolean canExtract();

    boolean canReceive();
}
