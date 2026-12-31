package cam72cam.mod.mixin.fabric;

import cam72cam.mod.platform.client.UMCFabricClient;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
public class MixinMinecraft {
    @WrapOperation(method = /*? if >=1.15 {*/"<init>"/*?} else {*//*"init"*//*?}*/, at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/repository/PackRepository;reload()V"))
    private void beforeFirstReload(PackRepository repository, Operation<Void> original) {
        UMCFabricClient.setupResources((Minecraft) (Object) this);
        original.call(repository);
    }
}
