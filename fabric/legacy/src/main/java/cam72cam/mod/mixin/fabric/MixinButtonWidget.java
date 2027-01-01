package cam72cam.mod.mixin.fabric;

import cam72cam.mod.gui.screen.ColoredText;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Buttons with their own text color */
@Mixin(ButtonWidget.class)
public class MixinButtonWidget implements ColoredText {
    @Unique
    private int umc$textColor;

    @Override
    public void umc$setTextColor(int color) {
        this.umc$textColor = color;
    }

    @ModifyArg(method = "method_891", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/widget/ButtonWidget;drawCenteredString(Lnet/minecraft/client/font/TextRenderer;Ljava/lang/String;III)V"), index = 4)
    private int textColor(int original) {
        return this.umc$textColor == 0 ? original : this.umc$textColor;
    }
}
