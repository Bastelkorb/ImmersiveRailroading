package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
//? if >=1.21
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(/*? if >=26.3 {*//*net.minecraft.client.gui.Hud*//*?} else {*/Gui/*?}*/.class)
public class MixinGui {
    //? if >=26.4 {
    /*@Inject(method = "extractHotbarAndDecorations", at = @At("HEAD"))
    private void renderOverlay(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        ClientEvents.Hooks.overlay(graphics, graphics.deltaTracker().getGameTimeDeltaPartialTick(true));
    *///?} else if >=1.21 {
    @Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"))
    private void renderOverlay(GuiGraphics graphics, DeltaTracker delta, CallbackInfo ci) {
        ClientEvents.Hooks.overlay(graphics, delta.getGameTimeDeltaPartialTick(true));
    //?} else if >=1.20.5 {
    /*@Inject(method = "renderHotbarAndDecorations", at = @At("HEAD"))
    private void renderOverlay(GuiGraphics graphics, float partialTicks, CallbackInfo ci) {
        ClientEvents.Hooks.overlay(graphics, partialTicks);
    *///?} else if >=1.20 {
    /*@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;getPlayerMode()Lnet/minecraft/world/level/GameType;", ordinal = 0))
    private void renderOverlay(GuiGraphics graphics, float partialTicks, CallbackInfo ci) {
        ClientEvents.Hooks.overlay(graphics, partialTicks);
    *///?} else if <1.16 {
    /*@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;getPlayerMode()Lnet/minecraft/world/level/GameType;", ordinal = 0))
    private void renderOverlay(float partialTicks, CallbackInfo ci) {
        ClientEvents.Hooks.overlay(GuiGraphics.current(), partialTicks);
    *///?} else {
    /*@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;getPlayerMode()Lnet/minecraft/world/level/GameType;", ordinal = 0))
    private void renderOverlay(com.mojang.blaze3d.vertex.PoseStack pose, float partialTicks, CallbackInfo ci) {
        ClientEvents.Hooks.overlay(new GuiGraphics(pose), partialTicks);
    *///?}
    }
}
