package cam72cam.mod.mixin.fabric;

import cam72cam.mod.event.ClientEvents;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Fabric has no events for the mouse in screens in these versions */
@Mixin(MouseHandler.class)
public class MixinMouseHandlerScreens {
    // The first two are lambdas in onPress
    @WrapOperation(method = "method_1611", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(DDI)Z"))
    private boolean onClick(Screen screen, double x, double y, int button, Operation<Boolean> original) {
        return !ClientEvents.Hooks.guiMouse(ClientEvents.MouseAction.CLICK, x, y, button, 0) || original.call(screen, x, y, button);
    }

    @WrapOperation(method = "method_1605", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseReleased(DDI)Z"))
    private boolean onRelease(Screen screen, double x, double y, int button, Operation<Boolean> original) {
        return !ClientEvents.Hooks.guiMouse(ClientEvents.MouseAction.RELEASE, x, y, button, 0) || original.call(screen, x, y, button);
    }

    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDD)Z"))
    private boolean onScroll(Screen screen, double x, double y, double vertical, Operation<Boolean> original) {
        return !ClientEvents.Hooks.guiMouse(ClientEvents.MouseAction.SCROLL, x, y, -1, vertical) || original.call(screen, x, y, vertical);
    }
}
