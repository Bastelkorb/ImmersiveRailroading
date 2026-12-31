package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.util.RegistryUtil;
import cam72cam.mod.event.platform.RegisterBlockTagEvent;
import cam72cam.mod.event.platform.RegisterItemTagEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
//? if >=1.16
import net.minecraft.tags.TagLoader;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;
import java.util.Map;

/**
 * Used for posting <code>RegisterBlockTagEvent</code> and <code>RegisterItemTagEvent</code>
 * @see RegisterBlockTagEvent
 * @see RegisterItemTagEvent
 */
@Mixin(/*? if >=1.16 {*/TagLoader/*?} else {*//*net.minecraft.tags.TagCollection*//*?}*/.class)
public class MixinTagCollection {
    @Shadow
    @Final
    private String directory;

    //? if >=1.17 {
    @WrapMethod(method = "load")
    public Map<ResourceLocation, /*? if >=1.19.3 {*/List<TagLoader.EntryWithSource>/*?} else {*//*net.minecraft.tags.Tag.Builder*//*?}*/> onRegisterTag(ResourceManager p_144496_, Operation<Map<ResourceLocation, /*? if >=1.19.3 {*/List<TagLoader.EntryWithSource>/*?} else {*//*net.minecraft.tags.Tag.Builder*//*?}*/>> original) {
        Map<ResourceLocation, /*? if >=1.19.3 {*/List<TagLoader.EntryWithSource>/*?} else {*//*net.minecraft.tags.Tag.Builder*//*?}*/> map = original.call(p_144496_);
        umc$fire(map);
        return map;
    }
    //?} else {
    /*@org.spongepowered.asm.mixin.injection.Inject(method = "load", at = @org.spongepowered.asm.mixin.injection.At("HEAD"))
    public void onRegisterTag(Map<ResourceLocation, net.minecraft.tags.Tag.Builder> map, /^? if >=1.16 {^/org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<?>/^?} else {^//^org.spongepowered.asm.mixin.injection.callback.CallbackInfo^//^?}^/ ci) {
        umc$fire(map);
    }
    *///?}

    @org.spongepowered.asm.mixin.Unique
    private void umc$fire(Map<ResourceLocation, /*? if >=1.19.3 {*/List<TagLoader.EntryWithSource>/*?} else {*//*net.minecraft.tags.Tag.Builder*//*?}*/> map) {
        switch (this.directory) {
            case RegistryUtil.BLOCK_TAGS:
                CommonEvents.Hooks.blockTags(new RegisterBlockTagEvent(map));
                break;
            case RegistryUtil.ITEM_TAGS:
                CommonEvents.Hooks.itemTags(new RegisterItemTagEvent(map));
                break;
            default:
                //Waiting for more...
        }
    }
}
