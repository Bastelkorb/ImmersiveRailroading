package cam72cam.mod.render.opengl;

import cam72cam.mod.resource.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.ResourceTexture;
import net.minecraft.client.texture.TextureManager;
import net.minecraft.client.texture.TextureUtil;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import java.awt.image.BufferedImage;
import java.io.IOException;

public class MinecraftTexture implements Texture {
    private final Identifier id;

    public MinecraftTexture(Identifier id) {
        this.id = id;
    }

    @Override
    public int getId() {
        TextureManager texManager = MinecraftClient.getInstance().getTextureManager();

        net.minecraft.client.texture.Texture tex = texManager.getTexture(id.internal);
        //noinspection ConstantConditions
        if (tex == null) {
            try {
                Resource resource = MinecraftClient.getInstance().getResourceManager().getResource(id.internal);
                texManager.loadTexture(id.internal, new ResourceTexture(id.internal));
                tex = texManager.getTexture(id.internal);
            } catch (Exception ex) {
                // Pass
            }

            if (tex == null) {
                // Fallback to zips
                texManager.loadTexture(id.internal, new AbstractTexture() {
                    @Override
                    public void load(ResourceManager resourceManager) throws IOException {
                        BufferedImage bufferedimage = TextureUtil.create(id.getResourceStream());
                        TextureUtil.method_5860(this.getGlId(), bufferedimage, false, false);
                    }
                });
                tex = texManager.getTexture(id.internal);
            }
        }
        return tex.getGlId();
    }
}
