package cam72cam.mod.item;

//? if >=1.20.5 {
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
//?} else if >=1.18.2 {
/*import net.fabricmc.fabric.api.tag.convention.v1.ConventionalItemTags;
*///?}
import cam72cam.mod.config.ConfigFile;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.platform.item.Tags;
import cam72cam.mod.util.RegistryUtil;
//? if >=1.18.2 {
import net.minecraft.core.HolderSet;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import cam72cam.mod.resource.BuiltinPack;
import cam72cam.mod.resource.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.nio.charset.StandardCharsets;
import java.util.*;

/** Vanilla/Forge tag abstraction. Use for item equivalence */
public class Fuzzy {
    public static final Fuzzy WOOD_STICK = new Fuzzy(/*? if >=1.20.5 {*/ConventionalItemTags.WOODEN_RODS/*?} else {*//*conventional("wooden_rods")*//*?}*/, "stickWood").add(Items.STICK);
    public static final Fuzzy WOOD_PLANK = new Fuzzy(ItemTags.PLANKS, "plankWood").add(Blocks.OAK_PLANKS);
    public static final Fuzzy REDSTONE_DUST = new Fuzzy(/*? if >=1.18.2 {*/ConventionalItemTags.REDSTONE_DUSTS/*?} else {*//*conventional("redstone_dusts")*//*?}*/, "dustRedstone").add(Items.REDSTONE);
    public static final Fuzzy SNOW_LAYER = new Fuzzy("layerSnow").add(Blocks.SNOW);
    public static final Fuzzy SNOW_BLOCK = new Fuzzy("blockSnow").add(Blocks.SNOW_BLOCK);
    public static final Fuzzy LEAD = new Fuzzy("lead").add(Items.LEAD);

    public static final Fuzzy STONE_SLAB = new Fuzzy("slabStone").add(Items.STONE_SLAB);
    public static final Fuzzy STONE_BRICK = new Fuzzy(ItemTags.STONE_BRICKS, "brickStone").add(Blocks.STONE_BRICKS);
    public static final Fuzzy SAND = new Fuzzy(/*? if >=1.21.4 {*//*ConventionalItemTags.SANDS*//*?} else {*/conventional("sands")/*?}*/, "sand").add(Blocks.SAND);
    public static final Fuzzy PISTON = new Fuzzy("piston").add(Items.PISTON);

    public static final Fuzzy GOLD_INGOT = new Fuzzy(/*? if >=1.18.2 {*/ConventionalItemTags.GOLD_INGOTS/*?} else {*//*conventional("gold_ingots")*//*?}*/, "ingotGold").add(Items.GOLD_INGOT);
    public static final Fuzzy STEEL_INGOT = new Fuzzy(Tags.item(ResourceLocation.tryParse("c:ingots/steel")), "ingotSteel");
    public static final Fuzzy STEEL_BLOCK = new Fuzzy(Tags.item(ResourceLocation.tryParse("c:storage_blocks/steel")), "blockSteel");
    public static final Fuzzy IRON_INGOT = new Fuzzy(/*? if >=1.18.2 {*/ConventionalItemTags.IRON_INGOTS/*?} else {*//*conventional("iron_ingots")*//*?}*/, "ingotIron").add(Items.IRON_INGOT);
    public static final Fuzzy IRON_BLOCK = new Fuzzy(/*? if >=1.20.5 {*/ConventionalItemTags.STORAGE_BLOCKS_IRON/*?} else {*//*conventional("iron_blocks")*//*?}*/, "blockIron").add(Blocks.IRON_BLOCK);
    public static final Fuzzy IRON_BARS = new Fuzzy("barsIron").add(Blocks.IRON_BARS);

    public static final Fuzzy NETHER_BRICK = new Fuzzy("brickNether").add(Blocks.NETHER_BRICKS);
    public static final Fuzzy GRAVEL_BLOCK = new Fuzzy(/*? if >=1.21.4 {*//*ConventionalItemTags.GRAVELS*//*?} else {*/conventional("gravels")/*?}*/, "gravel").add(Blocks.GRAVEL);
    public static final Fuzzy BRICK_BLOCK = new Fuzzy("brickBlock").add(Blocks.BRICKS);
    public static final Fuzzy COBBLESTONE = new Fuzzy(/*? if >=1.20.5 {*/ConventionalItemTags.COBBLESTONES/*?} else {*//*conventional("cobblestones")*//*?}*/, "cobblestone").add(Blocks.COBBLESTONE);
    public static final Fuzzy CONCRETE = new Fuzzy("concrete")
            //? if >=26.3 {
            /*.addAll(Blocks.CONCRETE.asList());
            *///?} else {
            .add(Blocks.WHITE_CONCRETE)
            .add(Blocks.ORANGE_CONCRETE)
            .add(Blocks.MAGENTA_CONCRETE)
            .add(Blocks.LIGHT_BLUE_CONCRETE)
            .add(Blocks.YELLOW_CONCRETE)
            .add(Blocks.LIME_CONCRETE)
            .add(Blocks.PINK_CONCRETE)
            .add(Blocks.GRAY_CONCRETE)
            .add(Blocks.LIGHT_GRAY_CONCRETE)
            .add(Blocks.CYAN_CONCRETE)
            .add(Blocks.PURPLE_CONCRETE)
            .add(Blocks.BLUE_CONCRETE)
            .add(Blocks.BROWN_CONCRETE)
            .add(Blocks.GREEN_CONCRETE)
            .add(Blocks.RED_CONCRETE)
            .add(Blocks.BLACK_CONCRETE);
            //?}


    public static final Fuzzy DIRT = new Fuzzy( "dirt").add(Items.DIRT);
    public static final Fuzzy HARDENED_CLAY = new Fuzzy("hardened_clay")
            //? if >=26.3 {
            /*.addAll(Blocks.DYED_TERRACOTTA.asList());
            *///?} else {
            .add(Blocks.WHITE_TERRACOTTA)
            .add(Blocks.ORANGE_TERRACOTTA)
            .add(Blocks.MAGENTA_TERRACOTTA)
            .add(Blocks.LIGHT_BLUE_TERRACOTTA)
            .add(Blocks.YELLOW_TERRACOTTA)
            .add(Blocks.LIME_TERRACOTTA)
            .add(Blocks.PINK_TERRACOTTA)
            .add(Blocks.GRAY_TERRACOTTA)
            .add(Blocks.LIGHT_GRAY_TERRACOTTA)
            .add(Blocks.CYAN_TERRACOTTA)
            .add(Blocks.PURPLE_TERRACOTTA)
            .add(Blocks.BLUE_TERRACOTTA)
            .add(Blocks.BROWN_TERRACOTTA)
            .add(Blocks.GREEN_TERRACOTTA)
            .add(Blocks.RED_TERRACOTTA)
            .add(Blocks.BLACK_TERRACOTTA);
            //?}

    public static final Fuzzy LOG_WOOD = new Fuzzy(ItemTags.LOGS, "logWood").add(Blocks.OAK_LOG);
    public static final Fuzzy PAPER = new Fuzzy("paper").add(Items.PAPER);
    public static final Fuzzy BOOK = new Fuzzy("book").add(Items.BOOK);
    public static final Fuzzy WOOL_BLOCK = new Fuzzy(ItemTags.WOOL, "wool").add(/*? if >=26.3 {*//*Blocks.WOOL.pick(net.minecraft.world.item.DyeColor.WHITE)*//*?} else {*/Blocks.WHITE_WOOL/*?}*/);
    public static final Fuzzy BUCKET = new Fuzzy("bucket").add(Items.BUCKET);
    public static final Fuzzy EMERALD = new Fuzzy(/*? if >=1.20.5 {*/ConventionalItemTags.EMERALD_GEMS/*?} else if >=1.18.2 {*//*ConventionalItemTags.EMERALDS*//*?} else {*//*conventional("emeralds")*//*?}*/, "gemEmerald").add(Items.EMERALD);
    public static final Fuzzy REDSTONE_TORCH = new Fuzzy("redstoneTorch").add(Blocks.REDSTONE_TORCH);
    public static final Fuzzy GLASS_PANE = new Fuzzy(/*? if >=1.18.2 {*/ConventionalItemTags.GLASS_PANES/*?} else {*//*conventional("glass_panes")*//*?}*/, "paneGlass").add(Blocks.GLASS_PANE);
    public static final Fuzzy NAME_TAG = new Fuzzy("nameTag").add(Items.NAME_TAG);

    static {
        ConfigFile.addMapper(Fuzzy.class, Fuzzy::toString, Fuzzy::get);

        //Fallback for virtual steel binding...
        byte[] data = ("""
                       {
                         "replace": false,
                         "values": []
                       }""").getBytes(StandardCharsets.UTF_8);
        BuiltinPack.addNamespace("c");
        BuiltinPack.putData(new Identifier("c", RegistryUtil.ITEM_TAGS + "/ingots/steel.json"), data);
        BuiltinPack.putData(new Identifier("c", RegistryUtil.ITEM_TAGS + "/storage_blocks/steel.json"), data);
    }

    static Map<String, Fuzzy> registered;
    private final String ident;
    private final TagKey<Item> tag;
    //To indicate whether the tag is empty or else during load
    private final List<ItemStack> cache;
    private final Set<Fuzzy> includes;

    public static Fuzzy get(String ident) {
        if (registered == null) {
            registered = new HashMap<>();
        }
        if (!registered.containsKey(ident)) {
            registered.put(ident, new Fuzzy(ident));
        }
        return registered.get(ident);
    }


    // Fabric API for 1.21 does not have a constant for each of them yet
    //? if <1.21.4 {
    private static TagKey<Item> conventional(String name) {
        return Tags.item(ResourceLocation.fromNamespaceAndPath("c", name));
    }
    //?}
    /** Create fuzzy with this name */
    private Fuzzy(String ident) {
        this(Tags.item(
				Objects.requireNonNull(ident.contains(":")
									   ? ResourceLocation.tryParse(ident.toLowerCase(Locale.ROOT))
									   : ResourceLocation.fromNamespaceAndPath("c", ident.toLowerCase(Locale.ROOT)))
        ), ident);
    }

    private Fuzzy(TagKey<Item> tag, String ident) {
        if (registered == null) {
            registered = new HashMap<>();
        }

        this.ident = ident;
        this.tag = tag;
        this.cache = new ArrayList<>();
        this.includes = new HashSet<>();
        registered.put(ident, this);
    }

    /** Is the item in this stack matched by this fuzzy? */
    public boolean matches(ItemStack stack) {
        return enumerate().stream().anyMatch(potential -> potential.item() == stack.item());
    }

    /** Do any items exist in this fuzzy */
    public boolean isEmpty() {
        return enumerate().isEmpty();
    }

    /** List all possible itemstacks */
    public List<ItemStack> enumerate() {
        //Standalone elements apart from datapack
        List<ItemStack> stacks = new ArrayList<>(cache);
        stacks.addAll(includes.stream().map(Fuzzy::enumerate).flatMap(List::stream).toList());
        try {
            //Manually create context for recipe loading phase
            //We're having this because we don't know if someone is checking empty on their own instead of using isEmpty
            stacks.addAll(RegistryUtil.resolveTagsRecipePhase(this));

            //? if >=1.18.2 {
            HolderSet.Named<Item> tag = BuiltInRegistries.ITEM./*? if >=1.21.4 {*//*get*//*?} else {*/getTag/*?}*/(this.tag).orElse(null);
            if (tag == null) {
                return stacks;
            }
            stacks.addAll(tag.stream()
                             .map(item -> new ItemStack(item.value()))
                             .toList());
            //?} else {
            /*tag.getValues().forEach(item -> stacks.add(new ItemStack(new net.minecraft.world.item.ItemStack(item))));
            *///?}
        } catch (Exception ignored) {}

        return stacks;
    }

    /** Grab the first example of a item in this fuzzy */
    public ItemStack example() {
        List<ItemStack> stacks = enumerate();
        return !stacks.isEmpty() ? stacks.get(0) : ItemStack.EMPTY;
    }

    /** Use to register an itemstack */
    public Fuzzy add(ItemStack itemStack) {
        cache.add(itemStack);
        CommonEvents.Item.TAGS.subscribe(e -> e.registerTag(tag.location(), itemStack));
        return this;
    }

    /** Don't use directly (unless in version specific code) */
    public Fuzzy add(Block block) {
        return add(block.asItem());
    }

    /** Don't use directly (unless in version specific code) */
    public Fuzzy add(Item item) {
        cache.add(new ItemStack(item));
        CommonEvents.Item.TAGS.subscribe(e -> e.registerTag(tag.location(), item));
        return this;
    }

    //? if >=26.3 {
    /*private Fuzzy addAll(List<Block> blocks) {
        blocks.forEach(this::add);
        return this;
    }
    *///?}

    /** Use to register an item */
    public Fuzzy add(CustomItem item) {
        return add(item.internal);
    }

    /** Pull other fuzzy into this one */
    public Fuzzy include(Fuzzy other) {
        this.includes.add(other);
        CommonEvents.Item.TAGS.subscribe(e -> e.registerTag(tag.location(), other.tag));
        return this;
    }

    public TagKey<Item> getTag() {
        return Tags.item(tag.location());
    }

    @Override
    public String toString() {
        return ident;
    }
}
