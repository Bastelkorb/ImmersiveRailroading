package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MixinMouseHandler {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private double accumulatedDX;

    @Shadow
    private double accumulatedDY;

    @Shadow
    private double xpos;

    @Shadow
    private double ypos;

    //? if <1.21.11 {
    @Shadow
    private int activeButton;
    //?}

    //? if >=1.21.11 {
    /*@Inject(method = "onButton", at = @At("HEAD"), cancellable = true)
    private void onClick(long window, net.minecraft.client.input.MouseButtonInfo info, int action, CallbackInfo ci) {
        int button = info.button();
    *///?} else {
    @Inject(method = "onPress", at = @At("HEAD"), cancellable = true)
    private void onClick(long window, int button, int action, int modifiers, CallbackInfo ci) {
    //?}
        if (window != minecraft.getWindow().getWindow() || minecraft.screen != null || minecraft.getOverlay() != null || minecraft.player == null) {
            return;
        }
        if (!ClientEvents.Hooks.click(button, action == InputConstants.PRESS)) {
            ci.cancel();
        }
    }

    @Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
    private void onScroll(long window, double horizontal, double vertical, CallbackInfo ci) {
        if (window != minecraft.getWindow().getWindow() || minecraft.screen != null || minecraft.getOverlay() != null || minecraft.player == null) {
            return;
        }
        if (!ClientEvents.Hooks.scroll(vertical)) {
            ci.cancel();
        }
    }

    @Inject(method = /*? if >=1.20.5 {*/"handleAccumulatedMovement"/*?} else {*//*"turnPlayer"*//*?}*/, at = @At("HEAD"))
    private void onMove(CallbackInfo ci) {
        ClientEvents.Hooks.mouseMoved(accumulatedDX, accumulatedDY);
    }

    //? if >=1.21.11 {
    /*@WrapWithCondition(
            method = "handleAccumulatedMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z")
    )
    private boolean onDragScreen(net.minecraft.client.gui.screens.Screen dragged, net.minecraft.client.input.MouseButtonEvent event, double dragX, double dragY) {
        int activeButton = event.button();
    *///?} else if >=1.21.4 {
    /*@WrapWithCondition(
            method = "handleAccumulatedMovement",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(DDIDD)Z")
    )
    private boolean onDragScreen(net.minecraft.client.gui.screens.Screen dragged, double mouseX, double mouseY, int button, double dragX, double dragY) {
    *///?} else {
    @WrapWithCondition(
            method = /*? if >=1.20.5 {*/"handleAccumulatedMovement"/*?} else {*//*"onMove"*//*?}*/,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;wrapScreenError(Ljava/lang/Runnable;Ljava/lang/String;Ljava/lang/String;)V", ordinal = 1)
    )
    //? if >=1.20.5 {
    private boolean onDragScreen(Runnable handler, String description, String screen) {
    //?} else {
    /*private boolean onDragScreen(Runnable handler, String description, String screen, long window, double xpos, double ypos) {
    *///?}
    //?}
        double x = xpos * minecraft.getWindow().getGuiScaledWidth() / minecraft.getWindow().getScreenWidth();
        double y = ypos * minecraft.getWindow().getGuiScaledHeight() / minecraft.getWindow().getScreenHeight();
        return ClientEvents.Hooks.guiMouse(ClientEvents.MouseAction.MOVE, x, y, activeButton, 0);
    }
}
