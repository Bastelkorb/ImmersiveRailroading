package cam72cam.mod.mixin.fabric;

import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Loads the mods at the same points as Forge does, and lets them use the mouse before the game */
@Mixin(MinecraftClient.class)
public class MixinMinecraftClient {
    @Inject(method = "initializeGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MinecraftClient;reloadResources()V"))
    private void beforeResources(CallbackInfo ci) {
        ModCore.setupResources();
    }

    @Inject(method = "initializeGame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MinecraftClient;reloadResources()V", shift = At.Shift.AFTER))
    private void initialize(CallbackInfo ci) {
        ModCore.initialize();
    }

    @Inject(method = "initializeGame", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/client/MinecraftClient;setGlErrorMessage(Ljava/lang/String;)V", args = "ldc=Post startup"))
    private void finish(CallbackInfo ci) {
        ModCore.finish();
    }

    @WrapOperation(method = "tickMouse", at = @At(value = "INVOKE", target = "Lorg/lwjgl/input/Mouse;next()Z", remap = false))
    private boolean skipHandledEvents(Operation<Boolean> original) {
        boolean next;
        do {
            next = original.call();
        } while (next && !ClientEvents.Hooks.worldMouse());
        return next;
    }
}
