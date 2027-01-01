package cam72cam.mod.item;

import cam72cam.mod.entity.Player;
import cam72cam.mod.serialization.TagCompound;
import net.minecraft.block.entity.FurnaceBlockEntity;
import net.minecraft.item.Item;
import net.minecraft.nbt.NbtCompound;
import cam72cam.mod.platform.transfer.ContainerFluidHandler;
import org.jetbrains.annotations.ApiStatus;

/** Wrapper around Minecraft ItemStack (Item, count, NBT) */
public class ItemStack {
    public static final ItemStack EMPTY = new ItemStack(net.minecraft.item.ItemStack.EMPTY);

    @ApiStatus.Internal
    public final net.minecraft.item.ItemStack internal;

    /** Wrap Minecraft ItemStack.  Do not use directly */
    public ItemStack(net.minecraft.item.ItemStack internal) {
        this.internal = internal;
    }

    /** Deserialize from tag */
    public ItemStack(TagCompound nbt) {
        this(new net.minecraft.item.ItemStack(nbt.internal));
    }

    /** Construct from customItem */
    public ItemStack(CustomItem item, int i) {
        this(new net.minecraft.item.ItemStack(item.internal, i));
    }

    @Deprecated
    public ItemStack(String item, int i, int meta) {
        this(new net.minecraft.item.ItemStack(Item.getFromId(item), i, meta));
    }

    /**
     * Tag attached to this stack, changes are applied to the stack.
     * A missing one is only attached with the first value, as stacks with an empty tag do not stack with those without.
     */
    public TagCompound getTagCompound() {
        NbtCompound tag = internal.getNbt();
        return new TagCompound(tag == null ? new DetachedTag(internal) : tag);
    }

    private static class DetachedTag extends NbtCompound {
        private net.minecraft.item.ItemStack stack;

        DetachedTag(net.minecraft.item.ItemStack stack) {
            this.stack = stack;
        }

        private void attach() {
            if (stack != null) {
                stack.setNbt(this);
                stack = null;
            }
        }

        @Override
        public void put(String key, net.minecraft.nbt.NbtElement value) {
            attach();
            super.put(key, value);
        }

        @Override
        public void putByte(String key, byte value) {
            attach();
            super.putByte(key, value);
        }

        @Override
        public void putShort(String key, short value) {
            attach();
            super.putShort(key, value);
        }

        @Override
        public void putInt(String key, int value) {
            attach();
            super.putInt(key, value);
        }

        @Override
        public void putLong(String key, long value) {
            attach();
            super.putLong(key, value);
        }

        @Override
        public void putFloat(String key, float value) {
            attach();
            super.putFloat(key, value);
        }

        @Override
        public void putDouble(String key, double value) {
            attach();
            super.putDouble(key, value);
        }

        @Override
        public void putString(String key, String value) {
            attach();
            super.putString(key, value);
        }

        @Override
        public void putByteArray(String key, byte[] value) {
            attach();
            super.putByteArray(key, value);
        }

        @Override
        public void putIntArray(String key, int[] value) {
            attach();
            super.putIntArray(key, value);
        }
    }

    /** Tag attached to this stack */
    public void setTagCompound(TagCompound data) {
        internal.setNbt(data.internal);
    }

    public ItemStack copy() {
        return new ItemStack(internal.copy());
    }

    /** Serialize */
    public TagCompound toTag() {
        return new TagCompound(internal.toNbt(new NbtCompound()));
    }

    /** Items in this stack */
    public int getCount() {
        return internal.getCount();
    }

    /** Set the items in this stack */
    public void setCount(int count) {
        internal.setCount(count);
    }

    /** Human readable name */
    public String getDisplayName() {
        return internal.getCustomName();
    }

    /** Is count zero? */
    public boolean isEmpty() {
        return internal.isEmpty();
    }

    /** Reduce stack size by i */
    public void shrink(int i) {
        internal.decrement(i);
    }

    /** Compares: item, damage */
    public boolean is(ItemStack stack) {
        return net.minecraft.item.ItemStack.equalsIgnoreNbt(internal, stack.internal);
    }

    public boolean is(Fuzzy fuzzy) {
        return fuzzy.matches(this);
    }

    public boolean is(CustomItem item) {
        return item.internal == this.internal.getItem();
    }

    /** Is a bucket or similar item */
    public boolean isFluidContainer() {
        return ContainerFluidHandler.of(internal) != null;
    }

    /** Can be burnt in a furnace */
    public boolean isFlammable() {
        return getBurnTime() != 0;
    }

    /** Ticks item will burn in a furnace (Make sure you multiply by count to get total burn time) */
    public int getBurnTime() {
        return FurnaceBlockEntity.getBurnTime(internal);
    }

    /** Max count of the stack */
    public int getLimit() {
        return internal.getMaxCount();
    }

    /** Is the item this type of tool? */
    public boolean isValidTool(ToolType tool) {
        return tool.matches(internal.getItem());
    }

    /** Increase the damage counter on the item by the player */
    public void damageItem(int i, Player player) {
        internal.damage(i, player.internal);
    }

    /**
     * Return the remainder that should be left in inventory when this stack's content is consumed, or {@link ItemStack#EMPTY} if this item doesn't have anything to leave
     * <p>
     * Think about milk bucket when crafting cakes
     */
    public ItemStack getRemainder() {
        if (internal.getItem().isFood()) {
            return new ItemStack(new net.minecraft.item.ItemStack(internal.getItem().getRecipeRemainder()));
        }
        return EMPTY;
    }

    /** Completely null out the tag compound */
    @ApiStatus.Internal
    public void clearTagCompound() {
        internal.setNbt(null);
    }

    @Override
    public String toString() {
        return internal.toString();
    }

    /** Compares: item, count, damage, data */
    @Override
    public boolean equals(Object other) {
        return other instanceof ItemStack && net.minecraft.item.ItemStack.equalsAll(internal, ((ItemStack)other).internal);
    }

}
