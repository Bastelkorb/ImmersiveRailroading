package cam72cam.mod.platform.item;

import net.minecraft.world.item.ItemStack;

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
        //? if >=1.20.5 {
        return ItemStack.isSameItemSameComponents(a, b);
        //?} else if >=1.17 {
        /*return ItemStack.isSameItemSameTags(a, b);
        *///?} else {
        /*return ItemStack.isSame(a, b) && ItemStack.tagMatches(a, b);
        *///?}
    }
}
