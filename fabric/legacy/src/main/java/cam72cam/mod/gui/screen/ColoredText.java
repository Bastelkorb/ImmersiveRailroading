package cam72cam.mod.gui.screen;

/** Buttons of the game with their own text color, see MixinButtonWidget */
public interface ColoredText {
    /** @param color 0 for the default one */
    void umc$setTextColor(int color);
}
