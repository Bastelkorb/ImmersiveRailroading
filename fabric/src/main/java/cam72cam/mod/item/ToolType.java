package cam72cam.mod.item;

import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;

/** What class a tool fits into */
public enum ToolType {
    PICKAXE("pickaxe_dig", PickaxeItem.class, ItemTags.PICKAXES),
    AXE("axe_dig", AxeItem.class, ItemTags.AXES),
    SHOVEL("shovel_dig", ShovelItem.class, ItemTags.SHOVELS),
    ;

    private final String name;
    private final Class<? extends Item> type;
    private final TagKey<Item> tag;

    ToolType(String name, Class<? extends Item> type, TagKey<Item> tag) {
        this.name = name;
        this.type = type;
        this.tag = tag;
    }

    boolean matches(net.minecraft.world.item.ItemStack stack) {
        return type.isInstance(stack.getItem()) || stack.is(tag);
    }

    public String toString() {
        return name;
    }
}
