package cam72cam.mod.mixin.fix.direct_draw_call;

//? if >=1.21.4 {
/*import cam72cam.mod.render.ShaderHelper;
import cam72cam.mod.render.opengl.RenderContext;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.WeatherEffectRenderer;
import net.minecraft.client.renderer.WorldBorderRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* What decides about writing the depth is part of the render type since 1.21.2, see MixinLevelRenderer for older versions ^/
@Mixin({WeatherEffectRenderer.class/^? if <1.21.11 {^/, WorldBorderRenderer.class/^?}^/})
public class MixinWeatherRenderer {
    @ModifyExpressionValue(method = "render*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;useShaderTransparency()Z"))
    private boolean allowDepthMask(boolean original) {
        return original || RenderContext.hasDeferred() && !ShaderHelper.isIrisShaderEnabled();
    }
}
*///?}
