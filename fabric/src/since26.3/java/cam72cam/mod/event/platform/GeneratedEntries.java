package cam72cam.mod.event.platform;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.util.RegistryUtil;
import com.google.common.collect.ImmutableMap;
import com.mojang.datafixers.util.Either;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryLoadTask;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Recipes and advancements are loaded like all other registries since 26.3. Ours are added before these are frozen. */
public final class GeneratedEntries {
    private GeneratedEntries() {
    }

    /** @param context what is already known, including the tags that have just been loaded */
    public static void add(List<RegistryLoadTask<?>> tasks, List<HolderLookup.RegistryLookup<?>> context) {
        RegistryLoadTask<Recipe<?>> recipes = find(tasks, Registries.RECIPE);
        RegistryLoadTask<Advancement> advancements = find(tasks, Registries.ADVANCEMENT);
        if (recipes == null || advancements == null) {
            return;
        }
        HolderLookup.Provider known = HolderLookup.Provider.create(context.stream());

        Map<Identifier, Recipe<?>> addedRecipes = new HashMap<>();
        // The tags are not bound to the items yet
        RegistryUtil.recipeBuildingContext(RegistryUtil.pendingItemTags);
        try {
            CommonEvents.Hooks.recipes(new RegisterRecipeEvent(addedRecipes, known));
        } finally {
            RegistryUtil.recipeBuildingContext(null);
        }
        register(recipes, Registries.RECIPE, addedRecipes);

        ImmutableMap.Builder<Identifier, AdvancementHolder> addedAdvancements = ImmutableMap.builder();
        CommonEvents.Hooks.advancements(new RegisterAdvancementEvent(addedAdvancements, known, recipes.concurrentRegistrationGetter));
        Map<Identifier, Advancement> values = new HashMap<>();
        addedAdvancements.buildKeepingLast().forEach((id, advancement) -> values.put(id, advancement.value()));
        register(advancements, Registries.ADVANCEMENT, values);
    }

    @SuppressWarnings("unchecked")
    private static <T> @Nullable RegistryLoadTask<T> find(List<RegistryLoadTask<?>> tasks, ResourceKey<Registry<T>> key) {
        return (RegistryLoadTask<T>) tasks.stream().filter(task -> task.registryKey().equals(key)).findFirst().orElse(null);
    }

    /** What is part of a data pack takes precedence */
    private static <T> void register(RegistryLoadTask<T> task, ResourceKey<Registry<T>> registry, Map<Identifier, ? extends T> added) {
        Registry<T> loaded = task.readOnlyRegistry();
        task.registerElements(added.entrySet().stream()
                .filter(entry -> !loaded.containsKey(entry.getKey()))
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> new RegistryLoadTask.PendingRegistration<T>(ResourceKey.create(registry, entry.getKey()), Either.left(entry.getValue()),
                                                                          RegistrationInfo.BUILT_IN)));
    }
}
