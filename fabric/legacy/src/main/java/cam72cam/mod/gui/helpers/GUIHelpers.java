package cam72cam.mod.gui.helpers;

import net.minecraft.client.gui.screen.Screen;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.text.PlayerMessage;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.platform.GlStateManager;
import cam72cam.mod.render.opengl.BlendMode;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.render.opengl.Texture;
import cam72cam.mod.resource.Identifier;
import it.unimi.dsi.fastutil.objects.Object2ObjectArrayMap;
import org.lwjgl.opengl.GL11;
import util.Matrix4;

import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.Window;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;

/** Common GUI functions that don't really fit anywhere else */
public class GUIHelpers {
    /** Standard 54 slot chest UI */
    public static final Identifier CHEST_GUI_TEXTURE = new Identifier("textures/gui/container/generic_54.png");
    /**
     * Assuming that we're on a single-thread model
     * Internal function, don't use
     */
    private static final Deque<Map<String, BiConsumer<Integer, Integer>>> delayedRenderFunctions = new ArrayDeque<>();
    // Internal hack for using Gui functions
    private static final DrawableHelper instance = new DrawableHelper();

    /** Draw a solid color block */
    public static void drawRect(int x, int y, int width, int height, int color) {
        try (With ctx = RenderContext.apply(
                new RenderState()
                        .color(1, 1, 1, 1)
                        .texture(Texture.NO_TEXTURE)
                        .blend(new BlendMode(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA))
                        .stage(RenderContext.Stage.GUI)
        )) {
            DrawableHelper.fill(x, y, x + width, y + height, color);
        }
    }

    /** Draw a full image (tex) at coords with given width/height */
    public static void texturedRect(Identifier tex, int x, int y, int width, int height) {
        try (With ctx = RenderContext.apply(
                new RenderState().texture(Texture.wrap(tex)).stage(RenderContext.Stage.GUI)
        )) {
            DrawableHelper.drawTexture(x, y, 0, 0, 1, 1, width, height, 1, 1);
        }
    }

    /** Draw fluid block at coords */
    public static void drawFluid(Fluid fluid, int x, int y, int width, int height) {
        Sprite sprite = net.minecraft.client.MinecraftClient.getInstance().getSpriteAtlasTexture().getSprite(fluid.internal.get(0).still);
        drawSprite(sprite, 0xFFFFFF, x, y, width, height);
    }

    /** This is kinda fun, we want to use the standard sprite drawer with a partial sprite! */
    private static class HackedSprite extends Sprite {
        HackedSprite() {
            super("unknown");
        }

        void setup(Sprite other, int width, int height) {
            this.copyData(other);
            this.width = width;
            this.height = height;
            int inX = (int) (x / getMinU());
            int inY = (int) (y / getMinV());
            this.reInitialize(inX, inY, x, y, rotation);
        }
    }
    private static final HackedSprite sprite = new HackedSprite();

    /** Draw a texture sprite at coords, tinted with col  */
    private static void drawSprite(Sprite sprite, int col, int x, int y, int width, int height) {
        double zLevel = 0;

        try (With ctx = RenderContext.apply(
                new RenderState()
                        .texture(Texture.wrap(new Identifier(SpriteAtlasTexture.BLOCK_ATLAS_TEX)))
                        .color((col >> 16 & 255) / 255.0f, (col >> 8 & 255) / 255.0f, (col & 255) / 255.0f, 1)
                        .stage(RenderContext.Stage.GUI)
        )) {
            int iW = sprite.getWidth();
            int iH = sprite.getHeight();

            for (int offY = 0; offY < height; offY += iH) {
                double curHeight = Math.min(iH, height - offY);
                for (int offX = 0; offX < width; offX += iW) {
                    double curWidth = Math.min(iW, width - offX);
                    GUIHelpers.sprite.setup(sprite, (int)curWidth, (int)curHeight);
                    instance.drawSprite(x + offX, y + offY, GUIHelpers.sprite, (int)curWidth, (int)curHeight);
                }
            }
        }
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

    /** Draw a shadowed string offset from the center of coords */
    public static void drawCenteredString(String text, int x, int y, int color) {
        drawCenteredString(text, x, y, color, new Matrix4());
    }
    public static void drawCenteredString(String text, int x, int y, int color, Matrix4 matrix) {
        drawString(text, x - net.minecraft.client.MinecraftClient.getInstance().textRenderer.getStringWidth(text) / 2, y, color, matrix);
    }

    /** Draw a left-aligned shadowed string */
    public static void drawString(String text, int x, int y, int color) {
        drawString(text, x, y, color, new Matrix4());
    }
    public static void drawString(String text, int x, int y, int color, Matrix4 matrix) {
        RenderState state = new RenderState().color(1, 1, 1, 1).alpha_test(true);
        state.model_view().multiply(matrix);
        state.stage(RenderContext.Stage.GUI);
        try (With ctx = RenderContext.apply(state)) {
            GlStateManager.color(1, 1, 1, 0);
            net.minecraft.client.MinecraftClient.getInstance().textRenderer.draw(text, x, y, color);
        }
    }

    /** Gat a string's internal width for further use */
    public static int getTextWidth(String text) {
        return net.minecraft.client.MinecraftClient.getInstance().textRenderer.getStringWidth(text);
    }

    /** Screen Width in pixels (std coords) */
    public static int getScreenWidth() {
        return new Window(net.minecraft.client.MinecraftClient.getInstance()).getWidth();
    }

    /** Screen Height in pixels (std coords) */
    public static int getScreenHeight() {
        return new Window(net.minecraft.client.MinecraftClient.getInstance()).getHeight();
    }

    /** Draw a Item at the given coords */
    public static void drawItem(ItemStack stack, int x, int y) {
        drawItem(stack, x, y, new Matrix4());
    }

    public static void drawItem(ItemStack stack, int x, int y, Matrix4 matrix) {
        RenderState state = new RenderState()
                .color(1, 1, 1, 1)
                .alpha_test(false)
                .blend(new BlendMode(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA))
                .rescale_normal(true);
        //If it's handled by us then it'll be set to ITEM_IN_GUI later
        //Otherwise we don't care
//              .stage(RenderContext.Stage.GUI);
        state.model_view().multiply(matrix);
        DiffuseLighting.enable();
        try (With ctx = RenderContext.apply(state)) {
            net.minecraft.client.MinecraftClient.getInstance().getItemRenderer().method_12455(stack.internal, x, y);
        }
        DiffuseLighting.disable();
    }

    /** Try to open an external link in player's browser */
    public static void openLink(String url){
        Text component = new LiteralText("");
        component.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url));
        if (net.minecraft.client.MinecraftClient.getInstance().currentScreen != null) {
            net.minecraft.client.MinecraftClient.getInstance().currentScreen.handleTextClick(component);
        } else {
            ModCore.error("Trying to open a link outside a screen: %s", url);
            if (MinecraftClient.isReady() && MinecraftClient.getPlayer() != null) {
                MinecraftClient.getPlayer().sendMessage(PlayerMessage.url(url));
            }
        }
    }

    /** Try to open an external link in player's browser */
    public static void openFile(String path){
        Text component = new LiteralText("");
        component.getStyle().setClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, path));
        if (net.minecraft.client.MinecraftClient.getInstance().currentScreen != null) {
            net.minecraft.client.MinecraftClient.getInstance().currentScreen.handleTextClick(component);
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
        if (delayedRenderFunctions.peek() != null) {
            //Use map to ensure only 1 tooltip is drawn
            delayedRenderFunctions.peek().put("tooltip", (x, y) ->{
                int width = getScreenWidth();
                int height = getScreenHeight();
                Screen screen = new Screen() {};
                screen.init(net.minecraft.client.MinecraftClient.getInstance(), width, height);
                screen.renderTooltip(content, x, y);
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
