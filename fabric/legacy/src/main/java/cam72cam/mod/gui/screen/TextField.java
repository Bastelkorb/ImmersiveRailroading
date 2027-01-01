package cam72cam.mod.gui.screen;

import java.util.function.Predicate;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.TextFieldWidget;

/** Base text field */
public class TextField implements IWidget {
    protected final TextFieldWidget internal;

    /** Standard constructor */
    public TextField(IScreenBuilder builder, int x, int y, int width, int height) {
        this(builder,
             //Offset x&y by 1 and minus width&height by 2 to let border be within the range specified
             new TextFieldWidget(-1, MinecraftClient.getInstance().textRenderer, builder.getWidth() / 2 + x + 1, builder.getHeight() / 4 + y + 1, width - 2, height - 2));
    }

    /** Internal, can be overridden to support custom GuiTextFields */
    protected TextField(IScreenBuilder builder, TextFieldWidget internal) {
        this.internal = internal;
        internal.setMaxLength(256);
        builder.addTextField(this);
    }

    @Override
    public void setText(String s) {
        internal.setText(s);
    }

    @Override
    public String getText() {
        return internal.getText();
    }

    @Override
    public void setVisible(boolean visible) {
        internal.setVisible(visible);
        internal.setEditable(visible);
    }

    @Deprecated
    public void setVisible(Boolean visible) {
        this.setVisible(visible.booleanValue());
    }

    @Override
    public boolean isVisible() {
        return internal.isVisible();
    }

    @Override
    public void setEnabled(boolean enabled) {
        internal.setEditable(enabled);
        if (!enabled) {
            this.setFocused(false);
        }
    }

    @Override
    public boolean isEnabled() {
        return internal.editable;
    }

    /** Validator that can block a string from being entered */
    public void setValidator(Predicate<String> filter) {
        internal.setTextPredicate(filter::test);
    }

    /** Move cursor to this text field */
    public void setFocused(boolean b) {
        internal.setFocused(b);
    }
}
