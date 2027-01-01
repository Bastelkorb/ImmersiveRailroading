package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import java.util.List;
import net.minecraft.client.gui.hud.DebugHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Additional lines on the right side of F3 */
@Mixin(DebugHud.class)
public class MixinDebugHud {
    @Inject(method = "getRightText", at = @At("RETURN"))
    private void rightText(CallbackInfoReturnable<List<String>> cir) {
        ClientEvents.Hooks.debugText(cir.getReturnValue());
    }
}
