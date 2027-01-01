package cam72cam.mod.gui.helpers;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.platform.client.Matrices;
import cam72cam.mod.render.opengl.GuiModels;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.text.PlayerMessage;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
//? if >=26.4 {
/*import net.minecraft.client.gui.GuiPipeline;
*///?} else
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix3x2f;
import util.Matrix4;

import java.net.URI;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;

/** Common GUI functions that don't really fit anywhere else */
public class GUIHelpers {
    /** Standard 54 slot chest UI */
    public static final Identifier CHEST_GUI_TEXTURE = new Identifier("minecraft", "textures/gui/container/generic_54.png");

    /**
     * Assuming that we're on a single-thread model
     * Internal function, don't use
     */
    private static final Deque<Map<String, BiConsumer<Integer, Integer>>> delayedRenderFunctions = new ArrayDeque<>();

    /** Of the screen or overlay which is drawn at the moment */
    public static GuiGraphics graphics = null;

    /**
     * Minecraft only collects what is on the screen, so what has been applied with a RenderState has to be handed over.
     */
    private static void draw(Matrix3x2f transform, Runnable draw) {
        if (graphics == null) {
            return;
        }
        GuiModels.finish();
        ScreenRectangle current = graphics.scissorStack.peek();
        ScreenRectangle scissor = GuiModels.scissor(RenderContext.currentState.get(), current);
        boolean limited = scissor != null && scissor != current;
        if (limited) {
            graphics.scissorStack.push(scissor);
        }
        graphics.pose().pushMatrix();
        graphics.pose().mul(transform);
        draw.run();
        graphics.pose().popMatrix();
        if (limited) {
            graphics.scissorStack.pop();
        }
    }

    private static void draw(Runnable draw) {
        draw(Matrices.flat(Matrices.modelView()), draw);
    }

    /** Draw a solid color block */
    public static void drawRect(int x, int y, int width, int height, int color) {
        draw(() -> graphics.fill(x, y, x + width, y + height, color));
    }

    /** Draw a full image (tex) at coords with given width/height */
    public static void texturedRect(Identifier tex, int x, int y, int width, int height) {
        draw(() -> graphics.blit(/*? if >=26.4 {*//*GuiPipeline.TEXTURED*//*?} else {*/RenderPipelines.GUI_TEXTURED/*?}*/, tex.internal, x, y, 0, 0, width, height, 1, 1, 1, 1));
    }

    /** Everything on the screen is drawn in the order in which it is collected */
    public static void flush() {
        GuiModels.finish();
    }

    /** Draw a part of a texture with 256 x 256 pixels at its real size */
    public static void drawTexture(GuiGraphics graphics, net.minecraft.resources.Identifier texture, int x, int y, int u, int v, int width, int height) {
        GuiModels.finish();
        graphics.blit(/*? if >=26.4 {*//*GuiPipeline.TEXTURED*//*?} else {*/RenderPipelines.GUI_TEXTURED/*?}*/, texture, x, y, u, v, width, height, 256, 256);
    }

    /** Draw fluid block at coords */
    public static void drawFluid(Fluid fluid, int x, int y, int width, int height) {
        FluidVariant variant = FluidVariant.of(fluid.internal.getFirst());
        //? if >=26.1 {
        /*TextureAtlasSprite sprite = variant.isBlank() ? null : Minecraft.getInstance().getModelManager().getFluidStateModelSet()
                                                                          .get(variant.getFluid().defaultFluidState()).stillMaterial().sprite();
        *///?} else
        TextureAtlasSprite sprite = variant.isBlank() ? null : FluidVariantRendering.getSprite(variant);
        if (sprite != null) {
            drawSprite(sprite, FluidVariantRendering.getColor(variant), x, y, width, height);
        }
    }

    /** Draw a texture sprite at coords, tinted with col  */
    private static void drawSprite(TextureAtlasSprite sprite, int col, int x, int y, int width, int height) {
        int iW = sprite.contents().width();
        int iH = sprite.contents().height();
        ScreenRectangle area = new ScreenRectangle(x, y, width, height);
        draw(() -> {
            // Whole tiles, of which only a part is visible at the border
            graphics.scissorStack.push(area.transformMaxBounds(graphics.pose()));
            for (int offY = 0; offY < height; offY += iH) {
                for (int offX = 0; offX < width; offX += iW) {
                    graphics.blitSprite(/*? if >=26.4 {*//*GuiPipeline.TEXTURED*//*?} else {*/RenderPipelines.GUI_TEXTURED/*?}*/, sprite, x + offX, y + offY, iW, iH, ARGB.opaque(col));
                }
            }
            graphics.scissorStack.pop();
        });
    }

    /** Draw the fluid in a tank with a black background at % full */
    public static void drawTankBlock(int x, int y, int width, int height, Fluid fluid, float percentFull) {
        drawTankBlock(x, y, width, height, fluid, percentFull, true, 0x00000000);
    }

    /** Draw the fluid in a tank with a colored background at % full */
    public static void drawTankBlock(int x, int y, int width, int height, Fluid fluid, float percentFull, boolean drawBackground, int color) {
        if (drawBackground) {
            drawRect(x, y, width, height, 0xFF000000);
        }

        if (percentFull > 0 && fluid != null) {
            int fullHeight = Math.max(1, (int) (height * percentFull));
            drawFluid(fluid, x, y + height - fullHeight, width, fullHeight);
            drawRect(x, y + height - fullHeight, width, fullHeight, color);
        }
    }

    /** Draw a left-aligned shadowed string */
    public static void drawString(String text, int x, int y, int color) {
        drawString(text, x, y, color, new Matrix4());
    }
    public static void drawString(String text, int x, int y, int color, Matrix4 matrix) {
        drawText(text, x, y, color, matrix);
    }

    /** Draw a shadowed string offset from the center of coords */
    public static void drawCenteredString(String text, int x, int y, int color) {
        drawCenteredString(text, x, y, color, new Matrix4());
    }
    public static void drawCenteredString(String text, int x, int y, int color, Matrix4 matrix) {
        drawText(text, x - getTextWidth(text) / 2f, y, color, matrix);
    }

    private static void drawText(String text, float x, int y, int color, Matrix4 matrix) {
        Font font = Minecraft.getInstance().font;
        draw(transform(matrix).translate(x, y), () -> graphics.drawString(font, text, 0, 0, Batches.opaque(color), false));
    }

    private static Matrix3x2f transform(Matrix4 matrix) {
        return Matrices.flat(Matrices.modelView().mul(matrix.copy().transpose().convertToMoj()));
    }

    /** Gat a string's internal width for further use */
    public static int getTextWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    /** Internal, how many real pixels one of the screen has */
    public static int getScaleFactor() {
        return Minecraft.getInstance().getWindow().getGuiScale();
    }

    /** Screen Width in pixels (std coords) */
    public static int getScreenWidth() {
        return Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    /** Screen Height in pixels (std coords) */
    public static int getScreenHeight() {
        return Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }

    /** Draw a Item at the given coords */
    public static void drawItem(ItemStack stack, int x, int y) {
        drawItem(stack, x, y, new Matrix4());
    }

    public static void drawItem(ItemStack stack, int x, int y, Matrix4 matrix) {
        Matrix3x2f transform = transform(matrix);
        if (Math.abs(transform.m00() - 1) < 0.01 && Math.abs(transform.m11() - 1) < 0.01) {
            draw(transform, () -> graphics.renderItem(stack.internal(), x, y));
            return;
        }
        // The game would draw it in its normal size and then stretch the image
        RenderState state = new RenderState().stage(RenderContext.Stage.GUI);
        state.model_view().multiply(matrix);
        net.minecraft.world.item.ItemStack internal = stack.internal().copy();
        //? if >=26.3 {
        /*GuiModels.collect(state, Batches.usesBlockLight(internal) ? com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_3D
                                                                  : com.mojang.blaze3d.platform.Lighting.Entry.ITEMS_FLAT, later -> {
        *///?} else
        GuiModels.collect(state, later -> {
            try (cam72cam.mod.util.With ignored = RenderContext.apply(later)) {
                PoseStack pose = new PoseStack();
                pose.translate(x + 8, y + 8, 150);
                pose.scale(16, -16, 16);
                Batches.drawItem(internal, 15728880, ItemDisplayContext.GUI, pose);
            }
        });
    }

    /** Try to open an external link in player's browser */
    public static void openLink(String url){
        if (Minecraft.getInstance().screen != null) {
            Screen.defaultHandleClickEvent(new ClickEvent.OpenUrl(URI.create(url)), Minecraft.getInstance(), Minecraft.getInstance().screen);
        } else {
            ModCore.error("Trying to open a link outside a screen: %s", url);
            if (MinecraftClient.isReady() && MinecraftClient.getPlayer() != null) {
                MinecraftClient.getPlayer().sendMessage(PlayerMessage.url(url));
            }
        }
    }

    /** Try to open an external link in player's browser */
    public static void openFile(String path){
        if (Minecraft.getInstance().screen != null) {
            Screen.defaultHandleClickEvent(new ClickEvent.OpenFile(path), Minecraft.getInstance(), Minecraft.getInstance().screen);
        } else {
            ModCore.error("Trying to open a file outside a screen: %s", path);
            if (MinecraftClient.isReady() && MinecraftClient.getPlayer() != null) {
                MinecraftClient.getPlayer().sendMessage(PlayerMessage.direct("Please check this location on your computer: " + path));
            }
        }
    }

    /**
     * Draw a Minecraft-style tooltip at cursor's pos
     * Only use in IScreen.draw()!
     * */
    public static void drawTooltipAtCursor(List<String> content) {
        if (delayedRenderFunctions.peek() != null && Minecraft.getInstance().screen != null) {
            //Use map to ensure only 1 tooltip is drawn
            delayedRenderFunctions.peek().put("tooltip", (x, y) ->{
                List<Component> components = content.stream()
                                                    .map(Component::literal)
                                                    .collect(Collectors.toList());
                graphics.setTooltipForNextFrame(Minecraft.getInstance().font, components, Optional.empty(), x, y);
            });
        } else {
            ModCore.error("Trying to call drawTooltipAtCursor outside any IScreen.draw(), which isn't allowed!");
        }
    }

    /** Internal */
    public static void initDelayed() {
        delayedRenderFunctions.push(new Object2ObjectArrayMap<>(4));
    }

    /** Internal */
    public static void runDelayed(int mouseX, int mouseY) {
        if (!delayedRenderFunctions.isEmpty()) {
            delayedRenderFunctions.pop().values().forEach(consumer -> consumer.accept(mouseX, mouseY));
        } else {
            ModCore.error("Trying to call runDelayed without initialized state!");
        }
    }
}
