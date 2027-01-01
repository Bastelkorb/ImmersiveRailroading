package cam72cam.mod.gui.screen;

import cam72cam.mod.platform.client.ExtendedSlider;
import cam72cam.mod.entity.Player;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.gui.helpers.GUIHelpers;
import cam72cam.mod.input.Keyboard;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.Identifier;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.*;
import java.util.function.Supplier;

public class ScreenBuilder extends Screen implements IScreenBuilder {
    private final IScreen screen;
    private final Map<AbstractWidget, Button> buttonMap = new HashMap<>();
    private final List<TextField> textFields = new ArrayList<>();
    private TextField active = null;
    private final Supplier<Boolean> valid;
    private GuiGraphics graphics;
    private ExtendedSlider dragging;

    public ScreenBuilder(IScreen screen, Supplier<Boolean> valid) {
        super(Component.literal(""));
        this.screen = screen;
        this.valid = valid;
    }

    @Override
    public void tick() {
        super.tick();
        if (!valid.get()) {
            this.close();
        }
    }

    // IScreenBuilder

    @Override
    public void close() {
        this.minecraft.setScreen(null);
        //? if <26.1 {
        if (this.minecraft.screen == null) {
            this.minecraft.setWindowActive(true);
        }
        //?}
        screen.onClose();
    }
/*
    @Override
    public void onClose() {
        screen.onClose();
        super.onClose();
    }*/

    @Override
    public void addButton(Button btn) {
        super.addRenderableWidget(btn.internal());
        this.buttonMap.put(btn.internal(), btn);
    }

    @Override
    public void addTextField(TextField textField) {
        super.addRenderableWidget(textField.internal());
        this.textFields.add(textField);
    }

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void drawImage(Identifier tex, int x, int y, int width, int height) {
        GUIHelpers.texturedRect(tex, this.width / 2 + x, this.height / 4 + y, width, height);
    }

    @Override
    public void drawTank(int x, int y, int width, int height, Fluid fluid, float fluidPercent, boolean background, int color) {
        GUIHelpers.drawTankBlock(this.width / 2 + x, this.height / 4 + y, width, height, fluid, fluidPercent, background, color);
    }

    @Override
    public void drawCenteredString(String str, int x, int y, int color) {
        GUIHelpers.drawCenteredString(str, this.width / 2 + x, this.height / 4 + y, color);
    }

    @Override
    public void show() {
        this.minecraft.setScreen(this);
    }

    // GuiScreen

    @Override
    public void init() {
        buttonMap.clear();
        textFields.clear();
        screen.init(this);
    }

    @Override
    //? if >=26.4 {
    /*public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
    *///?} else if >=1.20 {
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
    //?} else if >=1.16 {
    /*public void render(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY, float partialTicks) {
        GuiGraphics graphics = new GuiGraphics(pose);
    *///?} else {
    /*public void render(int mouseX, int mouseY, float partialTicks) {
        GuiGraphics graphics = GuiGraphics.current();
    *///?}
        this.graphics = graphics;
        GUIHelpers.graphics = graphics;// This is horrifying and needs to change
        GUIHelpers.initDelayed();
        for (Button btn : buttonMap.values()) {
            btn.onUpdate();
        }

        //? if >=1.20.5 && <1.21.11 {
        // Minecraft would draw it together with the buttons, and so on top of everything the screen draws
        super.renderBackground(graphics, mouseX, mouseY, partialTicks);
        graphics.flush();
        //?}
        screen.draw(this, new RenderState(graphics.pose()).depth_test(true).stage(RenderContext.Stage.GUI));

        // draw buttons
        /*? if >=26.4 {*//*super.extractRenderState(graphics)*//*?} else {*/super.render(graphics, mouseX, mouseY, partialTicks)/*?}*/;
        Optional<Button> first = buttonMap.values().stream()
                                          .filter(Button::isHovering)
                                          .filter(button -> button.tooltips != null)
                                          .findFirst();
        first.ifPresent(button -> GUIHelpers.drawTooltipAtCursor(button.tooltips));

        GUIHelpers.runDelayed(mouseX, mouseY);
    }

    //? if >=1.20.5 && <1.21.11 {
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTicks) {
        // Is already there, see render
    }
    //?}

    //? if >=1.20.5 {
    @Override
    protected void renderBlurredBackground(/*? if >=1.21.11 {*//* GuiGraphics graphics*//*?} else if <1.21.4 {*/float p_330683_/*?}*/) {
        //Do nothing here, this doesn't exist below 1.20.5
        //TODO backport?
    }
    //?}

    @Override
    //? if >=1.21.11 {
    /*public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
        int typedChar = event.key();
        int keyCode = event./^? if >=26.3 {^//^key()^//^?} else {^/scancode()/^?}^/;
    *///?} else {
    public boolean keyPressed(int typedChar, int keyCode, int mods) {
    //?}
        if (typedChar == /*? if >=26.3 {*//*com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE*//*?} else {*/256/*?}*/ && this.shouldCloseOnEsc()) {
            close();
            return true;
        }
        //See cam72cam.mod.mixin.fix.screen_navigation.MixinScreen
        if (super.keyPressed(/*? if >=1.21.11 {*//*event*//*?} else {*/typedChar, keyCode, mods/*?}*/)) {
            return true;
        }

        if (this.active != null && !active.internal.keyPressed(/*? if >=1.21.11 {*//*event*//*?} else {*/typedChar, keyCode, mods/*?}*/)) {
            screen.onKeyType(this, Keyboard.KeyCode.of(keyCode));
        }

        return true;
    }

    @Override
    public boolean charTyped(/*? if >=1.21.11 {*//*net.minecraft.client.input.CharacterEvent event*//*?} else {*/char p_charTyped_1_, int p_charTyped_2_/*?}*/) {
        if (active != null) {
            return active.internal.charTyped(/*? if >=1.21.11 {*//*event*//*?} else {*/p_charTyped_1_, p_charTyped_2_/*?}*/);
        }
        return super.charTyped(/*? if >=1.21.11 {*//*event*//*?} else {*/p_charTyped_1_, p_charTyped_2_/*?}*/);
    }

    @Override
    //? if >=1.21.11 {
    /*public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean isDouble) {
        double x = event.x();
        double y = event.y();
        int button = event.button();
    *///?} else {
    public boolean mouseClicked(double x, double y, int button) {
    //?}
        Player.Hand hand = button == /*? if >=26.3 {*//*1*//*?} else {*/0/*?}*/ ? Player.Hand.PRIMARY : Player.Hand.SECONDARY;

        for (AbstractWidget btn : this.buttonMap.keySet()) {
            if (btn.mouseClicked(/*? if >=1.21.11 {*//*event, isDouble*//*?} else {*/x, y, button/*?}*/)) {
                if (btn instanceof ExtendedSlider slider) {
                    dragging = slider;
                }
                return true;
            }
        }

        for (TextField field : textFields) {
            if (field.isVisible() && field.internal.mouseClicked(/*? if >=1.21.11 {*//*event, isDouble*//*?} else {*/x, y, hand == Player.Hand.PRIMARY ? 0 : 1/*?}*/)) {
                if (active != null) {
                    active.setFocused(false);
                }
                active = field;
                field.setFocused(true);
                return true;
            }
            field.setFocused(false);
        }

        screen.onMouseClick((int) x, (int) y, hand);
        return true;
    }

    @Override
    public boolean mouseDragged(/*? if >=1.21.11 {*//*net.minecraft.client.input.MouseButtonEvent event*//*?} else {*/double p_94699_, double p_94700_, int p_94701_/*?}*/, double p_94702_, double p_94703_) {
        if (dragging != null) {
            dragging.mouseDragged(/*? if >=1.21.11 {*//*event*//*?} else {*/p_94699_, p_94700_, p_94701_/*?}*/, p_94702_, p_94703_);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseReleased(/*? if >=1.21.11 {*//*net.minecraft.client.input.MouseButtonEvent event*//*?} else {*/double p_94722_, double p_94723_, int p_94724_/*?}*/) {
        dragging = null;
        return false;
    }

    // Default overrides
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
