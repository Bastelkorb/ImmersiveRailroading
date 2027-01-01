package cam72cam.mod.block;

import net.minecraft.sound.BlockSoundGroup;

/**
 * Wraps minecraft's material enum
 */
public enum Material {
    METAL(net.minecraft.block.material.Material.IRON, BlockSoundGroup.field_12763),
    WOOL(net.minecraft.block.material.Material.CARPET, BlockSoundGroup.field_12765),
    GRASS(net.minecraft.block.material.Material.GRASS, BlockSoundGroup.field_12761),
    DIRT(net.minecraft.block.material.Material.DIRT, BlockSoundGroup.field_12760),
    WOOD(net.minecraft.block.material.Material.WOOD, BlockSoundGroup.field_12759),
    STONE(net.minecraft.block.material.Material.STONE, BlockSoundGroup.STONE),
    LEAF(net.minecraft.block.material.Material.FOLIAGE, BlockSoundGroup.field_12761),
    PLANT(net.minecraft.block.material.Material.PLANT, BlockSoundGroup.field_12761),
    VINE(net.minecraft.block.material.Material.REPLACEABLE_PLANT, BlockSoundGroup.field_12761),
    SAND(net.minecraft.block.material.Material.SAND, BlockSoundGroup.field_12766),
    GLASS(net.minecraft.block.material.Material.GLASS, BlockSoundGroup.field_12764),
    ICE(net.minecraft.block.material.Material.ICE, BlockSoundGroup.field_12764),
    /** Will melt under high sky light*/
    SNOW(net.minecraft.block.material.Material.SNOW, BlockSoundGroup.field_12767),
    CLAY(net.minecraft.block.material.Material.CLAY, BlockSoundGroup.STONE),
    ;

    final net.minecraft.block.material.Material internal;
    final BlockSoundGroup soundType;

    Material(net.minecraft.block.material.Material internal, BlockSoundGroup soundType) {
        this.internal = internal;
        this.soundType = soundType;
    }
}
