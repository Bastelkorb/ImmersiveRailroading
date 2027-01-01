package cam72cam.mod.event;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
//? if >=1.20 {
import net.minecraft.client.gui.GuiGraphics;
//?} else {
/*import cam72cam.mod.platform.client.GuiGraphics;
*///?}
//? if <1.21.11
import net.minecraft.client.resources.model.BakedModel;
//? if >=1.21 && <1.21.11
import net.minecraft.client.resources.model.ModelResourceLocation;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import cam72cam.mod.ModCore;
import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.event.platform.RegisterTextureSpriteEvent;
import cam72cam.mod.gui.GuiRegistry;
import cam72cam.mod.entity.Player;
import cam72cam.mod.input.Mouse;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.render.BlockRender;
import cam72cam.mod.render.EntityRenderer;
import cam72cam.mod.render.GlobalRender;
import cam72cam.mod.render.opengl.CustomTexture;
import cam72cam.mod.render.opengl.VBO;
import cam72cam.mod.world.World;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;

import java.util.function.Consumer;
import java.util.function.Function;

/** Registry of events that fire off client side only.  Do not use directly! */
public class ClientEvents {

    private static ClientLevel clientLast = null;
    private static void registerClientEvents() {
        EntityRegistry.registerClientEvents();
        EntityRenderer.registerClientEvents();
        Mouse.registerClientEvents();
        GlobalRender.registerClientEvents();
        GuiRegistry.registerClientEvents();
        World.registerClientEvnets();
        CommonEvents.Entity.REGISTER.post(() -> REGISTER_ENTITY.execute(Runnable::run));
        CommonEvents.Tile.REGISTER.post(BlockRender::registerClientEvents);

        VBO.registerClientEvents();
        CustomTexture.registerClientEvents();

        // There is no event for the client leaving a world
        TICK.subscribe(() -> {
            ClientLevel mcw = Minecraft.getInstance().level;
            if (clientLast != mcw && clientLast != null) {
                CommonEvents.World.UNLOAD.execute(worldConsumer -> worldConsumer.accept(clientLast));
            }
            clientLast = mcw;
        });
    }

    /** Fires off a client resource reload event (UMC only).  Do not use directly */
    public static void fireReload() {
        RELOAD.execute(Runnable::run);
    }

    public enum MouseAction {
        CLICK,
        RELEASE,
        MOVE,
        SCROLL,
    }

    public static class MouseGuiEvent {
        public final MouseAction action;
        public final int x;
        public final int y;
        public final int button;
        public final double scroll;

        public MouseGuiEvent(MouseAction action, int x, int y, int button, double scroll) {
            this.action = action;
            this.x = x;
            this.y = y;
            this.button = button;
            this.scroll = scroll;
        }
    }

    public static final Event<Runnable> TICK = new Event<>();
    @Deprecated // TODO find a better hack
    public static final Event<Runnable> TICK_POST = new Event<>();
    public static final Event<Function<Player.Hand, Boolean>> DRAG = new Event<>();
    public static final Event<Function<Double, Boolean>> SCROLL = new Event<>();
    public static final Event<Function<Player.Hand, Boolean>> CLICK = new Event<>();
    public static final Event<Function<MouseGuiEvent, Boolean>> MOUSE_GUI = new Event<>();
    //? if <1.21.11 {
    /** All of the baked models, may be modified */
    public static final Event<Consumer<Map</*? if >=1.21 {*/ModelResourceLocation/*?} else {*//*net.minecraft.resources.ResourceLocation*//*?}*/, BakedModel>>> MODEL_BAKE = new Event<>();
    //?}
    public static final Event<Consumer<RegisterTextureSpriteEvent>> TEXTURE_STITCH = new Event<>();
    public static final Event<Runnable> HACKS = new Event<>();
    public static final Event<Runnable> REGISTER_ENTITY = new Event<>();
    /** Lines at the right side of the debug screen, may be modified */
    public static final Event<Consumer<List<String>>> RENDER_DEBUG = new Event<>();
    public static final Event<BiConsumer<GuiGraphics, Float>> RENDER_OVERLAY = new Event<>();
    public static final Event<BiConsumer<PoseStack, Float>> RENDER_MOUSEOVER = new Event<>();
    public static final Event<Runnable> RELOAD = new Event<>();

    /** Entry points for the platform code and mixins, which translate what the game does into the events above */
    public static final class Hooks {
        private static Vec3d dragPos = null;
        private static boolean hasHacked = false;

        public static void subscribeInternal() {
            registerClientEvents();
        }

        public static void tick() {
            if (!hasHacked && ModCore.isLoaded() && /*? if >=1.21.4 {*//*Minecraft.getInstance().isGameLoadFinished()*//*?} else if >=1.17 {*/GameRenderer.getRendertypeCutoutShader() != null/*?} else {*//*Minecraft.getInstance().getOverlay() == null*//*?}*/) {
                hasHacked = true;
                HACKS.execute(Runnable::run);
            }
            TICK.execute(Runnable::run);
        }

        public static void tickPost() {
            TICK_POST.execute(Runnable::run);
        }

        /** @return false if the screen must not handle this */
        public static boolean guiMouse(MouseAction action, double x, double y, int button, double scroll) {
            //? if >=26.3 {
            /*// The game counts left, middle and right from 1 on now
            button = switch (button) {
                case InputConstants.MOUSE_BUTTON_LEFT -> 0;
                case InputConstants.MOUSE_BUTTON_RIGHT -> 1;
                default -> button;
            };
            *///?}
            MouseGuiEvent event = new MouseGuiEvent(action, (int) x, (int) y, button, scroll);
            return MOUSE_GUI.executeCancellable(h -> h.apply(event));
        }

        /** @return false if minecraft must not handle this */
        public static boolean scroll(double delta) {
            return SCROLL.executeCancellable(x -> x.apply(delta));
        }

        private static boolean isBoundTo(KeyMapping mapping, int button) {
            InputConstants.Key key = KeyBindingHelper.getBoundKeyOf(mapping);
            return key.getType() == InputConstants.Type.MOUSE && key.getValue() == button;
        }

        /**
         * Mouse button pressed or released while no screen is open
         * @return false if minecraft must not handle this
         */
        public static boolean click(int button, boolean pressed) {
            boolean attack = isBoundTo(Minecraft.getInstance().options.keyAttack, button);
            if (!attack && !isBoundTo(Minecraft.getInstance().options.keyUse, button)) {
                return true;
            }

            if (!pressed) {
                dragPos = null;
                return true;
            }

            Player.Hand hand = attack ? Player.Hand.SECONDARY : Player.Hand.PRIMARY;
            if (!DRAG.executeCancellable(x -> x.apply(hand))) {
                dragPos = new Vec3d(0, 0, 0);
                return false;
            }
            return CLICK.executeCancellable(x -> x.apply(hand));
        }

        /** Mouse has been moved by this many pixels */
        public static void mouseMoved(double x, double y) {
            if (dragPos != null) {
                dragPos = dragPos.add(x, y, 0);
            }
        }

        public static Vec3d getDragPos() {
            return dragPos;
        }

        public static void debugText(List<String> right) {
            RENDER_DEBUG.execute(x -> x.accept(right));
        }

        public static void overlay(GuiGraphics graphics, float partialTicks) {
            cam72cam.mod.gui.helpers.GUIHelpers.graphics = graphics;
            RENDER_OVERLAY.execute(x -> x.accept(graphics, partialTicks));
        }

        public static void mouseover(PoseStack pose, float partialTicks) {
            //? if <1.21.11
            RenderType.cutout().setupRenderState();
            RENDER_MOUSEOVER.execute(x -> x.accept(pose, partialTicks));
            //? if <1.21.11
            RenderType.cutout().clearRenderState();
        }

        //? if <1.21.11 {
        public static void modelsBaked(Map</*? if >=1.21 {*/ModelResourceLocation/*?} else {*//*net.minecraft.resources.ResourceLocation*//*?}*/, BakedModel> models) {
            MODEL_BAKE.execute(x -> x.accept(models));
        }
        //?}

        public static void sprites(RegisterTextureSpriteEvent event) {
            TEXTURE_STITCH.execute(x -> x.accept(event));
        }
    }
}
