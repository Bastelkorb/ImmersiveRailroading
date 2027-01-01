package cam72cam.mod.render.opengl;

import cam72cam.mod.gui.helpers.GUIHelpers;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.gui.render.state.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import org.jetbrains.annotations.Nullable;
import util.Matrix4;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Models on screens. Screens are only collected at first and drawn later on, everything which is not flat goes to an
 * image of its own there.
 */
public final class GuiModels extends PictureInPictureRenderer<GuiModels.Batch> {
    /** Models which are drawn without anything else in between */
    record Batch(int x0, int y0, int x1, int y1, ScreenRectangle scissorArea, ScreenRectangle bounds, Lighting.Entry lighting, int guiHeight, List<Runnable> draws) implements PictureInPictureRenderState {
        @Override
        public float scale() {
            return 1;
        }
    }

    private static GuiGraphics graphics = null;
    private static Batch open = null;
    private static boolean drawing = false;

    private GuiModels() {
    }

    public static void registerClientEvents() {
        SpecialGuiElementRegistry.register(context -> new GuiModels());
    }

    /**
     * Has to be asked before a model is drawn.
     *
     * @return false if it can be drawn right now, otherwise it is going to be drawn later on
     */
    public static boolean collect(RenderState state, Consumer<RenderState> draw) {
        return collect(state, Lighting.Entry.ITEMS_3D, draw);
    }

    /** @param lighting is the same for all of an image, as the game applies it when the image is drawn */
    public static boolean collect(RenderState state, Lighting.Entry lighting, Consumer<RenderState> draw) {
        if (state.stage != RenderContext.Stage.GUI || drawing) {
            return false;
        }
        GuiGraphics current = GUIHelpers.graphics;
        if (current == null) {
            return true;
        }
        ScreenRectangle scissor = current.scissorStack.peek();
        if (open == null || graphics != current || open.lighting != lighting || !Objects.equals(open.scissorArea, scissor)) {
            int width = current.guiWidth();
            int height = current.guiHeight();
            graphics = current;
            open = new Batch(0, 0, width, height, scissor, PictureInPictureRenderState.getBounds(0, 0, width, height, scissor),
                             lighting, height, new ArrayList<>());
            current.guiRenderState.submitPicturesInPictureState(open);
        }
        RenderState captured = state.clone();
        int scale = Minecraft.getInstance().getWindow().getGuiScale();
        // The image is not as deep as the screen was
        captured.model_view = new Matrix4().scale(scale, scale, 0.05).multiply(captured.model_view());
        open.draws.add(() -> draw.accept(captured));
        return true;
    }

    /** Whether the models which have been collected are drawn at the moment */
    static boolean isDrawing() {
        return drawing;
    }

    interface Element {
        GuiElementRenderState create(@Nullable ScreenRectangle scissor, ScreenRectangle visible);
    }

    /** Adds something flat to the screen */
    static void submit(RenderState state, ScreenRectangle bounds, Element element) {
        GuiGraphics current = GUIHelpers.graphics;
        if (current == null) {
            return;
        }
        ScreenRectangle scissor = scissor(state, current.scissorStack.peek());
        ScreenRectangle visible = scissor == null ? bounds : bounds.intersection(scissor);
        if (visible != null) {
            finish();
            current.guiRenderState.submitGuiElement(element.create(scissor, visible));
        }
    }

    /** The part of the screen which may be drawn on */
    public static ScreenRectangle scissor(RenderState state, @Nullable ScreenRectangle current) {
        if (state == null || state.scissor_test == null || !state.scissor_test || state.scissor_range == null) {
            return current;
        }
        ScreenRectangle own = new ScreenRectangle((int) state.scissor_range.getX(), (int) state.scissor_range.getY(),
                                                  (int) state.scissor_range.getWidth(), (int) state.scissor_range.getHeight());
        if (current == null) {
            return own;
        }
        ScreenRectangle both = current.intersection(own);
        return both != null ? both : ScreenRectangle.empty();
    }

    /** Draws a model now or later on, whichever is possible */
    public static void draw(RenderState state, Consumer<RenderState> draw) {
        if (!collect(state, draw)) {
            draw.accept(state);
        }
    }

    /** Something else is drawn, which the next models have to be on top of */
    public static void finish() {
        open = null;
    }

    @Override
    public Class<Batch> getRenderStateClass() {
        return Batch.class;
    }

    @Override
    protected void renderToTexture(Batch batch, PoseStack pose, SubmitNodeCollector collector) {
        drawing = true;
        Minecraft.getInstance().gameRenderer.lighting().setupFor(batch.lighting);
        int height = batch.guiHeight * Minecraft.getInstance().getWindow().getGuiScale();
        try (With ignored = RenderContext.drawOn(height)) {
            Batches.submit(collector, new PoseStack(), matrices -> batch.draws.forEach(Runnable::run));
        } finally {
            drawing = false;
        }
    }

    @Override
    protected String getTextureLabel() {
        return "UMC models";
    }
}
