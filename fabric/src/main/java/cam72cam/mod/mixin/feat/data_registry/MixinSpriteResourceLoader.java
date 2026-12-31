package cam72cam.mod.mixin.feat.data_registry;

import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.platform.RegisterTextureSpriteEvent;
import com.llamalad7.mixinextras.sugar.Local;
//? if >=1.19.3 {
import net.minecraft.client.renderer.texture.atlas.SpriteResourceLoader;
import net.minecraft.client.renderer.texture.atlas.SpriteSource;
//?}
//? if >=1.20.2
import net.minecraft.client.renderer.texture.atlas.SpriteSourceList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

//? if >=1.19.3 {
/**
 * Trigger our own sprite loader
 */
@Mixin(/*? if >=1.20.2 {*/SpriteSourceList/*?} else {*//*SpriteResourceLoader*//*?}*/.class)
public class MixinSpriteResourceLoader {
    @Inject(method = "load", at = @At("RETURN"))
    private static void inject(ResourceManager manager, ResourceLocation p_261709_, CallbackInfoReturnable<SpriteResourceLoader> cir,
                               @Local List<SpriteSource> list) {
        if(p_261709_.getPath().equals("blocks")) {
            //Only hack into main sprite
            ClientEvents.Hooks.sprites(new RegisterTextureSpriteEvent(list));
        }
    }
}
//?}
