package cam72cam.mod.gui.screen;

import cam72cam.mod.entity.Player;

import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.network.chat.Component;

import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Basic checkbox */
public class CheckBox extends Button {
    /** Internal onPress wrapper as Forge doesn't have corresponding hook */
    private static class InternalCB extends Checkbox {
        private Consumer<Player.Hand> clicker = hand -> {};

        public InternalCB(int xIn, int yIn, int widthIn, int heightIn, String msg, boolean enabled) {
            //? if >=1.21 {
            super(xIn, yIn, widthIn, Component.literal(msg), Minecraft.getInstance().font, enabled, (checkbox, b) -> {});
            //?} else if >=1.20.3 {
            /*super(xIn, yIn, Component.literal(msg), Minecraft.getInstance().font, enabled, (checkbox, b) -> {});
            *///?} else {
            /*super(xIn, yIn, widthIn, heightIn, /^? if >=1.16 {^/Component.literal(msg)/^?} else {^//^msg^//^?}^/, enabled);
            *///?}
        }

        @Override
        public void onPress(/*? if >=1.21.11 {*//*net.minecraft.client.input.InputWithModifiers input*//*?}*/) {
            super.onPress(/*? if >=1.21.11 {*//*input*//*?}*/);
            clicker.accept(Player.Hand.PRIMARY);
        }
    }

    public CheckBox(IScreenBuilder builder, int x, int y, String text, boolean enabled, BiConsumer<Player.Hand, CheckBox> handler) {
        super(builder,
              new InternalCB(builder.getWidth() / 2 + x, builder.getHeight() / 4 + y, 100, 20, text, enabled),
              ((hand, checkBox) -> handler.accept(hand, (CheckBox) checkBox)));
        ((InternalCB)this.button).clicker = this::onClickInternal;
    }

    @Deprecated
    public CheckBox(IScreenBuilder builder, int x, int y, String text, boolean enabled) {
        this(builder, x, y, text, enabled, (hand, checkBox) -> {});
    }

    public boolean isChecked() {
        return ((Checkbox)button).selected();
    }

    @Override
    protected void onClickInternal(Player.Hand hand) {
        super.onClickInternal(hand);
    }

    public void setChecked(boolean val) {
        ((Checkbox) button).selected = val;
    }
}
