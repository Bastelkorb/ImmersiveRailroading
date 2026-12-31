package cam72cam.mod.platform.item;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

public final class Tags {
    private Tags() {
    }

    /** A tag that does not have to exist */
    public static TagKey<Item> item(ResourceLocation id) {
        //? if >=1.18.2 {
        return TagKey.create(Registries.ITEM, id);
        //?} else {
        /*return net.fabricmc.fabric.api.tag.TagFactory.ITEM.create(id);
        *///?}
    }
}
