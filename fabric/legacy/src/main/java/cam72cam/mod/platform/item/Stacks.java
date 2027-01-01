package cam72cam.mod.platform.item;

import net.minecraft.item.ItemStack;

public final class Stacks {
    private Stacks() {
    }

    public static ItemStack withCount(ItemStack stack, int count) {
        if (stack.isEmpty()) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = stack.copy();
        copy.setCount(count);
        return copy;
    }

    /** Whether both would fit on the same stack, regardless of their size */
    public static boolean sameItemAndData(ItemStack a, ItemStack b) {
        return ItemStack.equalsIgnoreNbt(a, b) && ItemStack.equalsIgnoreDamage(a, b);
    }
}
