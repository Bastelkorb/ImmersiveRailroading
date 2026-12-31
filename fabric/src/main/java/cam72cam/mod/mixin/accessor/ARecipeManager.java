package cam72cam.mod.mixin.accessor;

import net.minecraft.tags.TagManager;

/** Gives the recipe manager access to the tags which have been loaded right before the recipes */
public interface ARecipeManager {
    void umc$setTagManager(TagManager tagManager);
}
