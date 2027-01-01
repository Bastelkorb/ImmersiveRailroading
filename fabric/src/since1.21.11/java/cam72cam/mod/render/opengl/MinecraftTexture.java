package cam72cam.mod.render.opengl;

import cam72cam.mod.resource.Identifier;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import net.minecraft.client.Minecraft;
//? if >=26.4 {
/*import net.minecraft.client.renderer.texture.TextureHandle;
import net.minecraft.client.renderer.texture.TextureProvider2d;
*///?} else {
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.SimpleTexture;
//?}
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.server.packs.resources.ResourceManager;

import java.io.IOException;
import java.io.InputStream;

public class MinecraftTexture implements Texture {
    private final Identifier id;

    public MinecraftTexture(Identifier id) {
        this.id = id;
    }

    //? if >=26.4 {
    /*private TextureHandle texture() {
        TextureManager texManager = Minecraft.getInstance().getTextureManager();

        // It would load the texture on its own, and show a missing one instead of asking us
        if (!texManager.byPath.containsKey(id.internal)) {
            texManager.registerProvider(id.internal, new TextureProvider2d() {
                @Override
                public TextureContents prepareState(ResourceManager manager, net.minecraft.resources.Identifier location) throws IOException {
                    if (manager.getResource(location).isPresent()) {
                        return super.prepareState(manager, location);
                    }
                    // Fallback to zips
                    try (InputStream stream = MinecraftTexture.this.id.getResourceStream()) {
                        return new TextureContents(NativeImage.read(stream), null);
                    }
                }
            });
        }
        return texManager.getTexture(id.internal);
    }
    *///?} else {
    private AbstractTexture texture() {
        TextureManager texManager = Minecraft.getInstance().getTextureManager();

        // It would load the texture on its own, and show a missing one instead of asking us
        AbstractTexture tex = texManager.byPath.get(id.internal);
        if (tex == null) {
            texManager.registerAndLoad(id.internal, new SimpleTexture(id.internal) {
                @Override
                public TextureContents loadContents(ResourceManager manager) throws IOException {
                    if (manager.getResource(resourceId()).isPresent()) {
                        return super.loadContents(manager);
                    }
                    // Fallback to zips
                    try (InputStream stream = MinecraftTexture.this.id.getResourceStream()) {
                        return new TextureContents(NativeImage.read(stream), null);
                    }
                }
            });
            tex = texManager.getTexture(id.internal);
        }
        return tex;
    }
    //?}

    @Override
    public GpuTextureView getTexView() {
        return texture()./*? if >=26.4 {*//*textureView*//*?} else {*/getTextureView/*?}*/();
    }

    @Override
    public GpuSampler getSampler() {
        return texture()./*? if >=26.4 {*//*sampler*//*?} else {*/getSampler/*?}*/();
    }
}
