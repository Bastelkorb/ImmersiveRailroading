package cam72cam.mod.gui.container;

import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.gui.helpers.GUIHelpers;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.item.ItemStackHandler;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.util.With;
import com.mojang.blaze3d.systems.RenderSystem;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.function.Supplier;

import static cam72cam.mod.gui.helpers.GUIHelpers.CHEST_GUI_TEXTURE;
import static cam72cam.mod.gui.helpers.GUIHelpers.drawRect;

/** GUI Container wrapper for the client side, Do not use directly */
public class ClientContainerBuilder extends AbstractContainerScreen<ServerContainerBuilder> implements IContainerBuilder {
    private static final int slotSize = 18;
    private static final int topOffset = 17;
    private static final int bottomOffset = 7;
    private static final int textureHeight = 222;
    private static final int paddingRight = 7;
    private static final int paddingLeft = 7;
    private static final int stdUiHorizSlots = 9;
    private static final int playerXSize = paddingRight + stdUiHorizSlots * slotSize + paddingLeft;
    private static final int midBarOffset = 4;
    private static final int midBarHeight = 4;
    private final ServerContainerBuilder server;
    private final Supplier<Boolean> valid;
    private int centerX;
    private int centerY;
    private GuiGraphics graphics;
    //? if >=1.21.11 {
    /*/^* The slots below them are drawn later, and whatever comes last is always on top ^/
    private final java.util.List<Runnable> overlays = new java.util.ArrayList<>();
    *///?}

    //private static final RenderState CHEST_TEXTURE = new RenderState().color(1, 1, 1, 1).texture(Texture.wrap(CHEST_GUI_TEXTURE));

    public ClientContainerBuilder(ServerContainerBuilder serverContainer, Inventory p_create_2_, Component p_create_3_) {
        super(serverContainer, serverContainer.playerInventory, Component.literal("")/*? if >=26.1 {*//*, paddingRight + serverContainer.slotsX * slotSize + paddingLeft, serverContainer.ySize*//*?}*/);
        this.server = serverContainer;
        //? if <26.1 {
        this.imageWidth = paddingRight + serverContainer.slotsX * slotSize + paddingLeft;
        this.imageHeight = server.ySize;
        //?}
        this.valid = serverContainer.valid;
    }

    @Override
    //? if >=26.4 {
    /*public void extractBackground(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
    *///?} else if >=1.20 {
    protected void renderBg(GuiGraphics graphics, float partialTicks, int mouseX, int mouseY) {
    //?} else if >=1.16 {
    /*protected void renderBg(com.mojang.blaze3d.vertex.PoseStack pose, float partialTicks, int mouseX, int mouseY) {
        GuiGraphics graphics = new GuiGraphics(pose);
    *///?} else {
    /*protected void renderBg(float partialTicks, int mouseX, int mouseY) {
        GuiGraphics graphics = GuiGraphics.current();
    *///?}
        //? if >=26.4 {
        /*super.extractBackground(graphics);
        *///?} else if >=26.1
        /*super.extractBackground(graphics, mouseX, mouseY, partialTicks);*/
        // The background is drawn before everything else since 1.21.6
        this.graphics = graphics;
        GUIHelpers.graphics = graphics;
        try (With ctx = RenderContext.apply(
                new RenderState(graphics.pose()).color(1, 1, 1, 1).stage(RenderContext.Stage.GUI)
        )) {
            //this.minecraft.getTextureManager().bindTexture(CHEST_GUI_TEXTURE);
            this.centerX = (this.width - this.imageWidth) / 2;
            this.centerY = (this.height - this.imageHeight) / 2;
            server.draw.accept(this);
        }
        //? if >=1.21.11 {
        /*overlays.forEach(Runnable::run);
        overlays.clear();
        *///?}
    }

    @Override
    public void containerTick() {
        super.containerTick();
        if (!valid.get()) {
            this.minecraft.player.closeContainer();
        }
    }

    /* IContainerBuilder */

    @Override
    public int drawTopBar(int x, int y, int slots) {
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x, centerY + y, 0, 0, paddingLeft, topOffset);
            // Top Bar
            for (int k = 1; k <= slots; k++) {
                GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x + paddingLeft + (k - 1) * slotSize, centerY + y, paddingLeft, 0, slotSize, topOffset);
            }
            // Top Right Corner
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x + paddingLeft + slots * slotSize, centerY + y, paddingLeft + stdUiHorizSlots * slotSize, 0, paddingRight, topOffset);
        }
        return y + topOffset;
    }

    @Override
    public void drawSlot(ItemStackHandler handler, int slotID, int x, int y) {
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            x += paddingLeft;
            if (handler != null && handler.getSlotCount() > slotID) {
                GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x, centerY + y, paddingLeft, topOffset, slotSize, slotSize);
            } else {
                drawRect(centerX + x, centerY + y, slotSize, slotSize, 0xFF444444);
            }
        }
    }

    @Override
    public int drawSlotRow(ItemStackHandler handler, int start, int cols, int x, int y) {
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            // Left Side
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x, centerY + y, 0, topOffset, paddingLeft, slotSize);
            // Middle Slots
            for (int slotID = start; slotID < start + cols; slotID++) {
                int slotOff = (slotID - start);
                drawSlot(handler, slotID, x + slotOff * slotSize, y);
            }
        }
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            // Right Side
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x + paddingLeft + cols * slotSize, centerY + y, paddingLeft + stdUiHorizSlots * slotSize, topOffset, paddingRight, slotSize);
        }
        return y + slotSize;
    }

    @Override
    public int drawSlotBlock(ItemStackHandler handler, int start, int cols, int x, int y) {
        if (cols < server.slotsX) {
            x += (server.slotsX - cols) * slotSize / 2;
        }

        for (int slotID = start; slotID < handler.getSlotCount(); slotID += cols) {
            y = drawSlotRow(handler, slotID, cols, x, y);
        }
        return y;
    }

    @Override
    public int drawBottomBar(int x, int y, int slots) {
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            // Left Bottom
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x, centerY + y, 0, textureHeight - bottomOffset, paddingLeft, bottomOffset);
            // Middle Bottom
            for (int k = 1; k <= slots; k++) {
                GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x + paddingLeft + (k - 1) * slotSize, centerY + y, paddingLeft, textureHeight - bottomOffset, slotSize, bottomOffset);
            }
            // Right Bottom
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x + paddingLeft + slots * slotSize, centerY + y, paddingLeft + 9 * slotSize, textureHeight - bottomOffset, paddingRight, bottomOffset);
        }
        return y + bottomOffset;
    }

    @Override
    public int drawPlayerTopBar(int x, int y) {
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x, centerY + y, 0, 0, playerXSize, bottomOffset);
        }
        return y + bottomOffset;
    }

    @Override
    public int drawPlayerMidBar(int x, int y) {
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + x, centerY + y, 0, midBarOffset, playerXSize, midBarHeight);
        }
        return y + midBarHeight;
    }

    @Override
    public int drawPlayerInventory(int y, int horizSlots) {
        int normInvOffset = (horizSlots - stdUiHorizSlots) * slotSize / 2 + paddingLeft - 7;
        /*try (With ctx = RenderContext.apply(CHEST_TEXTURE))*/ {
            GUIHelpers.drawTexture(graphics, CHEST_GUI_TEXTURE.internal, centerX + normInvOffset, centerY + y, 0, 126 + 4, playerXSize, 96);
        }
        drawPlayerInventoryLabel(normInvOffset + paddingLeft, y - 1);
        return y + 96;
    }

    @Override
    public int drawPlayerInventoryConnector(int x, int y, int horizSlots) {
        int normInvOffset = (horizSlots - stdUiHorizSlots) * slotSize / 2 + paddingLeft - 7;
        if (horizSlots < server.slotsX) {
            x += (server.slotsX - horizSlots) * slotSize / 2;
        }

        if (horizSlots > 9) {
            return drawBottomBar(x, y, horizSlots);
        } else if (horizSlots < 9) {
            return drawPlayerTopBar(x + normInvOffset, y);
        } else {
            return drawPlayerMidBar(x + normInvOffset, y);
        }
    }

    @Override
    public void drawTankBlock(int x, int y, int horizSlots, int inventoryRows, Fluid fluid, float percentFull) {
        x += paddingLeft + centerX;
        y += centerY;

        int width = horizSlots * slotSize;
        int height = inventoryRows * slotSize;

        GUIHelpers.drawTankBlock(x, y, width, height, fluid, percentFull);
    }

    @Override
    public void drawCenteredString(String text, int x, int y) {
        graphics.drawCenteredString(this.font, text, x + centerX + this.imageWidth / 2, y + centerY, 0xFFE0E0E0);
    }

    @Override
    public void drawSlotOverlay(ItemStack stack, int x, int y) {
        x += centerX + 1 + paddingLeft;
        y += centerY + 1;

        // TODO 1.20.1 decorations?
        //? if >=1.21.11 {
        /*int left = x;
        int top = y;
        overlays.add(() -> {
            graphics.renderItem(stack.internal(), left, top);
            graphics.fill(left, top, left + 16, top + 16, 0x80FFFFFF);
        });
        *///?} else {
        graphics.renderItem(stack.internal(), x, y);
        //? if >=1.16 {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        //?}
        graphics.fill(RenderType.guiOverlay(), x, y, x + 16, y + 16, 0x80FFFFFF);
        //? if >=1.16
        graphics.pose().popPose();
        //?}

//        try (With ctx = RenderContext.apply(
//                new RenderState()
//                        .color(1, 1, 1, 1)
//                        .alpha_test(true)
//                        .depth_test(false)
//        )) {
//        GlStateManager._disableDepthTest();
//
//        GlStateManager._enableDepthTest();
//        }
    }

    @Override
    public void drawSlotOverlay(String spriteId, int x, int y, double height, int color) {
        x += centerX + 1 + paddingLeft;
        y += centerY + 1;

        //? if >=1.21.11 {
        /*graphics.fill(x, y + (int) (16 - 16 * height), x + 16, y + 16, color);
        *///?} else {
        try (With ctx = RenderContext.apply(
                new RenderState().color(1, 1, 1, 1).stage(RenderContext.Stage.GUI)
        )) {
            graphics.fill(x, y + (int) (16 - 16 * height), x + 16, y + 16, color);
            //? if >=1.21.4
            /*graphics.flush();*/
        }
        //?}

        // TODO better sprite map, but this kinda sucks between versions.  maybe add an enum...
        if (spriteId.equals("minecraft:blocks/fire_layer_1")) {
            spriteId = "minecraft:block/fire_1";
        }

        //? if >=1.21.11 {
        /*TextureAtlasSprite sprite = minecraft.getAtlasManager().getAtlasOrThrow(net.minecraft.data.AtlasIds.BLOCKS).getSprite(net.minecraft.resources.Identifier.tryParse(spriteId));
        graphics.blitSprite(/^? if >=26.4 {^//^net.minecraft.client.gui.GuiPipeline.TEXTURED^//^?} else {^/net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED/^?}^/, sprite, x, y, 16, 16);
        *///?} else {
        TextureAtlasSprite sprite = minecraft./*? if >=1.15 {*/getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply/*?} else {*//*getTextureAtlas().getSprite*//*?}*/(ResourceLocation.tryParse(spriteId));
        //? if >=1.17
        RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_BLOCKS);
        //? if >=1.21.4 {
        /*graphics.blitSprite(net.minecraft.client.renderer.RenderType::guiTextured, sprite, x, y, 16, 16);
        graphics.flush();
        *///?} else {
        graphics.blit(x, y, 0, 16, 16, sprite);
        //?}
        //?}
    }

    //Handle here to avoid wrong label offset
    @Override
    //? if >=26.4 {
    /*protected void extractLabels(GuiGraphicsExtractor graphics) {
    *///?} else if >=1.20 {
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
    //?} else if >=1.16 {
    /*protected void renderLabels(com.mojang.blaze3d.vertex.PoseStack pose, int mouseX, int mouseY) {
        GuiGraphics graphics = new GuiGraphics(pose);
    *///?} else {
    /*protected void renderLabels(int mouseX, int mouseY) {
        GuiGraphics graphics = GuiGraphics.current();
    *///?}
        graphics.drawString(this.font, this.title, /*? if >=1.16 {*/this.titleLabelX, this.titleLabelY/*?} else {*//*8, 6*//*?}*/, 0xFF404040, false);
     }
    private void drawPlayerInventoryLabel(int x, int y){
        graphics.drawString(this.font, /*? if >=1.17 {*/this.playerInventoryTitle/*?} else {*//*this.inventory.getDisplayName()*//*?}*/, centerX + x, centerY + y, 0xFF404040, false);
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
        //? if <1.20.2 {
        /*this.renderBackground(graphics);
        *///?}
        /*? if >=26.4 {*//*super.extractRenderState(graphics)*//*?} else {*/super.render(graphics, mouseX, mouseY, partialTicks)/*?}*/;
        //? if <26.1
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
