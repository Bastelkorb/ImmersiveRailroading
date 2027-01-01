package cam72cam.mod.item;


import cam72cam.mod.event.CommonEvents;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Recipe registration */
public class Recipes {
    public static ShapedRecipeBuilder shapedRecipe(CustomItem item, int width, Fuzzy... ingredients) {
        return new ShapedRecipeBuilder(new ItemStack(item, 1), width, ingredients);
    }

    public static ShapedRecipeBuilder shapedRecipe(ItemStack item, int width, Fuzzy... ingredients) {
        return new ShapedRecipeBuilder(item, width, ingredients);
    }

    public static class ShapedRecipeBuilder {
        private final List<Fuzzy> dependencies = new ArrayList<>();
        private final List<Fuzzy> conflicts = new ArrayList<>();

        private ShapedRecipeBuilder(ItemStack item, int width, Fuzzy... ingredients) {
            CommonEvents.Recipe.REGISTER.subscribe(event -> {
                for (Fuzzy dependency : dependencies) {
                    if (dependency.enumerate().isEmpty()) {
                        // Don't register recipe
                        return;
                    }
                }
                for (Fuzzy conflict : conflicts) {
                    if (!conflict.enumerate().isEmpty()) {
                        // Don't register recipe
                        return;
                    }
                }

                ResourceLocation itemName = BuiltInRegistries.ITEM.getKey(item.item());

                int height = ingredients.length / width;
                //? if >=1.21.4 {
                /*List<Optional<Ingredient>> input = new ArrayList<>();
                for (Fuzzy ingredient : ingredients) {
                    Optional<Ingredient> known = ingredient == null ? Optional.empty() : event.ingredient(ingredient);
                    if (ingredient != null && known.isEmpty()) {
                        return;
                    }
                    input.add(known);
                }
                *///?} else {
                NonNullList<Ingredient> input = NonNullList.withSize(ingredients.length, Ingredient.EMPTY);
                for (int i = 0; i < ingredients.length; i++) {
                    Fuzzy ingredient = ingredients[i];
                    if (ingredient != null) {
                        //ForgeHooks#L1171: If oc isn't loaded radio card's recipe will refuse to show, that's normal
                        //TODO Mixing in ClientRecipeBook#L53 incomplete?
                        input.set(i, Ingredient.of(ingredient.getTag()));
                    }
                }

                //?}

                //? if >=26.1 {
                /*event.registerCraftingRecipe(itemName, new ShapedRecipe(
                        new net.minecraft.world.item.crafting.Recipe.CommonInfo(true),
                        new net.minecraft.world.item.crafting.CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
                        new ShapedRecipePattern(width, height, input, Optional.empty()),
                        item.template()), ingredients);
                *///?} else if >=1.21.4 {
                /*event.registerCraftingRecipe(itemName, new ShapedRecipe("", CraftingBookCategory.MISC, new ShapedRecipePattern(width, height, input, Optional.empty()), item.internal()), ingredients);
                *///?} else if >=1.20.3 {
                ShapedRecipe recipe = new ShapedRecipe("", CraftingBookCategory.MISC, new ShapedRecipePattern(width, height, input, Optional.empty()), item.internal());
                event.registerCraftingRecipe(new RecipeHolder<>(itemName, recipe), ingredients);
                //?} else if >=1.20.2 {
                /*event.registerCraftingRecipe(new RecipeHolder<>(itemName, new ShapedRecipe("", CraftingBookCategory.MISC, width, height, input, item.internal())), ingredients);
                *///?} else {
                /*event.registerCraftingRecipe(new ShapedRecipe(itemName, "", /^? if >=1.19.3 {^/CraftingBookCategory.MISC, /^?}^/width, height, input, item.internal()), ingredients);
                *///?}
            });
        }

        public ShapedRecipeBuilder require(Fuzzy ...dependencies) {
            this.dependencies.addAll(Arrays.asList(dependencies));
            return this;
        }

        public ShapedRecipeBuilder conflicts(Fuzzy ...conflicts) {
            this.conflicts.addAll(Arrays.asList(conflicts));
            return this;
        }
    }
}