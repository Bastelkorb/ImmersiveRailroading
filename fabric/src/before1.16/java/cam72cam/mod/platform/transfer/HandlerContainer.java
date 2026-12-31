package cam72cam.mod.platform.transfer;

import cam72cam.mod.platform.item.IItemHandlerModifiable;
import cam72cam.mod.platform.item.Stacks;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.Map;

/** Makes the inventories of one of our blocks accessible for hoppers and other mods. The slots of all sides follow each other. */
final class HandlerContainer implements WorldlyContainer {
    private final BlockEntity entity;
    private final IItemHandlerModifiable[] sides;
    private final int[] starts;
    /** What has been handed out, and how it looked then */
    private final Map<Integer, ItemStack[]> views = new HashMap<>();

    HandlerContainer(BlockEntity entity, IItemHandlerModifiable[] sides) {
        this.entity = entity;
        this.sides = sides;
        this.starts = new int[sides.length + 1];
        for (int i = 0; i < sides.length; i++) {
            starts[i + 1] = starts[i] + (sides[i] == null ? 0 : sides[i].getSlots());
        }
    }

    private int side(int slot) {
        int side = 0;
        while (slot >= starts[side + 1]) {
            side++;
        }
        return side;
    }

    @Override
    public int[] getSlotsForFace(Direction direction) {
        int[] slots = new int[starts[direction.ordinal() + 1] - starts[direction.ordinal()]];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = starts[direction.ordinal()] + i;
        }
        return slots;
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction direction) {
        return canPlaceItem(slot, stack);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        int side = side(slot);
        return sides[side].insertItem(slot - starts[side], Stacks.withCount(stack, 1), true).isEmpty();
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction direction) {
        int side = side(slot);
        return !sides[side].extractItem(slot - starts[side], 1, true).isEmpty();
    }

    @Override
    public int getContainerSize() {
        return starts[sides.length];
    }

    @Override
    public boolean isEmpty() {
        for (int slot = 0; slot < getContainerSize(); slot++) {
            if (!getItem(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Hoppers change the size of this stack in place and only call {@link #setChanged()} afterwards.
     * Our inventories have to know which slot was changed, so this is a copy, which is written back then.
     */
    @Override
    public ItemStack getItem(int slot) {
        int side = side(slot);
        ItemStack stack = sides[side].getStackInSlot(slot - starts[side]);
        if (stack.isEmpty()) {
            views.remove(slot);
            return ItemStack.EMPTY;
        }
        ItemStack view = stack.copy();
        views.put(slot, new ItemStack[]{view, stack.copy()});
        return view;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        views.remove(slot);
        int side = side(slot);
        return sides[side].extractItem(slot - starts[side], amount, false);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, Integer.MAX_VALUE);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        views.remove(slot);
        int side = side(slot);
        sides[side].setStackInSlot(slot - starts[side], stack);
    }

    @Override
    public void setChanged() {
        new HashMap<>(views).forEach((slot, view) -> {
            if (!ItemStack.matches(view[0], view[1])) {
                setItem(slot, view[0]);
            }
        });
        entity.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return !entity.isRemoved();
    }

    @Override
    public void clearContent() {
        for (int slot = 0; slot < getContainerSize(); slot++) {
            setItem(slot, ItemStack.EMPTY);
        }
    }
}
