package cam72cam.mod.platform.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
//? if >=1.15 {
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.blaze3d.vertex.PoseStack;
//?}
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws text and items at the current matrices of the game, right away instead of together with everything else */
public final class Batches {
    private static final int FULL_BRIGHT = 15728880;

    //? if >=1.21 {
    private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.ByteBufferBuilder(16 * 1024));
    //?} else if >=1.15 {
    /*private static final MultiBufferSource.BufferSource BUFFERS = MultiBufferSource.immediate(new com.mojang.blaze3d.vertex.BufferBuilder(16 * 1024));
    *///?}

    private Batches() {
    }

    public static void drawText(Font font, String text, float x, float y, int color, Font.DisplayMode mode) {
        //? if >=1.15 {
        font.drawInBatch(text, x, y, color, false, Matrices.identity(), BUFFERS, mode, 0, FULL_BRIGHT);
        BUFFERS.endBatch();
        //?} else
        /*font.draw(text, x, y, color);*/
    }

    public static void drawItem(ItemStack stack) {
        drawItem(stack, FULL_BRIGHT);
    }

    public static void drawItem(ItemStack stack, int light) {
        //? if >=1.15 {
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                                                               new PoseStack(), BUFFERS/*? if >=1.19.4 {*/, null, 0/*?} else if >=1.17 {*//*, 0*//*?}*/);
        BUFFERS.endBatch();
        //?} else {
        /*// The light is part of the state of OpenGL
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.NONE);
        *///?}
    }
}
