package cam72cam.mod.platform.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.text.DecimalFormat;

/** Slider with a value between an arbitrary minimum and maximum */
@Environment(EnvType.CLIENT)
public class ExtendedSlider extends AbstractSliderButton {
    private final Component prefix;
    private final Component suffix;
    private final double minValue;
    private final double maxValue;
    private final DecimalFormat format;

    /** @param precision Number of displayed decimal places */
    public ExtendedSlider(int x, int y, int width, int height, Component prefix, Component suffix,
                          double minValue, double maxValue, double currentValue, int precision) {
        super(x, y, width, height, /*? if >=1.16 {*/Component.empty(), /*?}*/0);
        this.prefix = prefix;
        this.suffix = suffix;
        this.minValue = minValue;
        this.maxValue = maxValue;
        this.format = new DecimalFormat(precision > 0 ? "0." + "0".repeat(precision) : "0");
        this.value = toFraction(currentValue);
        this.updateMessage();
    }

    private double toFraction(double value) {
        return maxValue == minValue ? 0 : Math.max(0, Math.min(1, (value - minValue) / (maxValue - minValue)));
    }

    public double getValue() {
        return minValue + value * (maxValue - minValue);
    }

    public int getValueInt() {
        return (int) Math.round(getValue());
    }

    /** Not called setValue, Minecraft calls its own method of that name with a fraction for each click since 1.21.11 */
    public void setNumber(double value) {
        this.value = toFraction(value);
        this.updateMessage();
    }

    @Override
    protected void updateMessage() {
        this.setMessage(Component.empty().append(prefix).append(format.format(getValue())).append(suffix)/*? if <1.16 {*//*.getColoredString()*//*?}*/);
    }

    @Override
    protected void applyValue() {
    }
}
