package cam72cam.immersiverailroading.gametest.mixin;

import cam72cam.immersiverailroading.gametest.InputScenario;
import cam72cam.mod.input.Keyboard;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the scenario hold keys down, the mod asks the window for them otherwise */
@Mixin(value = Keyboard.class, remap = false)
public class MixinKeyboard {
    @Inject(method = "isKeyBindingDown", at = @At("HEAD"), cancellable = true)
    private static void hold(KeyBinding key, CallbackInfoReturnable<Boolean> result) {
        if (InputScenario.isHeld(key.getTranslationKey())) {
            result.setReturnValue(true);
        }
    }
}
