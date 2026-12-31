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
}
