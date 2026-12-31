package cam72cam.mod.render.opengl;

import cam72cam.mod.resource.Identifier;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.renderer.texture.TextureAtlas;

public interface Texture {
    Texture NO_TEXTURE = () -> null;
    Texture BLOCKS = wrap(new Identifier(TextureAtlas.LOCATION_BLOCKS));

    /** Null as long as there is none */
    GpuTextureView getTexView();

    default GpuSampler getSampler() {
        return RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    }

    /** What OpenGL knows it by, or -1 */
    default int getId() {
        return getTexView() != null && getTexView().texture() instanceof com.mojang.blaze3d.opengl.GlTexture texture ? texture.glId() : -1;
    }

    static Texture wrap(GpuTextureView view) {
        return () -> view;
    }

    static Texture wrap(Identifier id) {
        return new MinecraftTexture(id);
    }
}
