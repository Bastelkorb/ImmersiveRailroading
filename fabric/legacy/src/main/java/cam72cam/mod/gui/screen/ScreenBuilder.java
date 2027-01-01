package cam72cam.mod.gui.screen;

import cam72cam.mod.entity.Player;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.gui.helpers.GUIHelpers;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.input.Keyboard;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.resource.Identifier;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;

public class ScreenBuilder extends Screen implements IScreenBuilder {
    private final IScreen screen;
    private final Map<ButtonWidget, Button> buttonMap = new HashMap<>();
    private final List<TextField> textFields = new ArrayList<>();
    private TextField active = null;
    private final Supplier<Boolean> valid;

    public ScreenBuilder(IScreen screen, Supplier<Boolean> valid) {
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
        this.client.setScreen(null);
        if (this.client.currentScreen == null) {
            this.client.closeScreen();
        }
        screen.onClose();
    }

    @Override
    public void addButton(Button btn) {
        super.buttons.add(btn.button);
        this.buttonMap.put(btn.button, btn);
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
        super.drawCenteredString(this.textRenderer, str, this.width / 2 + x, this.height / 4 + y, color);
    }

    @Override
    public void show() {
        this.client.setScreen(this);
    }

    @Override
    public void addTextField(TextField textField) {
        this.textFields.add(textField);
    }

    // GuiScreen

    @Override
    public void init() {
        buttonMap.clear();
        textFields.clear();
        screen.init(this);
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTicks) {
        GUIHelpers.initDelayed();
        for (Button btn : buttonMap.values()) {
            btn.onUpdate();
        }


        screen.draw(this, new RenderState().stage(RenderContext.Stage.GUI));

        textFields.stream().map(t -> t.internal).forEach(TextFieldWidget::render);

        // draw buttons
        super.render(mouseX, mouseY, partialTicks);
        Optional<Button> first = buttonMap.values().stream()
                                          .filter(Button::isHovering)
                                          .filter(button -> button.tooltips != null)
                                          .findFirst();
        first.ifPresent(button -> GUIHelpers.drawTooltipAtCursor(button.tooltips));

        GUIHelpers.runDelayed(mouseX, mouseY);
    }

    @Override
    protected void keyPressed(char typedChar, int keyCode) {
        if (keyCode == 1) {
            close();
        }

        if (this.active != null && !active.internal.keyPressed(typedChar, keyCode)) {
            screen.onKeyType(this, Keyboard.KeyCode.of(keyCode));
        }
    }

    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) {
        // Copy pasta to support right / left button click
        Player.Hand hand = mouseButton == 0 ? Player.Hand.PRIMARY : Player.Hand.SECONDARY;

        for (ButtonWidget guibutton : this.buttons) {
            if (guibutton.isMouseOver(this.client, mouseX, mouseY)) {
                this.prevClickedButton = guibutton;
                guibutton.playDownSound(this.client.getSoundManager());
                buttonMap.get(guibutton).onClick(hand);
                return;
            }
        }

        for (TextField field : textFields) {
            if (field.isVisible() && field.internal.method_920(mouseX, mouseY, mouseButton)) {
                if (active != null) {
                    active.setFocused(false);
                }
                field.setFocused(true);
                active = field;
                return;
            }
            field.setFocused(false);
        }

        screen.onMouseClick(mouseX, mouseY, hand);
    }

    // Default overrides
    @Override
    public boolean shouldPauseGame() {
        return false;
    }
}
