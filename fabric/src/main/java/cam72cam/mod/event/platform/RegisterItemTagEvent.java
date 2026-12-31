package cam72cam.mod.event.platform;

import cam72cam.mod.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
//? if >=1.19.3 {
import net.minecraft.tags.TagEntry;
//?}
import net.minecraft.tags.TagKey;
//? if >=1.19.3 {
import net.minecraft.tags.TagLoader;
//?}
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Fired when item tag datapacks are reloaded
 */
public class RegisterItemTagEvent {
    //? if >=1.19.3 {
    private final Map<ResourceLocation, List<TagLoader.EntryWithSource>> map;

    public RegisterItemTagEvent(Map<ResourceLocation, List<TagLoader.EntryWithSource>> map) {
        this.map = map;
    }

    public void registerTag(ResourceLocation ident, Collection<Item> includes) {
        for (Item include : includes) {
            registerTag(ident, include);
        }
    }

    public void registerTag(ResourceLocation ident, Item item) {
        List<TagLoader.EntryWithSource> builder = map.getOrDefault(ident, new ArrayList<>());
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(item);
        builder.add(new TagLoader.EntryWithSource(TagEntry.element(key), "universalmodcore_generated"));
        map.put(ident, builder);
    }

    public void registerTag(ResourceLocation ident, TagKey<Item> includes) {
        List<TagLoader.EntryWithSource> builder = map.getOrDefault(ident, new ArrayList<>());
        //Don't pass in direct tag reference
        builder.add(new TagLoader.EntryWithSource(TagEntry.tag(includes.location()), "universalmodcore_generated"));
        map.put(ident, builder);
    }

    public void registerTag(ResourceLocation ident, ItemStack itemStack) {
        List<TagLoader.EntryWithSource> builder = map.getOrDefault(ident, new ArrayList<>());
        ResourceLocation key = BuiltInRegistries.ITEM.getKey(itemStack.internal().getItem());
        builder.add(new TagLoader.EntryWithSource(TagEntry.element(key), "universalmodcore_generated"));
        map.put(ident, builder);
    }
    //?} else {
    /*private final Map<ResourceLocation, net.minecraft.tags.Tag.Builder> map;

    public RegisterItemTagEvent(Map<ResourceLocation, net.minecraft.tags.Tag.Builder> map) {
        this.map = map;
    }

    public void registerTag(ResourceLocation ident, Collection<Item> includes) {
        for (Item include : includes) {
            registerTag(ident, include);
        }
    }

    public void registerTag(ResourceLocation ident, Item entry) {
        map.computeIfAbsent(ident, id -> net.minecraft.tags.Tag.Builder.tag())
           /^? if >=1.16 {^/.addElement(net.minecraft.core.Registry.ITEM.getKey(entry), "universalmodcore_generated")/^?} else {^//^.add(entry)^//^?}^/;
    }

    public void registerTag(ResourceLocation ident, TagKey<Item> includes) {
        map.computeIfAbsent(ident, id -> net.minecraft.tags.Tag.Builder.tag())
           /^? if >=1.16 {^/.addTag(includes.location(), "universalmodcore_generated")/^?} else {^//^.add(new net.minecraft.tags.Tag.TagEntry<>(includes.location()))^//^?}^/;
    }

    public void registerTag(ResourceLocation ident, ItemStack itemStack) {
        registerTag(ident, itemStack.internal().getItem());
    }
    *///?}
}
