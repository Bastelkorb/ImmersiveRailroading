package cam72cam.mod.gui.screen;

import net.minecraft.client.gui.Font;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.AbstractButton;

import cam72cam.mod.entity.Player;
//? if >=1.17
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

import java.util.List;
import java.util.function.BiConsumer;

/** Base interactable GUI element */
public class Button implements IWidget{
    /**
     * Handler consumer, called upon clicked
     * Hand -> PRIMARY is a left-click, SECONDARY is a right-click
     * Button -> Reference of self, as it may not be fully constructed
     */
    protected BiConsumer<Player.Hand, Button> handler;

    protected final AbstractWidget button;

    /** Internal MC obj */
    private static class InternalButton extends AbstractButton {
        /** The numbers of GLFW, and those of SDL since 26.3 */
        private static final int LEFT = /*? if >=26.3 {*//*1*//*?} else {*/0/*?}*/;
        private static final int RIGHT = /*? if >=26.3 {*//*3*//*?} else {*/1/*?}*/;

        private Consumer<Player.Hand> clicker = hand -> {};
        private Integer textColor = null;

        public InternalButton(int xIn, int yIn, int widthIn, int heightIn, String msg) {
            super(xIn, yIn, widthIn, heightIn, /*? if >=1.16 {*/Component.literal(msg)/*?} else {*//*msg*//*?}*/);
        }

        //? if >=1.21.11 {
        /*@Override
        protected boolean isValidClickButton(net.minecraft.client.input.MouseButtonInfo info) {
            return isValidClickButton(info.button());
        }

        @Override
        public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean isDouble) {
            return mouseClicked(event.x(), event.y(), event.button());
        }

        @Override
        protected void renderContents(GuiGraphics graphics/^? if <26.4 {^/, int mouseX, int mouseY, float partialTicks/^?}^/) {
            this.renderDefaultSprite(graphics);
            this.renderDefaultLabel(graphics.textRendererForWidget(this, GuiGraphics.HoveredTextEffects.NONE));
        }

        private boolean isValidClickButton(int p_isValidClickButton_1_) {
        *///?} else {
        @Override
        protected boolean isValidClickButton(int p_isValidClickButton_1_) {
        //?}
            return p_isValidClickButton_1_ == LEFT || p_isValidClickButton_1_ == RIGHT;
        }

        //? if <1.21.11
        @Override
        public boolean mouseClicked(double p_mouseClicked_1_, double p_mouseClicked_3_, int p_mouseClicked_5_) {
            if (this.active && this.visible) {
                if (this.isValidClickButton(p_mouseClicked_5_)) {
                    boolean flag = this./*? if >=1.21.4 {*//*isMouseOver*//*?} else {*/clicked/*?}*/(p_mouseClicked_1_, p_mouseClicked_3_);
                    if (flag) {
                        this.playDownSound(Minecraft.getInstance().getSoundManager());
                        clicker.accept(p_mouseClicked_5_ == LEFT ? Player.Hand.PRIMARY : Player.Hand.SECONDARY);
                        return true;
                    }
                }

                return false;
            } else {
                return false;
            }
        }

        //? if >=1.19.4 && <1.21.11 {
        @Override
        public void renderString(/*? if >=1.20 {*/GuiGraphics/*?} else {*//*com.mojang.blaze3d.vertex.PoseStack*//*?}*/ graphics, Font font, int color) {
            super.renderString(graphics, font, textColor == null ? color : (textColor & 0xFFFFFF) | (color & 0xFF000000));
        }
        //?} else if >=1.16 {
        /*@Override
        public Component getMessage() {
            return textColor == null ? super.getMessage() : super.getMessage().copy().withStyle(style -> style.withColor(net.minecraft.network.chat.TextColor.fromRgb(textColor & 0xFFFFFF)));
        }
        *///?} else {
        /*@Override
        public String getMessage() {
            return textColor == null ? super.getMessage() : colored(super.getMessage(), textColor);
        }
        *///?}

        @Override
        public void onPress(/*? if >=1.21.11 {*//*net.minecraft.client.input.InputWithModifiers input*//*?}*/) {
            clicker.accept(Player.Hand.PRIMARY);
        }

        //? if >=1.17 {
        @Override
        public void updateWidgetNarration(NarrationElementOutput p_259858_) {
            this.defaultButtonNarrationText(p_259858_);
        }
        //?}
    }

    protected List<String> tooltips;

    /** Default width/height */
    public Button(IScreenBuilder builder, int x, int y, String text, BiConsumer<Player.Hand, Button> handler) {
        this(builder, x, y, 200, 20, text, handler);
    }

    @Deprecated
    public Button(IScreenBuilder builder, int x, int y, String text) {
        this(builder, x, y, 200, 20, text, (hand, button1) -> {});
    }

    /** Custom width/height */
    public Button(IScreenBuilder builder, int x, int y, int width, int height, String text, BiConsumer<Player.Hand, Button> handler) {
        this(builder,
             new InternalButton(builder.getWidth() / 2 + x, builder.getHeight() / 4 + y, width, height, text),
             handler);
    }

    @Deprecated
    public Button(IScreenBuilder builder, int x, int y, int width, int height, String text) {
        this(builder,
             new InternalButton(builder.getWidth() / 2 + x, builder.getHeight() / 4 + y, width, height, text),
             (hand, button1) -> {});
    }

    /** Internal ctr */
    Button(IScreenBuilder builder, AbstractWidget button, BiConsumer<Player.Hand, Button> handler) {
        this.button = button;
        builder.addButton(this);
        this.handler = handler;
        if (this.button instanceof InternalButton) {
            ((InternalButton) this.button).clicker = this::onClickInternal;
        }
    }

    @Override
    public void setText(String text) {
        button.setMessage(/*? if >=1.16 {*/Component.literal(text)/*?} else {*//*text*//*?}*/);
    }

    protected void onClickInternal(Player.Hand hand) {
        onClick(hand);
    }

    AbstractWidget internal() {
        return button;
    }

    @Override
    public String getText() {
        return button.getMessage()/*? if >=1.16 {*/.getString()/*?}*/;
    }

    @Override
    public void setVisible(boolean b) {
        button./*? if >=26.4 {*//*setVisible(b)*//*?} else {*/visible = b/*?}*/;
    }

    @Override
    public boolean isVisible() {
        return button./*? if >=26.4 {*//*isVisible()*//*?} else {*/visible/*?}*/;
    }

    @Override
    public void setEnabled(boolean b) {
        button.active = b;
    }

    public void setTooltip(List<String> content) {
        this.tooltips = content;
    }

    @Override
    public boolean isEnabled() {
        return button.active;
    }

    /** Internal click handler*/
    public void onClick(Player.Hand hand) {
        this.handler.accept(hand, this);
    }

    /** Called every screen draw */
    public void onUpdate() {

    }

    /** Override the text color, 0 is the usual one as in 1.12 */
    public void setTextColor(int i) {
        if (button instanceof InternalButton internal) {
            internal.textColor = i == 0 ? null : i;
        } else {
            //? if >=1.20.3 {
            button.setMessage(button.getMessage().copy().withColor(i));
            //?} else if >=1.16 {
            /*button.setMessage(button.getMessage().copy().withStyle(style -> style.withColor(net.minecraft.network.chat.TextColor.fromRgb(i))));
            *///?} else {
            /*button.setMessage(colored(button.getMessage(), i));
            *///?}
        }
    }

    //? if <1.16 {
    /*/^* Only the 16 colors of the chat are possible here, so it is the one that comes closest ^/
    private static String colored(String text, int color) {
        net.minecraft.ChatFormatting closest = net.minecraft.ChatFormatting.WHITE;
        int best = Integer.MAX_VALUE;
        for (net.minecraft.ChatFormatting format : net.minecraft.ChatFormatting.values()) {
            if (format.getColor() == null) {
                continue;
            }
            int distance = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                int difference = (color >> shift & 0xFF) - (format.getColor() >> shift & 0xFF);
                distance += difference * difference;
            }
            if (distance < best) {
                best = distance;
                closest = format;
            }
        }
        return closest + net.minecraft.ChatFormatting.stripFormatting(text);
    }
    *///?}

    public boolean isHovering() {
//        return button.isMouseOver(Minecraft.getInstance().mouseHelper.getMouseX(), Minecraft.getInstance().mouseHelper.getMouseY());
        //Re-wrap here as we want inactive button also get processed
        Minecraft mc = Minecraft.getInstance();
        //? if >=26.4 {
        /*double mouseX = mc.mouseHandler.getScaledXPos(mc.getWindow());
        double mouseY = mc.mouseHandler.getScaledYPos(mc.getWindow());
        *///?} else {
        double mouseX = mc.mouseHandler.xpos() * mc.getWindow().getGuiScaledWidth() / mc.getWindow().getWidth();
        double mouseY = mc.mouseHandler.ypos() * mc.getWindow().getGuiScaledHeight() / mc.getWindow().getHeight();
        //?}
        //? if >=1.19.3 {
        int x = button.getX();
        int y = button.getY();
        //?} else {
        /*int x = button.x;
        int y = button.y;
        *///?}
        return isVisible() && mouseX >= x && mouseX <= x + button.getWidth()
                           && mouseY >= y && mouseY <= y + button./*? if >=1.16 {*/getHeight()/*?} else {*//*height*//*?}*/;
    }
}
