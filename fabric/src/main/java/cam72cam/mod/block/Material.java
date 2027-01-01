package cam72cam.mod.block;

//? if >=26.4 {
/*import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
*///?} else
import net.minecraft.world.level.block.SoundType;
//? if >=1.20
import net.minecraft.world.level.material.MapColor;

/**
 * Wraps minecraft's material enum
 */
public enum Material {
    //? if >=1.20 {
    METAL(MapColor.METAL, SoundType.METAL),
    WOOL(MapColor.WOOL, SoundType.WOOL),
    GRASS(MapColor.GRASS, SoundType.GRASS),
    DIRT(MapColor.DIRT, SoundType.GRAVEL),
    WOOD(MapColor.WOOD, SoundType.WOOD),
    STONE(MapColor.STONE, SoundType.STONE),
    LEAF(MapColor.PLANT, SoundType.GRASS),
    PLANT(MapColor.PLANT, SoundType.GRASS),
    VINE(MapColor.PLANT, SoundType.VINE),
    SAND(MapColor.SAND, SoundType.SAND),
    GLASS(MapColor.NONE, SoundType.GLASS),
    ICE(MapColor.ICE, SoundType.GLASS),
    /** Will melt under high sky light*/
    SNOW(MapColor.SNOW, SoundType.SNOW),
    CLAY(MapColor.CLAY, SoundType.STONE),
    //?} else {
    /*METAL(net.minecraft.world.level.material.Material.METAL, SoundType.METAL),
    WOOL(net.minecraft.world.level.material.Material.CLOTH_DECORATION, SoundType.WOOL),
    GRASS(net.minecraft.world.level.material.Material.GRASS, SoundType.GRASS),
    DIRT(net.minecraft.world.level.material.Material.DIRT, SoundType.GRAVEL),
    WOOD(net.minecraft.world.level.material.Material.WOOD, SoundType.WOOD),
    STONE(net.minecraft.world.level.material.Material.STONE, SoundType.STONE),
    LEAF(net.minecraft.world.level.material.Material.LEAVES, SoundType.GRASS),
    PLANT(net.minecraft.world.level.material.Material.PLANT, SoundType.GRASS),
    VINE(net.minecraft.world.level.material.Material.REPLACEABLE_PLANT, /^? if >=1.16 {^/SoundType.VINE/^?} else {^//^SoundType.GRASS^//^?}^/),
    SAND(net.minecraft.world.level.material.Material.SAND, SoundType.SAND),
    GLASS(net.minecraft.world.level.material.Material.GLASS, SoundType.GLASS),
    ICE(net.minecraft.world.level.material.Material.ICE, SoundType.GLASS),
    SNOW(net.minecraft.world.level.material.Material.SNOW, SoundType.SNOW),
    CLAY(net.minecraft.world.level.material.Material.CLAY, SoundType.STONE),
    *///?}
    ;

    final /*? if >=1.20 {*/MapColor/*?} else {*//*net.minecraft.world.level.material.Material*//*?}*/ internal;
    final /*? if >=26.4 {*//*ResourceKey<BlockSoundSet>*//*?} else {*/SoundType/*?}*/ soundType;

    Material(/*? if >=1.20 {*/MapColor/*?} else {*//*net.minecraft.world.level.material.Material*//*?}*/ internal, /*? if >=26.4 {*//*ResourceKey<BlockSoundSet>*//*?} else {*/SoundType/*?}*/ soundType) {
        this.internal = internal;
        this.soundType = soundType;
    }
}
