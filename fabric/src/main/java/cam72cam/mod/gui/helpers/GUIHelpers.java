package cam72cam.mod.gui.helpers;

//? if >=1.16 {
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
//?}
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.render.opengl.BlendMode;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.render.opengl.Shaders;
import cam72cam.mod.render.opengl.Vertices;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.text.PlayerMessage;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.*;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
import net.minecraft.client.renderer.GameRenderer;
//? if >=1.17
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.inventory.InventoryMenu;
import org.lwjgl.opengl.GL32;
import util.Matrix4;

import java.util.*;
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

    //Initial value
    public static GuiGraphics graphics
            = /*? if >=1.16 {*/new GuiGraphics(Minecraft.getInstance(), Minecraft.getInstance().gameRenderer.renderBuffers.bufferSource())/*?} else {*//*GuiGraphics.current()*//*?}*/;

    /** Draw a solid color block */
    public static void drawRect(int x, int y, int width, int height, int color) {
//        try (With ctx = RenderContext.apply(
//                new RenderState()
//                        .color(1, 1, 1, 1)
//                        .texture(Texture.NO_TEXTURE)
//                        .blend(new BlendMode(BlendMode.GL_SRC_ALPHA, BlendMode.GL_ONE_MINUS_SRC_ALPHA))
//        )) {
            graphics.fill(x, y, x + width, y + height, color);
            flush();
//        }
    }

    /** Draw a full image (tex) at coords with given width/height */
    public static void texturedRect(Identifier tex, int x, int y, int width, int height) {
        // X Y, U V, UW VH, W H, TW TH
        // AbstractGui.blit(x, y, 0, 0, 1, 1, width, height, 1, 1);
        // X Y, W H, U V, UW VH, TW TH
        //? if >=1.21.4 {
        /*graphics.blit(net.minecraft.client.renderer.RenderType::guiTextured, tex.internal, x, y, 0, 0, width, height, 1, 1, 1, 1);
        flush();
        *///?} else {
        //? if >=1.17
        RenderSystem.setShaderTexture(0, tex.internal);
        graphics.blit(tex.internal, x, y, width, height, 0, 0, 1, 1, 1, 1);
        //?}
    }

    /** Minecraft collects what it draws in 2D since 1.21.2, while the other half of our screens is drawn right away */
    public static void flush() {
        //? if >=1.21.4
        /*graphics.flush();*/
    }

    /** Draw a part of a texture with 256 x 256 pixels at its real size */
    public static void drawTexture(GuiGraphics graphics, net.minecraft.resources.ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
        graphics.blit(/*? if >=1.21.4 {*//*net.minecraft.client.renderer.RenderType::guiTextured, *//*?}*/texture, x, y, u, v, width, height/*? if >=1.21.4 {*//*, 256, 256*//*?}*/);
        //? if >=1.21.4
        /*graphics.flush();*/
    }

    /** Draw fluid block at coords */
    public static void drawFluid(Fluid fluid, int x, int y, int width, int height) {
        //? if >=1.16 {
        FluidVariant variant = FluidVariant.of(fluid.internal.getFirst());
        TextureAtlasSprite sprite = variant.isBlank() ? null : FluidVariantRendering.getSprite(variant);
        if (sprite != null) {
            drawSprite(sprite, FluidVariantRendering.getColor(variant), x, y, width, height);
        }
        //?} else {
        /*net.minecraft.world.level.material.Fluid internal = fluid.internal.get(0);
        var renderer = net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry.INSTANCE.get(internal);
        if (renderer != null) {
            // The color of water depends on the biome, this is the one of most of them
            int color = internal == net.minecraft.world.level.material.Fluids.WATER ? 0x3F76E4 : renderer.getFluidColor(null, null, internal.defaultFluidState());
            drawSprite(renderer.getFluidSprites(null, null, internal.defaultFluidState())[0], color | 0xFF000000, x, y, width, height);
        }
        *///?}
    }

    /** Draw a texture sprite at coords, tinted with col  */
    private static void drawSprite(TextureAtlasSprite sprite, int col, int x, int y, int width, int height) {
        double zLevel = 0;
        flush();

        //? if >=1.17 {
        ShaderInstance oldShader = RenderSystem.getShader();
        Shaders.use(Shaders.positionTexColor());
        RenderSystem.setShaderTexture(0, InventoryMenu.BLOCK_ATLAS);
        //?} else {
        /*RenderSystem.color4f(1, 1, 1, 1);
        Minecraft.getInstance().getTextureManager().bind(InventoryMenu.BLOCK_ATLAS);
        *///?}
        int iW = sprite./*? if >=1.19.3 {*/contents().width()/*?} else {*//*getWidth()*//*?}*/;
        int iH = sprite./*? if >=1.19.3 {*/contents().height()/*?} else {*//*getHeight()*//*?}*/;

        float minU = sprite.getU0();
        float minV = sprite.getV0();

        Tesselator tessellator = Tesselator.getInstance();
        BufferBuilder buffer = Vertices.begin(tessellator, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int offY = 0; offY < height; offY += iH) {
            double curHeight = Math.min(iH, height - offY);
            //? if >=1.20.2 {
            float maxVScaled = sprite.getV((float) (curHeight / iH));
            //?} else {
            /*float maxVScaled = sprite.getV(16.0 * curHeight / iH);
            *///?}
            for (int offX = 0; offX < width; offX += iW) {
                double curWidth = Math.min(iW, width - offX);
                //? if >=1.20.2 {
                float maxUScaled = sprite.getU((float) (curWidth / iW));
                //?} else {
                /*float maxUScaled = sprite.getU(16.0 * curWidth / iW);
                *///?}
                Vertices.positionTexColor(buffer, x + offX, y + offY, zLevel, minU, minV, col);
                Vertices.positionTexColor(buffer, x + offX, y + offY + curHeight, zLevel, minU, maxVScaled, col);
                Vertices.positionTexColor(buffer, x + offX + curWidth, y + offY + curHeight, zLevel, maxUScaled, maxVScaled, col);
                Vertices.positionTexColor(buffer, x + offX + curWidth, y + offY, zLevel, maxUScaled, minV, col);
            }
        }
        Vertices.drawWithShader(buffer);

        //? if >=1.17
        Shaders.use(oldShader);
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
        RenderState state = new RenderState().color(1, 1, 1, 1).alpha_test(true).stage(RenderContext.Stage.GUI);
        //Reset Z to prevent culling
        matrix.m23 = 0;
        state.model_view().multiply(matrix);
        state.depth_test(false);
        try (With with = RenderContext.apply(state)) {
            Font font = Minecraft.getInstance().font;
            Batches.drawText(font, text, x, y, color, Font.DisplayMode.SEE_THROUGH);
        }
    }

    /** Draw a shadowed string offset from the center of coords */
    public static void drawCenteredString(String text, int x, int y, int color) {
        drawCenteredString(text, x, y, color, new Matrix4());
    }
    public static void drawCenteredString(String text, int x, int y, int color, Matrix4 matrix) {
        RenderState state = new RenderState().color(1, 1, 1, 1).alpha_test(true).stage(RenderContext.Stage.GUI);
        //Reset Z to prevent culling
        matrix.m23 = 0;
        state.model_view().multiply(matrix);
        state.depth_test(false);
        try (With with = RenderContext.apply(state)) {
            Font font = Minecraft.getInstance().font;
            Batches.drawText(font, text, x - font.width(text) / 2f, y, color, Font.DisplayMode.SEE_THROUGH);
        }
    }

    /** Gat a string's internal width for further use */
    public static int getTextWidth(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    /** Internal, how many real pixels one of the screen has */
    public static int getScaleFactor() {
        return (int) Minecraft.getInstance().getWindow().getGuiScale();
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
        RenderState state = new RenderState()
                .color(1, 1, 1, 1)
                .alpha_test(false)
                .blend(new BlendMode(GL32.GL_SRC_ALPHA, GL32.GL_ONE_MINUS_SRC_ALPHA))
                .rescale_normal(true);
        //If it's handled by us then it'll be set to ITEM_IN_GUI later
        //Otherwise we don't care
//              .stage(RenderContext.Stage.GUI);
        state.model_view().multiply(matrix);
        try (With ctx = RenderContext.apply(state)) {
            graphics.renderItem(stack.internal(), x, y);
        }
    }

    /** Try to open an external link in player's browser */
    public static void openLink(String url){
        MutableComponent component = Component.literal("");
        component.setStyle(component.getStyle().withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url)));
        if (Minecraft.getInstance().screen != null) {
            Minecraft.getInstance().screen.handleComponentClicked(component.getStyle());
        } else {
            ModCore.error("Trying to open a link outside a screen: %s", url);
            if (MinecraftClient.isReady() && MinecraftClient.getPlayer() != null) {
                MinecraftClient.getPlayer().sendMessage(PlayerMessage.url(url));
            }
        }
    }

    /** Try to open an external link in player's browser */
    public static void openFile(String path){
        MutableComponent component = Component.literal("");
        component.setStyle(component.getStyle().withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, path)));
        if (Minecraft.getInstance().screen != null) {
            Minecraft.getInstance().screen.handleComponentClicked(component.getStyle());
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
                graphics.renderTooltip(Minecraft.getInstance().font, components, Optional.empty(), x, y);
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