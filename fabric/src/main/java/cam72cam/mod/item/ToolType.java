package cam72cam.mod.item;

//? if >=1.19.4 {
import net.minecraft.tags.ItemTags;
//?} else {
/*import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
*///?}
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;

/** What class a tool fits into */
public enum ToolType {
    PICKAXE("pickaxe_dig", PickaxeItem.class, /*? if >=1.19.4 {*/ItemTags.PICKAXES/*?} else {*//*cam72cam.mod.platform.item.Tags.item(new ResourceLocation("c", "pickaxes"))*//*?}*/),
    AXE("axe_dig", AxeItem.class, /*? if >=1.19.4 {*/ItemTags.AXES/*?} else {*//*cam72cam.mod.platform.item.Tags.item(new ResourceLocation("c", "axes"))*//*?}*/),
    SHOVEL("shovel_dig", ShovelItem.class, /*? if >=1.19.4 {*/ItemTags.SHOVELS/*?} else {*//*cam72cam.mod.platform.item.Tags.item(new ResourceLocation("c", "shovels"))*//*?}*/),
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
        return type.isInstance(stack.getItem()) || cam72cam.mod.platform.item.Tags.contains(tag, stack);
    }

    public String toString() {
        return name;
    }
}
