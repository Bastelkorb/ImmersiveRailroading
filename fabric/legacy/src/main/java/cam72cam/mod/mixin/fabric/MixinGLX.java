package cam72cam.mod.mixin.fabric;

import cam72cam.mod.render.opengl.RenderContext;
import com.mojang.blaze3d.platform.GLX;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers the light, which cannot be asked for without switching the texture unit */
@Mixin(GLX.class)
public class MixinGLX {
    @Inject(method = "gl13MultiTexCoord2f", at = @At("HEAD"))
    private static void lightmap(int unit, float x, float y, CallbackInfo ci) {
        if (unit == GLX.lightmapTextureUnit) {
            RenderContext.lastLightX = x;
            RenderContext.lastLightY = y;
        }
    }
}
