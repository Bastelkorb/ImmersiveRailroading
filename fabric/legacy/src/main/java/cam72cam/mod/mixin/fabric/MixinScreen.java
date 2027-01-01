package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets the mods use the mouse before a screen does */
@Mixin(Screen.class)
public class MixinScreen {
    @WrapWithCondition(method = "handleInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;handleMouse()V"))
    private boolean handleMouse(Screen screen) {
        return ClientEvents.Hooks.guiMouse();
    }
}
