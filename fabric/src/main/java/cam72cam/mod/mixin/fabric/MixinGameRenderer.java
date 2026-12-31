package cam72cam.mod.mixin.fabric;

//? if <1.18 {
/*import cam72cam.mod.render.opengl.RenderContext;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.datafixers.util.Pair;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

/^* Fabric API has an event for shaders since 1.18 ^/
@Mixin(GameRenderer.class)
public class MixinGameRenderer {
    @Inject(method = "reloadShaders", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z", ordinal = 0, remap = false))
    private void registerShader(ResourceManager manager, CallbackInfo ci, @Local(ordinal = 1) List<Pair<ShaderInstance, Consumer<ShaderInstance>>> shaders) throws IOException {
        shaders.add(Pair.of(new ShaderInstance(manager, "umc_core", DefaultVertexFormat.NEW_ENTITY), instance -> RenderContext.UMC_CORE = instance));
    }
}
*///?}
