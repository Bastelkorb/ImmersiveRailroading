package cam72cam.mod.gui.helpers;

import cam72cam.mod.item.ItemStack;
import cam72cam.mod.util.With;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.render.DiffuseLighting;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;

/** Internal item button class */
class ItemButton extends ButtonWidget {

    public ItemStack stack;

    public ItemButton(int buttonId, ItemStack stack, int x, int y) {
        super(buttonId, x, y, 32, 32, "");
        this.stack = stack;
    }

    @Override
    public void method_891(MinecraftClient mc, int mouseX, int mouseY, float partialTicks) {
        DrawableHelper.fill(x, y, x + 32, y + 32, 0xFFFFFFFF);
        // Pollutes global state...
        DiffuseLighting.enable();

        TextRenderer font = mc.textRenderer;
        try (With ctx = RenderContext.apply(
                new RenderState().translate(x, y, 0).scale(2, 2, 1)
        )) {
            mc.getItemRenderer().method_12461(stack.internal, 0, 0);
            mc.getItemRenderer().renderGuiItemOverlay(font, stack.internal, 0, 0);
        }

        // Pollutes global state...
        DiffuseLighting.disable();
    }

    public boolean isMouseOver(int mouseX, int mouseY) {
        return mouseX >= this.x && mouseX < this.x + 32 && mouseY >= this.y && mouseY < this.y + 32;
    }
}
