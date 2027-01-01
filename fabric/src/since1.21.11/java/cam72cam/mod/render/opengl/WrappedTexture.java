package cam72cam.mod.render.opengl;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
//? if >=26.4 {
/*import net.minecraft.client.renderer.texture.TextureHandle;
*///?} else
import net.minecraft.client.renderer.texture.AbstractTexture;

/** One of our textures for those who need one of the game. It still belongs to us. */
//? if >=26.4 {
/*public record WrappedTexture(GpuTextureView textureView, GpuSampler sampler) implements TextureHandle {
}
*///?} else {
public class WrappedTexture extends AbstractTexture {
    public WrappedTexture(GpuTextureView view, GpuSampler sampler) {
        this.texture = view.texture();
        this.textureView = view;
        this.sampler = sampler;
    }

    @Override
    public void close() {
    }
}
//?}
