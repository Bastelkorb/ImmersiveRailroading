package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class MixinGui {
    @Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"))
    private void renderOverlay(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        ClientEvents.Hooks.overlay(graphics, delta);
    }
}
