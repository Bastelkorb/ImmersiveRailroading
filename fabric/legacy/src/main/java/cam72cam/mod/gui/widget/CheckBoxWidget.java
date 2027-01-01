package cam72cam.mod.gui.widget;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;

/** Box with a cross and a text next to it, there is nothing like that in this version */
public class CheckBoxWidget extends ButtonWidget {
    private static final int SIZE = 11;
    private boolean checked;

    public CheckBoxWidget(int x, int y, String text, boolean checked) {
        super(-1, x, y, text);
        this.checked = checked;
        this.height = SIZE;
        this.width = SIZE + 2 + MinecraftClient.getInstance().textRenderer.getStringWidth(text);
    }

    public boolean isChecked() {
        return checked;
    }

    public void setChecked(boolean checked) {
        this.checked = checked;
    }

    @Override
    public void method_891(MinecraftClient client, int mouseX, int mouseY, float partialTicks) {
        if (!visible) {
            return;
        }
        hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        fill(x, y, x + SIZE, y + SIZE, hovered && active ? 0xFFFFFFFF : 0xFFA0A0A0);
        fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, 0xFF000000);
        int color = active ? 0xE0E0E0 : 0xA0A0A0;
        if (checked) {
            drawCenteredString(client.textRenderer, "x", x + SIZE / 2 + 1, y + 1, color);
        }
        drawWithShadow(client.textRenderer, message, x + SIZE + 2, y + 2, color);
    }

    /** Called for a click anywhere */
    @Override
    public boolean isMouseOver(MinecraftClient client, int mouseX, int mouseY) {
        if (!super.isMouseOver(client, mouseX, mouseY)) {
            return false;
        }
        checked = !checked;
        return true;
    }
}
