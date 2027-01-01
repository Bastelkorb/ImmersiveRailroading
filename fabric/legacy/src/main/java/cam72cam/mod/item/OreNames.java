package cam72cam.mod.item;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Names for items which are interchangeable. Tags do not exist yet in this version, and neither does a dictionary
 * which is shared between mods, so this starts with the names everyone uses for the items of the game.
 */
final class OreNames {
    /** Stands for every variant of an item */
    static final int ANY = Short.MAX_VALUE;

    private static final Map<String, List<ItemStack>> ORES = new HashMap<>();

    private OreNames() {
    }

    static List<ItemStack> get(String name) {
        return ORES.getOrDefault(name, Collections.emptyList());
    }

    static void add(String name, ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        List<ItemStack> stacks = ORES.computeIfAbsent(name, key -> new ArrayList<>());
        if (stacks.stream().noneMatch(known -> known.getItem() == stack.getItem() && known.getData() == stack.getData())) {
            stacks.add(stack.copy());
        }
    }

    static void add(String name, Item item) {
        add(name, new ItemStack(item, 1, item.isDamageable() ? ANY : 0));
    }

    static void add(String name, Block block) {
        add(name, new ItemStack(block, 1, 0));
    }

    private static void any(String name, Block... blocks) {
        for (Block block : blocks) {
            add(name, new ItemStack(block, 1, ANY));
        }
    }

    static boolean matches(ItemStack expected, ItemStack stack) {
        return !stack.isEmpty() && expected.getItem() == stack.getItem()
                && (expected.getData() == ANY || expected.getData() == stack.getData());
    }

    static {
        any("logWood", Blocks.LOG, Blocks.LOG2);
        any("plankWood", Blocks.PLANKS);
        any("slabWood", Blocks.WOODEN_SLAB);
        any("treeSapling", Blocks.SAPLING);
        any("treeLeaves", Blocks.LEAVES, Blocks.LEAVES2);
        add("vine", Blocks.VINE);
        add("stickWood", Items.STICK);

        add("oreGold", Blocks.GOLD_ORE);
        add("oreIron", Blocks.IRON_ORE);
        add("oreLapis", Blocks.LAPIS_LAZULI_ORE);
        add("oreDiamond", Blocks.DIAMOND_ORE);
        add("oreRedstone", Blocks.REDSTONE_ORE);
        add("oreEmerald", Blocks.EMERALD_ORE);
        add("oreCoal", Blocks.COAL_ORE);

        add("ingotIron", Items.IRON_INGOT);
        add("ingotGold", Items.GOLD_INGOT);
        add("ingotBrick", Items.BRICK);
        add("ingotBrickNether", Items.NETHERBRICK);
        add("nuggetGold", Items.GOLD_NUGGET);
        add("nuggetIron", Items.IRON_NUGGET);
        add("gemDiamond", Items.DIAMOND);
        add("gemEmerald", Items.EMERALD);
        add("gemQuartz", Items.QUARTZ);
        add("dustRedstone", Items.REDSTONE);
        add("dustGlowstone", Items.GLOWSTONE_DUST);
        add("paper", Items.PAPER);
        add("string", Items.STRING);
        add("leather", Items.LEATHER);

        add("blockGold", Blocks.GOLD_BLOCK);
        add("blockIron", Blocks.IRON_BLOCK);
        add("blockLapis", Blocks.LAPIS_LAZULI_BLOCK);
        add("blockDiamond", Blocks.DIAMOND_BLOCK);
        add("blockRedstone", Blocks.REDSTONE_BLOCK);
        add("blockEmerald", Blocks.EMERALD_BLOCK);
        add("blockQuartz", Blocks.QUARTZ_BLOCK);
        add("blockCoal", Blocks.COAL_BLOCK);
        any("blockWool", Blocks.WOOL);

        add("dirt", Blocks.DIRT);
        add("grass", Blocks.GRASS);
        any("stone", Blocks.STONE);
        add("cobblestone", Blocks.COBBLESTONE);
        add("gravel", Blocks.GRAVEL);
        any("sand", Blocks.SAND);
        any("sandstone", Blocks.SANDSTONE, Blocks.RED_SANDSTONE);
        add("netherrack", Blocks.NETHERRACK);
        add("obsidian", Blocks.OBSIDIAN);
        add("glowstone", Blocks.GLOWSTONE);
        add("brickBlock", Blocks.BRICKS);

        add("blockGlass", Blocks.GLASS);
        any("blockGlass", Blocks.STAINED_GLASS);
        add("paneGlass", Blocks.GLASS_PANE);
        any("paneGlass", Blocks.STAINED_GLASS_PANE);
    }
}
