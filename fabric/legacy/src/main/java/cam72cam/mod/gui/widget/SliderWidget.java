package cam72cam.mod.gui.widget;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;

import java.text.DecimalFormat;

/** Slider for any range of numbers, the one of Minecraft can only change its own options */
public class SliderWidget extends ButtonWidget {
    private final String prefix;
    private final double min;
    private final double max;
    private final boolean decimals;
    private final boolean showValue;
    public Runnable onChange = () -> {};

    /** Position between 0 and 1 */
    protected double position;
    protected boolean dragging = false;

    public SliderWidget(int x, int y, int width, int height, String prefix, double min, double max, double value, boolean decimals, boolean showValue) {
        super(-1, x, y, width, height, prefix);
        this.prefix = prefix;
        this.min = min;
        this.max = max;
        this.decimals = decimals;
        this.showValue = showValue;
        setValue(value);
    }

    public double getValue() {
        return position * (max - min) + min;
    }

    public int getValueInt() {
        return (int) Math.round(getValue());
    }

    /** Does not notify anyone */
    public void setValue(double value) {
        position = clamp((value - min) / (max - min));
        updateMessage();
    }

    private static double clamp(double position) {
        return position > 0 ? Math.min(position, 1) : 0;
    }

    private void updateMessage() {
        if (showValue) {
            message = prefix + (decimals ? new DecimalFormat("0.0##").format(getValue()) : String.valueOf(getValueInt()));
        }
    }

    /** @return where on the slider the mouse is */
    protected double positionAt(int mouseX, int mouseY) {
        return (mouseX - (x + 4)) / (double) (width - 8);
    }

    protected void drawHandle() {
        drawTexture(x + (int) (position * (width - 8)), y, 0, 66, 4, 20);
        drawTexture(x + (int) (position * (width - 8)) + 4, y, 196, 66, 4, 20);
    }

    private void moveTo(int mouseX, int mouseY) {
        double old = position;
        position = clamp(positionAt(mouseX, mouseY));
        updateMessage();
        if (old != position) {
            onChange.run();
        }
    }

    /** The background looks like a disabled button */
    @Override
    protected int getYImage(boolean isHovered) {
        return 0;
    }

    /** Called for each frame */
    @Override
    protected void mouseDragged(MinecraftClient client, int mouseX, int mouseY) {
        if (!visible) {
            return;
        }
        if (dragging) {
            moveTo(mouseX, mouseY);
        }
        GlStateManager.color(1, 1, 1, 1);
        drawHandle();
    }

    /** Called for a click anywhere */
    @Override
    public boolean isMouseOver(MinecraftClient client, int mouseX, int mouseY) {
        if (!super.isMouseOver(client, mouseX, mouseY)) {
            return false;
        }
        moveTo(mouseX, mouseY);
        dragging = true;
        return true;
    }

    @Override
    public void mouseReleased(int mouseX, int mouseY) {
        dragging = false;
    }
}
