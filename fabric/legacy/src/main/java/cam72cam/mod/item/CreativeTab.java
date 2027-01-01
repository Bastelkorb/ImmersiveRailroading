package cam72cam.mod.item;

import java.util.function.Supplier;
import net.legacyfabric.fabric.impl.item.group.ItemGroupExtensions;
import net.minecraft.item.itemgroup.ItemGroup;

/** Creates/Registers a creative tab for custom items */
public class CreativeTab {
    public ItemGroup internal;

    // TODO expose existing creative tabs as constants to be used by mods

    /** */
    public CreativeTab(String label, Supplier<ItemStack> stack) {
        // The game only has room for its own ones
        ((ItemGroupExtensions) ItemGroup.BUILDING_BLOCKS).fabric_expandArray();
        internal = new ItemGroup(ItemGroup.itemGroups.length - 1, label) {
            @Override
            public net.minecraft.item.ItemStack method_13647() {
                return stack.get().internal;
            }
        };
    }

    /** Wraps minecraft's tabs, don't use directly */
    public CreativeTab(ItemGroup tab) {
        this.internal = tab;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CreativeTab && ((CreativeTab)o).internal == this.internal;
    }
}
