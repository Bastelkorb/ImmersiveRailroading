package cam72cam.mod.gui.helpers;

import net.minecraft.client.gui.components.events.GuiEventListener;
import cam72cam.mod.item.ItemStack;
import net.minecraft.client.Minecraft;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.NonNullList;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;

import java.util.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** GUI that presents a standard item chooser */
public class ItemPickerGUI {
    private final ItemPickerScreen screen;
    public ItemStack choosenItem;
    private NonNullList<ItemStack> items;
    private final Consumer<ItemStack> onExit;

    /** Construct with a list of all available items and an exit (chosen or null) handler */
    public ItemPickerGUI(List<ItemStack> items, Consumer<ItemStack> onExit) {
        this.items = NonNullList.create();
        this.items.addAll(items);
        this.onExit = onExit;
        this.screen = new ItemPickerScreen();
    }

    /** Update items displayed */
    public void setItems(List<ItemStack> items) {
        this.items = NonNullList.create();
        this.items.addAll(items);
        screen.init();
    }

    /** Has at least one option to choose */
    public boolean hasOptions() {
        return this.items.size() != 0;
    }

    /** Show this UI as the current screen */
    public void show() {
        if (this.items.size() == 1) {
            onExit.accept(this.items.get(0));
            return;
        }
        Minecraft.getInstance().setScreen(screen);
    }

    /** Internal screen that actually renders and chooses the items */
    private class ItemPickerScreen extends Screen {
        private EditBox search;
        private Map<AbstractWidget, Vec3i> buttonCoordList = new HashMap<>();
        private GuiScrollBar scrollBar;

        protected ItemPickerScreen() {
            super(Component.literal(""));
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
            //? if >=1.21.11 {
            /*// The background is already there
            *///?} else if >=1.20.2 {
            this.renderBackground(graphics, mouseX, mouseY, partialTicks);
            //?} else {
            /*this.renderBackground(graphics);
            *///?}
            /*? if >=26.4 {*//*super.extractRenderState(graphics)*//*?} else {*/super.render(graphics, mouseX, mouseY, partialTicks)/*?}*/;

            /*? if >=26.4 {*//*search.extractRenderState(graphics)*//*?} else {*/search.render(graphics, mouseX, mouseY, partialTicks)/*?}*/;

            for (GuiEventListener button : this.children()) {
                if (button instanceof ItemButton) {
                    if (scrollBar != null) {
                        int top = buttonCoordList.get(button).getY() - (int) Math.floor(scrollBar.getValue() * 32);
                        //? if >=1.19.3 {
                        ((AbstractWidget) button).setY(top);
                        //?} else {
                        /*((AbstractWidget) button).y = top;
                        *///?}
                    }
                    if (((ItemButton) button).isMouseOver(mouseX, mouseY)) {
                        graphics./*? if >=1.21.11 {*//*setTooltipForNextFrame*//*?} else {*/renderTooltip/*?}*/(font, ((ItemButton) button).stack.internal(), mouseX, mouseY);
                    }
                }
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void init() {
            if (width == 0 || height == 0) {
                return;
            }
            int startX = this.width / 16;
            int startY = Math.max(this.height / 8, 40);

            int stacksX = this.width * 7 / 8 / 32;
            int stacksY = this.height * 7 / 8 / 32;

            //? if >=1.17 {
            this.clearWidgets();
            //?} else {
            /*this.buttons.clear();
            this.children.clear();
            *///?}
            this.buttonCoordList.clear();

            if (search == null) {
                this.search = new EditBox(Minecraft.getInstance().font, width / 2 - 100, 20, 200, 20, /*? if >=1.16 {*/Component.literal("")/*?} else {*//*""*//*?}*/);
            } else {
                //? if >=1.19.3 {
                this.search.setX(width / 2 - 100);
                //?} else {
                /*this.search.x = width / 2 - 100;
                *///?}
                //? if >=1.20.3 {
                this.search.setHeight(20);
                //?}
            }

            this.search.setFocused(true);
            this.addRenderableWidget(this.search);

            String[] searchParts = this.search.getValue().toLowerCase(Locale.ROOT).split(" ");
            List<ItemStack> filteredItems = ItemPickerGUI.this.items.stream()
                    .filter(stack -> Arrays.stream(searchParts).allMatch(searchText ->
                            stack.getDisplayName().toLowerCase(Locale.ROOT).contains(searchText) ||
                            stack.internal().getTooltipLines(/*? if >=1.20.5 {*/Item.TooltipContext.of(Minecraft.getInstance().level), /*?}*/null, TooltipFlag.Default.NORMAL).stream()
                                 .anyMatch(tip -> tip.getString().toLowerCase(Locale.ROOT).contains(searchText))
                    )).toList();
            startX += Math.max(0, (stacksX - filteredItems.size()) / 2) * 32;
            int i;
            for (i = 0; i < filteredItems.size(); i++) {
                int col = i % stacksX;
                int row = i / stacksX;
                AbstractWidget added = this.addRenderableWidget(new ItemButton(filteredItems.get(i), startX + col * 32, startY + row * 32) {
                    @Override
                    public void onPress(/*? if >=1.21.11 {*//*net.minecraft.client.input.InputWithModifiers input*//*?}*/) {
                        choosenItem = stack;
                        onExit.accept(stack);
                    }
                });
                this.buttonCoordList.put(added, new Vec3i(startX + col * 32, startY + row * 32, 0));
            }
            int rows = i / stacksX + 2;
            if (stacksY < rows) {
                this.scrollBar = new GuiScrollBar(i++, this.width - 30, 4, 20, this.height - 8, "", 0.0, rows - stacksY, 0.0, b -> {});
                this.addRenderableWidget(this.scrollBar);
            }
        }

        @Override
        public boolean charTyped(/*? if >=1.21.11 {*//*net.minecraft.client.input.CharacterEvent event*//*?} else {*/char p_charTyped_1_, int p_charTyped_2_/*?}*/) {
            String oldSearch = search.getValue();
            boolean value = super.charTyped(/*? if >=1.21.11 {*//*event*//*?} else {*/p_charTyped_1_, p_charTyped_2_/*?}*/);
            if (!Objects.equals(oldSearch, search.getValue())) {
                init();
            }
            return value;
        }
        @Override
        //? if >=1.21.11 {
        /*public boolean keyPressed(net.minecraft.client.input.KeyEvent event) {
            int keyCode = event./^? if >=26.3 {^//^key()^//^?} else {^/scancode()/^?}^/;
            if (super.keyPressed(event)) {
        *///?} else {
        public boolean keyPressed(int typedChar, int keyCode, int mod) {
            if (super.keyPressed(typedChar, keyCode, mod)) {
        //?}
                onExit.accept(null);
                return true;
            }
            if (keyCode == /*? if >=26.3 {*//*com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE*//*?} else {*/1/*?}*/) {
                onExit.accept(null);
                return true;
            }
            return false;
        }
    }
}
