package cam72cam.mod.platform.item;

import net.minecraft.world.item.ItemStack;

/** Slot based item storage which allows to overwrite slots */
public interface IItemHandlerModifiable extends IItemHandler {
    void setStackInSlot(int slot, ItemStack stack);
}
