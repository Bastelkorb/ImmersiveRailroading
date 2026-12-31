package cam72cam.mod.event.platform;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.item.Fuzzy;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import net.minecraft.resources.ResourceLocation;
//? if >=1.20.2
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * Fired when recipe datapacks are reloaded
 */
public class RegisterRecipeEvent {
    //? if >=1.20.2 {
    private final /*? if >=1.20.5 {*/ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>>/*?} else {*//*java.util.Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>>>*//*?}*/ byType;
    private final ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>> byName;

    public RegisterRecipeEvent(/*? if >=1.20.5 {*/ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>>/*?} else {*//*java.util.Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>>>*//*?}*/ byType, ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>> byName) {
        this.byType = byType;
        this.byName = byName;
    }

    public void registerCraftingRecipe(RecipeHolder<ShapedRecipe> recipe, Fuzzy... triggers) {
        ResourceLocation id = recipe.id();
    //?} else {
    /*private final java.util.Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>>> byType;
    private final ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>> byName;

    public RegisterRecipeEvent(java.util.Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>>> byType, ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>> byName) {
        this.byType = byType;
        this.byName = byName;
    }

    /^* Before 1.18.2 the recipes are only kept by their type ^/
    public RegisterRecipeEvent(java.util.Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>>> byType) {
        this(byType, ImmutableMap.builder());
    }

    public void registerCraftingRecipe(ShapedRecipe recipe, Fuzzy... triggers) {
        ResourceLocation id = recipe.getId();
    *///?}
        //Register corresponding unlocking advancement
        CommonEvents.Recipe.RECIPE_ADVENCEMENTS.subscribe(event -> {
            ResourceLocation advancement = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "unlock" + id.getPath());
            event.registerRecipeTrigger(advancement, id, triggers);
        });
        //? if >=1.20.2 {
        byType./*? if >=1.20.5 {*/put(RecipeType.CRAFTING, recipe)/*?} else {*//*computeIfAbsent(RecipeType.CRAFTING, type -> ImmutableMap.builder()).put(id, recipe)*//*?}*/;
        //?} else {
        /*byType.computeIfAbsent(RecipeType.CRAFTING, type -> ImmutableMap.builder()).put(id, recipe);
        *///?}
        byName.put(id, recipe);
    }
}