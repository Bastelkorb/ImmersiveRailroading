package cam72cam.mod.platform.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * The part of Minecraft's class of the same name (since 1.20) which this mod draws with.
 * Screens only use the matrix of OpenGL here, so the pose is always empty.
 */
public class GuiGraphics {
    private final PoseStack pose = new PoseStack();

    private GuiGraphics() {
    }

    public GuiGraphics(Minecraft minecraft, MultiBufferSource.BufferSource buffers) {
        this();
    }

    public static GuiGraphics current() {
        return new GuiGraphics();
    }

    public PoseStack pose() {
        return pose;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        GuiComponent.fill(x1, y1, x2, y2, color);
    }

    /** Fills in front of everything that has been drawn, like the layer RenderType.guiOverlay() */
    public void fillOverlay(int x1, int y1, int x2, int y2, int color) {
        RenderSystem.disableDepthTest();
        fill(x1, y1, x2, y2, color);
        RenderSystem.enableDepthTest();
    }

    public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
        bind(texture);
        GuiComponent.blit(x, y, 0, u, v, width, height, 256, 256);
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int uWidth, int vHeight, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(x, y, width, height, u, v, uWidth, vHeight, textureWidth, textureHeight);
    }

    public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite) {
        bind(sprite.atlas().location());
        GuiComponent.blit(x, y, z, width, height, sprite);
    }

    private static void bind(ResourceLocation texture) {
        RenderSystem.color4f(1, 1, 1, 1);
        Minecraft.getInstance().getTextureManager().bind(texture);
    }

    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawShadow(text.getColoredString(), x, y, color);
        } else {
            font.draw(text.getColoredString(), x, y, color);
        }
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color) {
        font.drawShadow(text, x - font.width(text) / 2, y, color);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y);
    }

    public void renderTooltip(Font font, ItemStack stack, int x, int y) {
        Screen screen = Minecraft.getInstance().screen;
        screen.renderTooltip(screen.getTooltipFromItem(stack), x, y);
    }

    public void renderTooltip(Font font, List<Component> lines, Optional<Object> image, int x, int y) {
        Minecraft.getInstance().screen.renderTooltip(lines.stream().map(Component::getColoredString).collect(Collectors.toList()), x, y);
    }
}
