package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.texture.TextureCreator;
import net.minecraft.resource.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the sprites of the mods to the atlas of the blocks */
@Mixin(SpriteAtlasTexture.class)
public class MixinSpriteAtlasTexture {
    @Inject(method = "method_10315", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/texture/TextureCreator;create(Lnet/minecraft/client/texture/SpriteAtlasTexture;)V", shift = At.Shift.AFTER))
    private void sprites(ResourceManager manager, TextureCreator creator, CallbackInfo ci) {
        if ((Object) this == MinecraftClient.getInstance().getSpriteAtlasTexture()) {
            ClientEvents.Hooks.sprites();
        }
    }
}
