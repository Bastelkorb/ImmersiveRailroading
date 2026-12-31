package cam72cam.mod.mixin.fabric;

//? if >=1.21.11 {
/*import cam72cam.mod.input.Keyboard;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* Our categories already have a name in the language files ^/
@Mixin(KeyMapping.Category.class)
public class MixinKeyMappingCategory {
    @ModifyReturnValue(method = "label", at = @At("RETURN"))
    private Component useOurName(Component original) {
        String name = Keyboard.getCategoryName((KeyMapping.Category) (Object) this);
        return name == null ? original : Component.translatable(name);
    }
}
*///?}
