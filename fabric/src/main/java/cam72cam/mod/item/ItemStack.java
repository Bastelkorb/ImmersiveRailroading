package cam72cam.mod.item;

import net.minecraft.server.level.ServerPlayer;
import cam72cam.mod.platform.transfer.ContainerFluidHandler;
//? if <1.21.4
import net.fabricmc.fabric.api.registry.FuelRegistry;
import cam72cam.mod.entity.Player;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.util.RegistryUtil;
//? if >=1.20.5
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
//? if >=1.20.5
import net.minecraft.world.item.component.CustomData;
import org.jetbrains.annotations.ApiStatus;

import java.util.HashMap;
import java.util.function.Supplier;

/** Wrapper around Minecraft ItemStack (Item, count, NBT) */
public class ItemStack {
    public static final ItemStack EMPTY = new ItemStack(net.minecraft.world.item.ItemStack.EMPTY);

    /** What {@link #internalLazy} is made of */
    private final Supplier<net.minecraft.world.item.Item> item;
    private final int count;
    private net.minecraft.world.item.ItemStack internalLazy;

    /** Wrap Minecraft ItemStack.  Do not use directly */
    public ItemStack(net.minecraft.world.item.ItemStack internal) {
        this.internalLazy = internal;
        this.item = null;
        this.count = 0;
    }

    /** Of an item that can be registered already but not used yet, as its components are only known with a world (26.1) */
    public ItemStack(net.minecraft.world.item.Item item) {
        this.item = () -> item;
        this.count = 1;
    }

    /** Deserialize from tag */
    public ItemStack(TagCompound nbt) {
        //? if >=1.20.5 {
        this(cam72cam.mod.platform.Nbt.readStack(RegistryUtil.getRegistry(),
                                                 (nbt.hasKey("id") && nbt.getString("id").equals("minecraft:air")) ? new CompoundTag() : nbt.internal));
        if (nbt.hasKey("tag")) {
            CompoundTag merged = getTagCompound().internal.merge(nbt.get("tag").internal);
            internal().set(DataComponents.CUSTOM_DATA, CustomData.of(merged));
        }
        //?} else {
        /*this(net.minecraft.world.item.ItemStack.of(nbt.internal));
        *///?}
    }

    /** Construct from customItem */
    public ItemStack(CustomItem item, int i) {
        this.item = () -> item.internal;
        this.count = i;
    }

    @Deprecated
    public ItemStack(String item, int i, int meta) {
        this(new net.minecraft.world.item.ItemStack(BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.tryParse(item)), i));
    }

    public net.minecraft.world.item.ItemStack internal() {
        if (internalLazy == null) {
            net.minecraft.world.item.Item known = item.get();
            internalLazy = known == null ?
                    net.minecraft.world.item.ItemStack.EMPTY : //1.20.1 (-2) This will break things...
                    new net.minecraft.world.item.ItemStack(known, count);
        }
        return internalLazy;
    }

    //? if >=26.1 {
    /*/^* What recipes result in, can be made before the stack itself ^/
    net.minecraft.world.item.ItemStackTemplate template() {
        return internalLazy == null
               ? new net.minecraft.world.item.ItemStackTemplate(item(), count)
               : net.minecraft.world.item.ItemStackTemplate.fromNonEmptyStack(internalLazy);
    }
    *///?}

    /** Known before the stack itself can be made */
    public net.minecraft.world.item.Item item() {
        net.minecraft.world.item.Item known = internalLazy == null ? item.get() : internalLazy.getItem();
        return known == null ? net.minecraft.world.item.Items.AIR : known;
    }

    /**
     * Tag attached to this stack, changes are applied to the stack.
     * A missing one is only attached with the first value, as stacks with an empty tag do not stack with those without.
     */
    public TagCompound getTagCompound() {
        //? if >=1.20.5 {
        CustomData customData = internal().get(DataComponents.CUSTOM_DATA);
        return new TagCompound(customData == null ? new DetachedTag(internal()).tag : unsafe(customData));
        //?} else {
        /*CompoundTag tag = internal().getTag();
        return new TagCompound(tag == null ? new DetachedTag(internal()).tag : tag);
        *///?}
    }

    /** Tag attached to this stack */
    public void setTagCompound(TagCompound data) {
        //? if >=1.20.5 {
        if (data.internal.isEmpty()) {
            internal().remove(DataComponents.CUSTOM_DATA);
        } else {
            internal().set(DataComponents.CUSTOM_DATA, CustomData.of(data.internal));
        }
        //?} else {
        /*internal().setTag(data.internal.isEmpty() ? null : data.internal.copy());
        *///?}
    }

    //? if >=1.20.5 {
    /** The tag itself instead of a copy */
    private static CompoundTag unsafe(CustomData data) {
        return data./*? if >=1.21.11 {*//*tag*//*?} else {*/getUnsafe()/*?}*/;
    }
    //?}

    private static class DetachedTag extends HashMap<String, Tag> {
        private final CompoundTag tag = new CompoundTag(/*? if >=1.15 {*/this/*?}*/);
        private transient net.minecraft.world.item.ItemStack stack;

        private DetachedTag(net.minecraft.world.item.ItemStack stack) {
            //? if <1.15
            /*tag.tags = this;*/
            this.stack = stack;
        }

        @Override
        public Tag put(String key, Tag value) {
            if (stack != null) {
                //? if >=1.20.5 {
                stack.set(DataComponents.CUSTOM_DATA, new CustomData(tag));
                //?} else {
                /*stack.setTag(tag);
                *///?}
                stack = null;
            }
            return super.put(key, value);
        }
    }

    public ItemStack copy() {
        ItemStack stack = new ItemStack(internal().copy());
        //? if >=1.20.5 {
        CustomData customData = internal().get(DataComponents.CUSTOM_DATA);
        if (customData != null) {
            //We want a deep copy here
            stack.setTagCompound(new TagCompound(unsafe(customData)));
        }
        //?}
        return stack;
    }

    /** Serialize */
    public TagCompound toTag() {
        if (internal().isEmpty()) {
            return new TagCompound();
        }
        //? if >=1.20.5 {
        return new TagCompound(cam72cam.mod.platform.Nbt.writeStack(RegistryUtil.getRegistry(), internal(), new CompoundTag()));
        //?} else {
        /*return new TagCompound(internal().save(new CompoundTag()));
        *///?}
    }

    /** Items in this stack */
    public int getCount() {
        return internal().getCount();
    }

    /** Set the items in this stack */
    public void setCount(int count) {
        internal().setCount(count);
    }

    /** Human readable name */
    public String getDisplayName() {
        return internal().getHoverName().getString();
    }

    /** Is count zero? */
    public boolean isEmpty() {
        return internalLazy == null ? count <= 0 || item() == net.minecraft.world.item.Items.AIR : internalLazy.isEmpty();
    }

    /** Reduce stack size by i */
    public void shrink(int i) {
        internal().shrink(i);
    }

    /** Compares: item, count, damage, data */
    @Override
    public boolean equals(Object other) {
        return other instanceof ItemStack && net.minecraft.world.item.ItemStack.matches(internal(), ((ItemStack)other).internal());
    }

    /** Compares: item, damage */
    public boolean is(ItemStack stack) {
        return net.minecraft.world.item.ItemStack./*? if >=1.20 {*/isSameItem/*?} else {*//*isSame*//*?}*/(internal(), stack.internal());
    }

    public boolean is(Fuzzy fuzzy) {
        return fuzzy.matches(this);
    }

    public boolean is(CustomItem item) {
        return item.internal == item();
    }

    /** Is a bucket or similar item */
    public boolean isFluidContainer() {
        return ContainerFluidHandler.of(internal()) != null;
    }

    /** Can be burnt in a furnace */
    public boolean isFlammable() {
        return getBurnTime() != 0;
    }

    /** Ticks item will burn in a furnace (Make sure you multiply by count to get total burn time) */
    public int getBurnTime() {
        //? if >=26.3 {
        /*return isEmpty() ? 0 : RegistryUtil.burnTime(internal());
        *///?} else if >=1.21.4 {
        /*net.minecraft.world.level.block.entity.FuelValues fuel = RegistryUtil.fuelValues();
        return fuel == null || isEmpty() ? 0 : fuel.burnDuration(internal());
        *///?} else {
        Integer burnTime = isEmpty() ? null : FuelRegistry.INSTANCE.get(internal().getItem());
        return burnTime == null ? 0 : burnTime;
        //?}
    }

    /** Max count of the stack */
    public int getLimit() {
        return internal().getMaxStackSize();
    }

    /** Is the item this type of tool? */
    public boolean isValidTool(ToolType tool) {
        return tool.matches(internal());
    }

    @Override
    public String toString() {
        return internal().toString();
    }

    /** Increase the damage counter on the item by the player */
    public void damageItem(int i, Player player) {
        if (player.internal instanceof ServerPlayer serverPlayer) {
            //? if >=1.21 {
            internal().hurtAndBreak(i, serverPlayer./*? if >=1.21.11 {*//*level*//*?} else {*/serverLevel/*?}*/(), serverPlayer, (s) -> {});
            //?} else if >=1.20.5 {
            /*internal().hurtAndBreak(i, serverPlayer.getRandom(), serverPlayer, () -> {});
            *///?} else {
            /*internal().hurtAndBreak(i, serverPlayer, (s) -> {});
            *///?}
        }
    }

    /**
     * Return the remainder that should be left in inventory when this stack's content is consumed, or {@link ItemStack#EMPTY} if this item doesn't have anything to leave
     * <p>
     * Think about milk bucket when crafting cakes
     */
    public ItemStack getRemainder() {
        //? if >=26.1 {
        /*var template = internal().getCraftingRemainder();
        net.minecraft.world.item.ItemStack remainder = template == null ? net.minecraft.world.item.ItemStack.EMPTY : template.create();
        *///?} else if >=1.18.2 {
        net.minecraft.world.item.ItemStack remainder = internal().getRecipeRemainder();
        //?} else {
        /*net.minecraft.world.item.ItemStack remainder = new net.minecraft.world.item.ItemStack(internal().getItem().getCraftingRemainingItem());
        *///?}
        return remainder.isEmpty() ? EMPTY : new ItemStack(remainder);
    }

    /** Completely null out the tag compound */
    @ApiStatus.Internal
    public void clearTagCompound() {
        //? if >=1.20.5 {
        internal().set(DataComponents.CUSTOM_DATA, null);
        //?} else {
        /*internal().setTag(null);
        *///?}
    }
}
