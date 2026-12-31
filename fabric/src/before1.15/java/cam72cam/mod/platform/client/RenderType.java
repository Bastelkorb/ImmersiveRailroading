package cam72cam.mod.platform.client;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;

/** The states that Minecraft has classes for since 1.15, on top of what is active while it draws entities */
public enum RenderType {
    CUTOUT(false),
    TRANSLUCENT(true);

    private final boolean blend;

    RenderType(boolean blend) {
        this.blend = blend;
    }

    public static RenderType cutout() {
        return CUTOUT;
    }

    public static RenderType cutoutMipped() {
        return CUTOUT;
    }

    public static RenderType translucent() {
        return TRANSLUCENT;
    }

    public void setupRenderState() {
        Minecraft.getInstance().getTextureManager().bind(TextureAtlas.LOCATION_BLOCKS);
        GlStateManager.enableAlphaTest();
        if (blend) {
            GlStateManager.enableBlend();
            GlStateManager.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                                             GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        }
    }

    public void clearRenderState() {
        if (blend) {
            GlStateManager.disableBlend();
        }
    }
}
