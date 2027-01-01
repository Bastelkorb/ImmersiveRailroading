package cam72cam.mod.event.platform;

import cam72cam.mod.item.Fuzzy;
import com.google.common.collect.ImmutableMap;
import net.minecraft.advancements.*;
//? if >=26.3 {
/*import net.minecraft.advancements.predicates.ItemPredicate;
import net.minecraft.advancements.triggers.*;
*///?} else {
import net.minecraft.advancements.critereon.*;
//?}
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Fired when advancement datapacks are reloaded
 */
public class RegisterAdvancementEvent {
    private static final ResourceLocation RECIPE_ROOT = ResourceLocation.tryParse("minecraft:recipes/root");
    //? if >=1.20.2 {
    private final ImmutableMap.Builder<ResourceLocation, AdvancementHolder> map;

    //? if >=1.21.4 {
    /*private final net.minecraft.core.HolderLookup.Provider registries;

    //? if >=26.3 {
    /^private final net.minecraft.core.HolderGetter<net.minecraft.world.item.crafting.Recipe<?>> recipes;

    public RegisterAdvancementEvent(ImmutableMap.Builder<ResourceLocation, AdvancementHolder> map, net.minecraft.core.HolderLookup.Provider registries,
                                    net.minecraft.core.HolderGetter<net.minecraft.world.item.crafting.Recipe<?>> recipes) {
        this.recipes = recipes;
    ^///?} else
    public RegisterAdvancementEvent(ImmutableMap.Builder<ResourceLocation, AdvancementHolder> map, net.minecraft.core.HolderLookup.Provider registries) {
        this.registries = registries;
    *///?} else {
    public RegisterAdvancementEvent(ImmutableMap.Builder<ResourceLocation, AdvancementHolder> map) {
    //?}
    //?} else {
    /*private final Map<ResourceLocation, Advancement.Builder> map;

    public RegisterAdvancementEvent(Map<ResourceLocation, Advancement.Builder> map) {
    *///?}
        this.map = map;
    }

    @SuppressWarnings("removal")
    public void registerRecipeTrigger(ResourceLocation advancementIdent, ResourceLocation /*? if >=1.21.4 {*//*recipeIdent*//*?} else {*/recipe/*?}*/, Fuzzy... trigger) {
        //? if >=1.21.4
        /*net.minecraft.resources.ResourceKey<net.minecraft.world.item.crafting.Recipe<?>> recipe = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE, recipeIdent);*/
        Advancement.Builder builder = Advancement.Builder.advancement().parent(RECIPE_ROOT);
        List<String> stringList = new ArrayList<>();

        //? if >=1.20.2 {
        Criterion<RecipeUnlockedTrigger.TriggerInstance> alreadyHasRecipe
                = new Criterion<>(CriteriaTriggers.RECIPE_UNLOCKED, new RecipeUnlockedTrigger.TriggerInstance(Optional.empty(), /*? if >=26.3 {*//*net.minecraft.core.HolderSet.direct(recipes.getOrThrow(recipe))*//*?} else {*/recipe/*?}*/));
        //?} else {
        /*Criterion alreadyHasRecipe = new Criterion(new RecipeUnlockedTrigger.TriggerInstance(/^? if >=1.16 {^/ContextAwarePredicate.ANY, /^?}^/recipe));
        *///?}
        builder.addCriterion("already_has_recipe", alreadyHasRecipe);
        stringList.add("already_has_recipe");

        for (int i = 0; i < trigger.length; i++) {
            Fuzzy ingredient = trigger[i];
            if (ingredient == null || ingredient.getTag() == null) continue;
            //? if >=1.21.4 {
            /*var items = registries.lookupOrThrow(net.minecraft.core.registries.Registries.ITEM);
            if (items.get(ingredient.getTag()).isEmpty()) continue;
            *///?}

            //? if >=1.20.2 {
            Criterion<InventoryChangeTrigger.TriggerInstance> hasItem = InventoryChangeTrigger.TriggerInstance
                    .hasItems(ItemPredicate.Builder.item().of(/*? if >=1.21.4 {*//*items, *//*?}*/ingredient.getTag()).build());
            //?} else {
            /*Criterion hasItem = new Criterion(InventoryChangeTrigger.TriggerInstance./^? if >=1.16 {^/hasItems/^?} else {^//^hasItem^//^?}^/(
                    ItemPredicate.Builder.item().of(ingredient.getTag()).build()));
            *///?}
            String name = "has" + ingredient + i;
            builder.addCriterion(name, hasItem);
            stringList.add(name);
        }
        //Unlock the recipe when any of the ingredients being acquired
        //? if >=1.20.2 {
        builder.requirements(AdvancementRequirements.Strategy.OR);
        //?} else {
        /*builder.requirements(RequirementsStrategy.OR);
        *///?}
        builder.rewards(AdvancementRewards.Builder.recipe(recipe));

        //? if >=1.20.2 {
        map.put(advancementIdent, builder.build(advancementIdent));
        //?} else {
        /*map.put(advancementIdent, builder);
        *///?}
    }
}