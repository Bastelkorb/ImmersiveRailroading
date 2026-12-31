package cam72cam.mod.platform.transfer;

import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.platform.energy.IEnergyStorage;
import cam72cam.mod.platform.fluid.IFluidHandler;
import cam72cam.mod.platform.item.IItemHandlerModifiable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * Connects the storages of our blocks with the ones of the rest of the world.
 * Fabric has no common interface for that before 1.16. Items go through the inventories of Minecraft, which everything
 * understands. There is nothing like that for fluids, so only the tanks of this mod know each other.
 */
public final class BlockStorages {
    private BlockStorages() {
    }

    /** Offer the storages of the block's tile entity to other mods */
    public static void expose(Block block) {
        // The blocks answer to WorldlyContainerHolder themselves
    }

    /** @return the items of one of our blocks for hoppers and other mods, null if it has none */
    public static WorldlyContainer container(BlockEntity entity) {
        if (!(entity instanceof TileEntity)) {
            return null;
        }
        IItemHandlerModifiable[] sides = new IItemHandlerModifiable[Direction.values().length];
        boolean any = false;
        for (Direction side : Direction.values()) {
            sides[side.ordinal()] = ((TileEntity) entity).getItemHandler(side);
            any |= sides[side.ordinal()] != null;
        }
        return any ? new HandlerContainer(entity, sides) : null;
    }

    public static IItemHandlerModifiable findItems(Level level, BlockPos pos, Direction side) {
        BlockEntity entity = level.getBlockEntity(pos);
        if (entity instanceof TileEntity) {
            return ((TileEntity) entity).getItemHandler(side);
        }
        Container container = HopperBlockEntity.getContainerAt(level, pos);
        return container == null ? null : new StorageItemHandler(container, side);
    }

    public static IFluidHandler findFluids(Level level, BlockPos pos, Direction side) {
        BlockEntity entity = level.getBlockEntity(pos);
        return entity instanceof TileEntity ? ((TileEntity) entity).getFluidHandler(side) : null;
    }
}
