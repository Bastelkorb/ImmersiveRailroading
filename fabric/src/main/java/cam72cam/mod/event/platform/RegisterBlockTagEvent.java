package cam72cam.mod.event.platform;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
//? if >=1.19.3 {
import net.minecraft.tags.TagEntry;
//?}
import net.minecraft.tags.TagKey;
//? if >=1.19.3 {
import net.minecraft.tags.TagLoader;
//?}
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Fired when block tag datapacks are reloaded
 */
public class RegisterBlockTagEvent {
    //? if >=1.19.3 {
    private final Map<ResourceLocation, List<TagLoader.EntryWithSource>> map;

    public RegisterBlockTagEvent(Map<ResourceLocation, List<TagLoader.EntryWithSource>> map) {
        this.map = map;
    }

    public void registerTag(ResourceLocation ident, Collection<Block> includes) {
        for (Block include : includes) {
            registerTag(ident, include);
        }
    }

    public void registerTag(ResourceLocation ident, Block block) {
        List<TagLoader.EntryWithSource> builder = map.getOrDefault(ident, new ArrayList<>());
        builder.add(new TagLoader.EntryWithSource(TagEntry.element(BuiltInRegistries.BLOCK.getKey(block)), "universalmodcore_generated"));
        map.put(ident, builder);
    }

    public void registerTag(ResourceLocation ident, TagKey<Block> includes) {
        List<TagLoader.EntryWithSource> builder = map.getOrDefault(ident, new ArrayList<>());
        builder.add(new TagLoader.EntryWithSource(TagEntry.tag(includes.location()), "universalmodcore_generated"));
        map.put(ident, builder);
    }
    //?} else {
    /*private final Map<ResourceLocation, net.minecraft.tags.Tag.Builder> map;

    public RegisterBlockTagEvent(Map<ResourceLocation, net.minecraft.tags.Tag.Builder> map) {
        this.map = map;
    }

    public void registerTag(ResourceLocation ident, Collection<Block> includes) {
        for (Block include : includes) {
            registerTag(ident, include);
        }
    }

    public void registerTag(ResourceLocation ident, Block entry) {
        map.computeIfAbsent(ident, id -> net.minecraft.tags.Tag.Builder.tag())
           /^? if >=1.16 {^/.addElement(net.minecraft.core.Registry.BLOCK.getKey(entry), "universalmodcore_generated")/^?} else {^//^.add(entry)^//^?}^/;
    }

    public void registerTag(ResourceLocation ident, TagKey<Block> includes) {
        map.computeIfAbsent(ident, id -> net.minecraft.tags.Tag.Builder.tag())
           /^? if >=1.16 {^/.addTag(includes.location(), "universalmodcore_generated")/^?} else {^//^.add(new net.minecraft.tags.Tag.TagEntry<>(includes.location()))^//^?}^/;
    }
    *///?}
}
