package cam72cam.mod.platform.transfer;

import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.platform.energy.IEnergyStorage;
import cam72cam.mod.platform.fluid.IFluidHandler;
import cam72cam.mod.platform.item.IItemHandlerModifiable;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
//? if >=1.17
import team.reborn.energy.api.EnergyStorage;

/** Connects the storages of our blocks with the ones of the rest of the world */
public final class BlockStorages {
    private BlockStorages() {
    }

    /** Offer the storages of the block's tile entity to other mods */
    public static void expose(Block block) {
        ItemStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> {
            IItemHandlerModifiable handler = be instanceof TileEntity tile ? tile.getItemHandler(side) : null;
            return handler == null ? null : new ItemHandlerStorage(handler);
        }, block);
        FluidStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> {
            IFluidHandler handler = be instanceof TileEntity tile ? tile.getFluidHandler(side) : null;
            return handler == null ? null : new FluidHandlerStorage(handler);
        }, block);
        //? if >=1.17 {
        EnergyStorage.SIDED.registerForBlocks((level, pos, state, be, side) -> {
            IEnergyStorage handler = be instanceof TileEntity tile ? tile.getEnergyStorage(side) : null;
            return handler == null ? null : new EnergyHandlerStorage(handler);
        }, block);
        //?}
    }

    public static IItemHandlerModifiable findItems(Level level, BlockPos pos, Direction side) {
        if (level.getBlockEntity(pos) instanceof TileEntity tile) {
            return tile.getItemHandler(side);
        }
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        return storage == null ? null : new StorageItemHandler(storage);
    }

    public static IFluidHandler findFluids(Level level, BlockPos pos, Direction side) {
        if (level.getBlockEntity(pos) instanceof TileEntity tile) {
            return tile.getFluidHandler(side);
        }
        Storage<FluidVariant> storage = FluidStorage.SIDED.find(level, pos, side);
        return storage == null ? null : new StorageFluidHandler(storage);
    }
}
