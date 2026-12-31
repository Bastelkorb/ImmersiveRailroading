package cam72cam.mod.render.opengl;

import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.AbstractTexture;

/** One of our textures for those who need one of the game. It still belongs to us. */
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
