package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

//? if >=1.21.11 {
/*@Mixin(net.minecraft.client.gui.components.debug.DebugEntrySystemSpecs.class)
public class MixinDebugScreenOverlay {
    //? if <26.4 {
    @org.spongepowered.asm.mixin.Shadow
    @org.spongepowered.asm.mixin.Final
    private static net.minecraft.resources.Identifier GROUP;
    //?}

    @Inject(method = "display", at = @At("TAIL"))
    private void addLines(net.minecraft.client.gui.components.debug.DebugScreenDisplayer displayer, net.minecraft.world.level.Level level,
                          net.minecraft.world.level.chunk.LevelChunk client, net.minecraft.world.level.chunk.LevelChunk server, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        // What follows the display is added, see GlobalRender
        List<String> lines = new ArrayList<>(List.of("Display: "));
        ClientEvents.Hooks.debugText(lines);
        displayer.addToGroup(/^? if >=26.4 {^//^net.minecraft.client.gui.components.debug.DebugGroups.SYSTEM_SPECS^//^?} else {^/GROUP/^?}^/, lines.subList(1, lines.size()));
    }
}
*///?} else {
@Mixin(DebugScreenOverlay.class)
public class MixinDebugScreenOverlay {
    @Inject(method = "getSystemInformation", at = @At("RETURN"))
    private void addLines(CallbackInfoReturnable<List<String>> cir) {
        ClientEvents.Hooks.debugText(cir.getReturnValue());
    }
}
//?}
