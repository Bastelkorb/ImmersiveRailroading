package cam72cam.mod.mixin.feat.iris_vertices;

import cam72cam.mod.render.opengl.ExtendedVertices;
import com.mojang.blaze3d.opengl.GlBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Our models with the vertex formats of shader packs */
@Mixin(targets = {"com.mojang.blaze3d.opengl.VertexArrayCache$Emulated", "com.mojang.blaze3d.opengl.VertexArrayCache$Separate"})
public class MixinVertexArrayCache {
    @Inject(method = "bindVertexArray", at = @At("HEAD"), cancellable = true)
    private void bindModel(VertexFormat format, GlBuffer buffer, CallbackInfo ci) {
        if (ExtendedVertices.bind(format, buffer)) {
            ci.cancel();
        }
    }
}
