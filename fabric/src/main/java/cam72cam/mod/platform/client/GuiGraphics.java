package cam72cam.mod.platform.client;

//? if <1.20 {
/*import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

/^* The part of Minecraft's class of the same name (since 1.20) which this mod draws with ^/
public class GuiGraphics {
    private final PoseStack pose;

    public GuiGraphics(PoseStack pose) {
        this.pose = pose;
    }

    public GuiGraphics(Minecraft minecraft, MultiBufferSource.BufferSource buffers) {
        this(new PoseStack());
    }

    public PoseStack pose() {
        return pose;
    }

    public void fill(int x1, int y1, int x2, int y2, int color) {
        GuiComponent.fill(pose, x1, y1, x2, y2, color);
    }

    /^* Fills in front of everything that has been drawn, like the layer RenderType.guiOverlay() ^/
    public void fillOverlay(int x1, int y1, int x2, int y2, int color) {
        RenderSystem.disableDepthTest();
        fill(x1, y1, x2, y2, color);
        RenderSystem.enableDepthTest();
    }

    public void blit(ResourceLocation texture, int x, int y, int u, int v, int width, int height) {
        bind(texture);
        GuiComponent.blit(pose, x, y, 0, u, v, width, height, 256, 256);
    }

    public void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int uWidth, int vHeight, int textureWidth, int textureHeight) {
        bind(texture);
        GuiComponent.blit(pose, x, y, width, height, u, v, uWidth, vHeight, textureWidth, textureHeight);
    }

    public void blit(int x, int y, int z, int width, int height, TextureAtlasSprite sprite) {
        bind(sprite./^? if >=1.19.3 {^/atlasLocation()/^?} else {^//^atlas().location()^//^?}^/);
        GuiComponent.blit(pose, x, y, z, width, height, sprite);
    }

    private static void bind(ResourceLocation texture) {
        //? if >=1.17 {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, texture);
        //?} else {
        /^RenderSystem.color4f(1, 1, 1, 1);
        Minecraft.getInstance().getTextureManager().bind(texture);
        ^///?}
    }

    public void drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        if (shadow) {
            font.drawShadow(pose, text, x, y, color);
        } else {
            font.draw(pose, text, x, y, color);
        }
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color) {
        GuiComponent.drawCenteredString(pose, font, text, x, y, color);
    }

    public void renderItem(ItemStack stack, int x, int y) {
        //? if >=1.17 {
        Matrices.keepModelView(() -> Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(/^? if >=1.19.4 {^/pose, /^?}^/stack, x, y));
        //?} else {
        /^Minecraft.getInstance().getItemRenderer().renderAndDecorateItem(stack, x, y);
        ^///?}
    }

    public void renderTooltip(Font font, ItemStack stack, int x, int y) {
        Screen screen = Minecraft.getInstance().screen;
        //? if >=1.17 {
        screen.renderTooltip(pose, screen.getTooltipFromItem(stack), stack.getTooltipImage(), x, y);
        //?} else {
        /^screen.renderComponentTooltip(pose, screen.getTooltipFromItem(stack), x, y);
        ^///?}
    }

    //? if >=1.17 {
    public void renderTooltip(Font font, List<Component> lines, Optional<net.minecraft.world.inventory.tooltip.TooltipComponent> image, int x, int y) {
        Minecraft.getInstance().screen.renderTooltip(pose, lines, image, x, y);
    }
    //?} else {
    /^public void renderTooltip(Font font, List<Component> lines, Optional<Object> image, int x, int y) {
        Minecraft.getInstance().screen.renderComponentTooltip(pose, lines, x, y);
    }
    ^///?}
}
*///?}
