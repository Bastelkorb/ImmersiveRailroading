package cam72cam.mod.platform.client;

import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/** Draws text and items at the current matrices of the game, together with everything else that it collects */
public final class Batches {
    private static final int FULL_BRIGHT = 15728880;

    private static SubmitNodeCollector collector = null;

    private Batches() {
    }

    /** What the game collects in at the moment, if it does */
    public static @Nullable SubmitNodeCollector collector() {
        return collector;
    }

    /** Hands over all that is drawn meanwhile. The pose is all that matters, even within something else that we draw. */
    public static void submit(SubmitNodeCollector target, PoseStack pose, Consumer<PoseStack> draw) {
        SubmitNodeCollector old = collector;
        collector = target;
        try (With ignored = RenderContext.restoreView()) {
            PoseStack stack = new PoseStack();
            stack.last().set(pose.last());
            draw.accept(stack);
        } finally {
            collector = old;
        }
    }

    /** The matrices of the game stay as they are until it draws */
    private static PoseStack current() {
        PoseStack pose = new PoseStack();
        pose.mulPose(RenderContext.pose());
        return pose;
    }

    public static void drawText(Font font, String text, float x, float y, int color, Font.DisplayMode mode) {
        if (collector != null) {
            collector.submitText(current(), x, y, Component.literal(text).getVisualOrderText(), false, mode, FULL_BRIGHT, opaque(color), 0, 0);
        }
    }

    /** Colors without any transparency did not need to tell so before */
    public static int opaque(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    public static void drawItem(ItemStack stack) {
        drawItem(stack, FULL_BRIGHT);
    }

    public static void drawItem(ItemStack stack, int light) {
        drawItem(stack, light, ItemDisplayContext.NONE, new PoseStack());
    }

    public static void drawItem(ItemStack stack, int light, ItemDisplayContext context, PoseStack pose) {
        if (collector == null) {
            return;
        }
        PoseStack target = current();
        target.mulPose(pose.last().pose());
        state(stack, context).submit(target, collector, light, OverlayTexture.NO_OVERLAY, 0);
    }

    private static ItemStackRenderState state(ItemStack stack, ItemDisplayContext context) {
        Minecraft minecraft = Minecraft.getInstance();
        ItemStackRenderState state = new ItemStackRenderState();
        minecraft.getItemModelResolver().updateForTopItem(state, stack, context, minecraft.level, null, 0);
        return state;
    }

    /** Whether the item is not just a flat picture */
    public static boolean usesBlockLight(ItemStack stack) {
        return state(stack, ItemDisplayContext.GUI).usesBlockLight();
    }
}
