package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.event.platform.RegisterAdvancementEvent;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.sugar.Local;
//? if >=1.20.2
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ServerAdvancementManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Used for posting <code>RegisterAdvancementEvent</code>
 * @see RegisterAdvancementEvent
 */
@Mixin(ServerAdvancementManager.class)
public class MixinAdvancement {
    //? if >=1.21.4 {
    /*@org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private net.minecraft.core.HolderLookup.Provider registries;
    *///?}

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V",
            //? if >=1.20.2 {
            at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableMap$Builder;buildOrThrow()Lcom/google/common/collect/ImmutableMap;"))
            //?} else {
            /*at = @At(value = "NEW", target = "()Lnet/minecraft/advancements/AdvancementList;"))
            *///?}
    public void postAdvancementReload(Map<ResourceLocation, JsonElement> p_136034_, ResourceManager p_136035_, ProfilerFiller p_136036_, CallbackInfo ci,
                                      //? if >=1.20.2 {
                                      @Local ImmutableMap.Builder<ResourceLocation, AdvancementHolder> map) {
                                      //?} else {
                                      /*@Local(ordinal = 1) Map<ResourceLocation, net.minecraft.advancements.Advancement.Builder> map) {
                                      *///?}
        CommonEvents.Hooks.advancements(new RegisterAdvancementEvent(map/*? if >=1.21.4 {*//*, registries*//*?}*/));
    }
}
