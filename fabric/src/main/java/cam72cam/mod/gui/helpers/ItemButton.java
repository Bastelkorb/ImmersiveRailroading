package cam72cam.mod.gui.helpers;

import cam72cam.mod.item.ItemStack;
import cam72cam.mod.util.With;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.AbstractButton;
//? if >=1.17
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

/** Internal item button class */
public abstract class ItemButton extends AbstractButton {
    public ItemStack stack;

    public ItemButton(ItemStack stack, int x, int y) {
        super(x, y, 32, 32, /*? if >=1.16 {*/Component.literal("")/*?} else {*//*""*//*?}*/);
        this.stack = stack;
    }

    @Override
    //? if >=1.21.11 {
    /*protected void renderContents(GuiGraphics graphics/^? if <26.4 {^/, int mouseX, int mouseY, float partialTicks/^?}^/) {
        graphics.fill(getX(), getY(), getX() + 32, getY() + 32, 0xFFFFFFFF);
        graphics.pose().pushMatrix().translate(getX(), getY()).scale(2, 2);
        graphics.renderItem(stack.internal(), 0, 0);
        graphics.pose().popMatrix();
    }
    *///?} else {
    //? if >=1.20 {
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    //?} else if >=1.16 {
    /*public void render(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTicks) {
        GuiGraphics graphics = new GuiGraphics(pose);
    *///?} else {
    /*public void render(int mouseX, int mouseY, float partialTicks) {
        GuiGraphics graphics = GuiGraphics.current();
    *///?}
        graphics.fill(getX(), getY(), getX() + 32, getY() + 32, 0xFFFFFFFF);
        //? if >=1.21.4
        /*graphics.flush();*/
        // Pollutes global state...
        // TODO 1.17.1 RenderHelper.turnBackOn();
        Minecraft mc = Minecraft.getInstance();

        Font font = Minecraft.getInstance().font;
        try (With ctx = RenderContext.apply(
                new RenderState().translate(getX(), getY(), 0).scale(2, 2, 1)
        )) {
            graphics.renderItem(stack.internal(), 0, 0);
            // TODO 1.20.1 mc.getItemRenderer().renderGuiItemDecorations(new PoseStack(), font, stack.internal, 0, 0);
        }

        // Pollutes global state...
        // TODO 1.17.1 RenderHelper.turnOff();
    }
    //?}

    //? if <1.19.3 {
    /*public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
    *///?}

    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= this.getX() && mouseX < this.getX()+ 32 && mouseY >= this.getY() && mouseY < this.getY() + 32;
    }

    //? if >=1.17 {
    @Override
    public void updateWidgetNarration(NarrationElementOutput narrationElementOutput) {
        defaultButtonNarrationText(narrationElementOutput);
    }
    //?}
}
