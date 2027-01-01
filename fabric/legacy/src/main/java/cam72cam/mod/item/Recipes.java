package cam72cam.mod.item;

import net.minecraft.item.Item;
import net.minecraft.recipe.RecipeDispatcher;
import net.minecraft.recipe.ShapedRecipeType;
import cam72cam.mod.event.CommonEvents;
import net.minecraft.recipe.Ingredient;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Recipe registration */
public class Recipes {

    public static ShapedRecipeBuilder shapedRecipe(CustomItem item, int width, Fuzzy... ingredients) {
        return new ShapedRecipeBuilder(new ItemStack(item, 1), width, ingredients);
    }

    public static ShapedRecipeBuilder shapedRecipe(ItemStack item, int width, Fuzzy... ingredients) {
        return new ShapedRecipeBuilder(item, width, ingredients);
    }

    public static class ShapedRecipeBuilder {
        private List<Fuzzy> dependencies = new ArrayList<>();
        private List<Fuzzy> conflicts = new ArrayList<>();

        private ShapedRecipeBuilder(ItemStack item, int width, Fuzzy... ingredients) {
            CommonEvents.Recipe.REGISTER.subscribe(() -> {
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

                DefaultedList<Ingredient> input = DefaultedList.ofSize(ingredients.length, Ingredient.field_15680);
                for (int i = 0; i < ingredients.length; i++) {
                    if (ingredients[i] != null) {
                        List<ItemStack> options = ingredients[i].enumerate();
                        if (options.isEmpty()) {
                            // Nobody could ever craft this
                            return;
                        }
                        input.set(i, Ingredient.method_14248(options.stream().map(option -> option.internal).toArray(net.minecraft.item.ItemStack[]::new)));
                    }
                }
                Identifier id = Item.REGISTRY.getIdentifier(item.internal.getItem());
                RecipeDispatcher.method_14260(id, new ShapedRecipeType("", width, ingredients.length / width, input, item.internal));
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