package cam72cam.mod.platform.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;

/** Draws text and items at the current matrices of the game, right away instead of together with everything else */
public final class Batches {
    private static final int FULL_BRIGHT = 15728880;
    private static final MultiBufferSource.BufferSource TEXT = MultiBufferSource.immediate(new ByteBufferBuilder(16 * 1024));

    /** What the game collects in before it draws. An item can draw other items, which needs another one. */
    private record Collector(SubmitNodeStorage nodes, MultiBufferSource.BufferSource buffers, FeatureRenderDispatcher dispatcher) {
        static Collector create() {
            Minecraft minecraft = Minecraft.getInstance();
            SubmitNodeStorage nodes = new SubmitNodeStorage();
            MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(new ByteBufferBuilder(64 * 1024));
            return new Collector(nodes, buffers, new FeatureRenderDispatcher(
                    nodes,
                    minecraft./*? if >=26.1 {*//*getModelManager*//*?} else {*/getBlockRenderer/*?}*/(),
                    buffers,
                    minecraft.getAtlasManager(),
                    minecraft.renderBuffers().outlineBufferSource(),
                    MultiBufferSource.immediate(new ByteBufferBuilder(1024)),
                    minecraft.font/*? if >=26.1 {*//*,
                    minecraft.gameRenderer.getGameRenderState()*//*?}*/
            ));
        }
    }

    private static final Deque<Collector> UNUSED = new ArrayDeque<>();

    private Batches() {
    }

    /** Draws once it is time for it, with the same matrices as now */
    public static void submit(SubmitNodeCollector collector, PoseStack pose, Consumer<PoseStack> draw) {
        // Nothing is put into the buffer
        collector.submitCustomGeometry(pose, RenderTypes.debugQuads(), (matrices, buffer) -> {
            PoseStack stack = new PoseStack();
            stack.last().set(matrices);
            draw.accept(stack);
        });
    }

    public static void drawText(Font font, String text, float x, float y, int color, Font.DisplayMode mode) {
        font.drawInBatch(text, x, y, opaque(color), false, Matrices.identity(), TEXT, mode, 0, FULL_BRIGHT);
        TEXT.endBatch();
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
        Minecraft minecraft = Minecraft.getInstance();
        ItemStackRenderState state = new ItemStackRenderState();
        minecraft.getItemModelResolver().updateForTopItem(state, stack, context, minecraft.level, null, 0);
        if (context == ItemDisplayContext.GUI) {
            minecraft.gameRenderer.getLighting().setupFor(state.usesBlockLight() ? Lighting.Entry.ITEMS_3D : Lighting.Entry.ITEMS_FLAT);
        }
        Collector collector = UNUSED.isEmpty() ? Collector.create() : UNUSED.pop();
        try {
            state.submit(pose, collector.nodes, light, OverlayTexture.NO_OVERLAY, 0);
            collector.dispatcher.renderAllFeatures();
            collector.buffers.endBatch();
        } finally {
            UNUSED.push(collector);
        }
    }
}
