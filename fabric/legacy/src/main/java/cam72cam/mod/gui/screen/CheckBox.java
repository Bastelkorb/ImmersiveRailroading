package cam72cam.mod.gui.screen;

import cam72cam.mod.gui.widget.CheckBoxWidget;
import cam72cam.mod.entity.Player;

import java.util.function.BiConsumer;

/** Basic checkbox */
public class CheckBox extends Button {
    public CheckBox(IScreenBuilder builder, int x, int y, String text, boolean enabled, BiConsumer<Player.Hand, CheckBox> handler) {
        super(builder,
              new CheckBoxWidget(builder.getWidth() / 2 + x, builder.getHeight() / 4 + y, text, enabled),
              ((hand, button1) -> handler.accept(hand, (CheckBox) button1)));
    }

    @Deprecated
    public CheckBox(IScreenBuilder builder, int x, int y, String text, boolean enabled) {
        super(builder,
              new CheckBoxWidget(builder.getWidth() / 2 + x, builder.getHeight() / 4 + y, text, enabled),
              ((hand, button1) -> {}));
    }


    public boolean isChecked() {
        return ((CheckBoxWidget) this.button).isChecked();
    }

    public void setChecked(boolean val) {
        ((CheckBoxWidget) this.button).setChecked(val);
    }
}
