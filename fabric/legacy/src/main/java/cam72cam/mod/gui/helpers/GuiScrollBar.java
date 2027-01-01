package cam72cam.mod.gui.helpers;

import cam72cam.mod.gui.widget.SliderWidget;

/** Internal scrollbar class */
class GuiScrollBar extends SliderWidget {
    public GuiScrollBar(int x, int y, int width, int height, double min, double max, double value) {
        super(x, y, width, height, "", min, max, value, true, false);
    }

    @Override
    protected double positionAt(int mouseX, int mouseY) {
        return (mouseY - (y + 4)) / (double) (height - 8);
    }

    @Override
    protected void drawHandle() {
        drawTexture(x, y + (int) (position * (height - 8)), 0, 66, 20, 20);
    }
}
