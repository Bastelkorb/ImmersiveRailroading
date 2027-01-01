package cam72cam.mod.item;

import net.minecraft.item.AxeItem;
import net.minecraft.item.Item;
import net.minecraft.item.PickaxeItem;
import net.minecraft.item.ShovelItem;

/** What class a tool fits into */
public enum ToolType {
    PICKAXE("pickaxe", PickaxeItem.class),
    AXE("axe", AxeItem.class),
    SHOVEL("shovel", ShovelItem.class),
    ;
    private final String internal;
    private final Class<? extends Item> type;

    ToolType(String internal, Class<? extends Item> type) {
        this.internal = internal;
        this.type = type;
    }

    boolean matches(Item item) {
        return type.isInstance(item);
    }

    public String toString() {
        return this.internal;
    }
}
