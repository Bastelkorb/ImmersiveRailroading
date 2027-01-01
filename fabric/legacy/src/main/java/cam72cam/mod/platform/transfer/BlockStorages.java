package cam72cam.mod.platform.transfer;

import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.platform.fluid.IFluidHandler;
import cam72cam.mod.platform.item.IItemHandlerModifiable;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;

/**
 * Connects the storages of our blocks with the ones of the rest of the world.
 * Fabric has no common interface for that in this version. Items go through the inventories of Minecraft, which
 * everything understands. There is nothing like that for fluids, so only the tanks of this mod know each other.
 */
public final class BlockStorages {
    private BlockStorages() {
    }

    /** @return the items of one of our blocks for hoppers and other mods, null if it has none */
    public static SidedInventory container(BlockEntity entity) {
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

    public static IItemHandlerModifiable findItems(World world, BlockPos pos, Direction side) {
        BlockEntity entity = world.getBlockEntity(pos);
        if (entity instanceof TileEntity) {
            return ((TileEntity) entity).getItemHandler(side);
        }
        Inventory container = HopperBlockEntity.getInventoryAt(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        return container == null ? null : new StorageItemHandler(container, side);
    }

    public static IFluidHandler findFluids(World world, BlockPos pos, Direction side) {
        BlockEntity entity = world.getBlockEntity(pos);
        return entity instanceof TileEntity ? ((TileEntity) entity).getFluidHandler(side) : null;
    }
}
