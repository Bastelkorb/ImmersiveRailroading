package cam72cam.mod.platform.item;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Menu slot which shows a slot of an item handler */
public class SlotItemHandler extends Slot {
    private static final Container EMPTY = new SimpleContainer(0);

    private final IItemHandlerModifiable handler;
    //? if <1.17
    /*private final int containerSlot;*/

    public SlotItemHandler(IItemHandlerModifiable handler, int index, int x, int y) {
        super(EMPTY, index, x, y/*? if >=26.4 {*//*, Section.CONTAINER*//*?}*/);
        this.handler = handler;
        //? if <1.17
        /*this.containerSlot = index;*/
    }

    //? if <1.17 {
    /*private int getContainerSlot() {
        return containerSlot;
    }
    *///?}

    @Override
    public boolean mayPlace(ItemStack stack) {
        return !stack.isEmpty() && handler.isItemValid(getContainerSlot(), stack);
    }

    @Override
    public ItemStack getItem() {
        return handler.getStackInSlot(getContainerSlot());
    }

    @Override
    public void set(ItemStack stack) {
        handler.setStackInSlot(getContainerSlot(), stack);
        setChanged();
    }

    @Override
    public int getMaxStackSize() {
        return handler.getSlotLimit(getContainerSlot());
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        return Math.min(getMaxStackSize(), stack.getMaxStackSize());
    }

    @Override
    public boolean mayPickup(Player player) {
        return !handler.extractItem(getContainerSlot(), 1, true).isEmpty();
    }

    @Override
    public ItemStack remove(int amount) {
        return handler.extractItem(getContainerSlot(), amount, false);
    }
}
