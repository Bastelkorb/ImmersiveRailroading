package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.mixin.accessor.ARecipeManager;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagManager;
import org.spongepowered.asm.mixin.Unique;
import cam72cam.mod.event.platform.RegisterRecipeEvent;
import cam72cam.mod.util.RegistryUtil;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
//? if >=1.20.2
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Used for posting <code>RegisterRecipeEvent</code>
 * @see RegisterRecipeEvent
 */
@Mixin(RecipeManager.class)
public abstract class MixinRecipeManager extends SimpleJsonResourceReloadListener implements ARecipeManager {
    @Unique
    private TagManager umc$tagManager;

    private MixinRecipeManager(Gson p_10768_, String p_10769_) {
        super(p_10768_, p_10769_);
    }

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            //? if >=1.20.5 {
            at = @At(value = "INVOKE_ASSIGN", target = "Lnet/minecraft/core/HolderLookup$Provider;createSerializationContext(Lcom/mojang/serialization/DynamicOps;)Lnet/minecraft/resources/RegistryOps;"))
            //?} else if >=1.18.2 {
            /*at = @At(value = "INVOKE_ASSIGN", target = "Lcom/google/common/collect/ImmutableMap;builder()Lcom/google/common/collect/ImmutableMap$Builder;", ordinal = 0, remap = false))
            *///?} else {
            /*at = @At(value = "INVOKE_ASSIGN", target = "Lcom/google/common/collect/Maps;newHashMap()Ljava/util/HashMap;", remap = false))
            *///?}
    public void captureBuilder(Map<ResourceLocation, JsonElement> p_44037_, ResourceManager p_44038_, ProfilerFiller p_44039_, CallbackInfo ci,
                               //? if >=1.20.5 {
                               @Local ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> builder,
                               @Local ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>> builder1) {
                               //?} else if >=1.20.2 {
                               /*@Local(ordinal = 1) Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>>> builder,
                               @Local ImmutableMap.Builder<ResourceLocation, RecipeHolder<?>> builder1) {
                               *///?} else if >=1.18.2 {
                               /*@Local(ordinal = 1) Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>>> builder,
                               @Local ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>> builder1) {
                               *///?} else {
                               /*@Local(ordinal = 1) Map<RecipeType<?>, ImmutableMap.Builder<ResourceLocation, net.minecraft.world.item.crafting.Recipe<?>>> builder) {
                               *///?}
        if (umc$tagManager != null) {
            // Tags are loaded, but not bound to the items yet
            //? if >=1.18.2 {
            umc$tagManager.getResult().stream()
                          .filter(result -> result.key().equals(/*? if >=1.19.3 {*/Registries.ITEM/*?} else {*//*Registry.ITEM_REGISTRY*//*?}*/))
                          .findFirst()
                          .ifPresent(result -> RegistryUtil.recipeBuildingContext(/*? if >=1.19.3 {*/result.tags()/*?} else {*//*RegistryUtil.tagContent(result.tags())*//*?}*/));
            //?} else {
            /*RegistryUtil.recipeBuildingContext(umc$tagManager/^? if >=1.16 {^/.getTags()/^?}^/./^? if >=1.17 {^/getOrEmpty(Registry.ITEM_REGISTRY)/^?} else {^//^getItems()^//^?}^/);
            *///?}
        }
        try {
            CommonEvents.Hooks.recipes(new RegisterRecipeEvent(builder/*? if >=1.18.2 {*/, builder1/*?}*/));
        } finally {
            RegistryUtil.recipeBuildingContext(null);
        }
    }

    @Override
    public void umc$setTagManager(TagManager tagManager) {
        this.umc$tagManager = tagManager;
    }
}
