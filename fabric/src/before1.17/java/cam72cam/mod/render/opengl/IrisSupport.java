package cam72cam.mod.render.opengl;

import com.mojang.blaze3d.platform.GlStateManager;
import net.coderbot.iris.texture.pbr.PBRTextureManager;
import org.lwjgl.opengl.GL11;

/** Only used while Iris draws with a shader pack */
class IrisSupport {
    private IrisSupport() {
    }

    /**
     * Iris only changes to the program for what is drawn next when the game itself draws. We draw without the game,
     * everything would go to the target of whatever came before and never be seen. So let the game draw nothing.
     */
    static void selectProgram() {
        GlStateManager._drawArrays(GL11.GL_TRIANGLES, 0, 0);
    }

    static void mapsChanged() {
        PBRTextureManager.notifyPBRTexturesChanged();
    }
}
