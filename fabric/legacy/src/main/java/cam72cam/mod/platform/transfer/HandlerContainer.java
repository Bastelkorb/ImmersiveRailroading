package cam72cam.mod.platform.transfer;

import net.minecraft.text.Text;
import net.minecraft.text.TranslatableText;
import cam72cam.mod.platform.item.IItemHandlerModifiable;
import cam72cam.mod.platform.item.Stacks;
import net.minecraft.util.math.Direction;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.block.entity.BlockEntity;

import java.util.HashMap;
import java.util.Map;

/** Makes the inventories of one of our blocks accessible for hoppers and other mods. The slots of all sides follow each other. */
final class HandlerContainer implements SidedInventory {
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
    public int[] getAvailableSlots(Direction direction) {
        int[] slots = new int[starts[direction.ordinal() + 1] - starts[direction.ordinal()]];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = starts[direction.ordinal()] + i;
        }
        return slots;
    }

    @Override
    public boolean canInsertInvStack(int slot, ItemStack stack, Direction direction) {
        return isValidInvStack(slot, stack);
    }

    @Override
    public boolean isValidInvStack(int slot, ItemStack stack) {
        int side = side(slot);
        return sides[side].insertItem(slot - starts[side], Stacks.withCount(stack, 1), true).isEmpty();
    }

    @Override
    public boolean canExtractInvStack(int slot, ItemStack stack, Direction direction) {
        int side = side(slot);
        return !sides[side].extractItem(slot - starts[side], 1, true).isEmpty();
    }

    @Override
    public int getInvSize() {
        return starts[sides.length];
    }

    @Override
    public boolean isEmpty() {
        for (int slot = 0; slot < getInvSize(); slot++) {
            if (!getInvStack(slot).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Hoppers change the size of this stack in place and only call {@link #markDirty()} afterwards.
     * Our inventories have to know which slot was changed, so this is a copy, which is written back then.
     */
    @Override
    public ItemStack getInvStack(int slot) {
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
    public ItemStack takeInvStack(int slot, int amount) {
        views.remove(slot);
        int side = side(slot);
        return sides[side].extractItem(slot - starts[side], amount, false);
    }

    @Override
    public ItemStack removeInvStack(int slot) {
        return takeInvStack(slot, Integer.MAX_VALUE);
    }

    @Override
    public void setInvStack(int slot, ItemStack stack) {
        views.remove(slot);
        int side = side(slot);
        sides[side].setStackInSlot(slot - starts[side], stack);
    }

    @Override
    public void markDirty() {
        new HashMap<>(views).forEach((slot, view) -> {
            if (!ItemStack.equalsAll(view[0], view[1])) {
                setInvStack(slot, view[0]);
            }
        });
        entity.markDirty();
    }

    @Override
    public boolean canPlayerUseInv(PlayerEntity player) {
        return !entity.isRemoved();
    }

    @Override
    public void clear() {
        for (int slot = 0; slot < getInvSize(); slot++) {
            setInvStack(slot, ItemStack.EMPTY);
        }
    }

    @Override
    public int getInvMaxStackAmount() {
        return 64;
    }

    @Override
    public void onInvOpen(PlayerEntity player) {
    }

    @Override
    public void onInvClose(PlayerEntity player) {
    }

    /** Furnaces and the like use these for their progress */
    @Override
    public int getProperty(int key) {
        return 0;
    }

    @Override
    public void setProperty(int key, int value) {
    }

    @Override
    public int getProperties() {
        return 0;
    }

    @Override
    public String getTranslationKey() {
        return entity.getBlock().getTranslationKey() + ".name";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public Text getName() {
        return new TranslatableText(getTranslationKey());
    }
}
