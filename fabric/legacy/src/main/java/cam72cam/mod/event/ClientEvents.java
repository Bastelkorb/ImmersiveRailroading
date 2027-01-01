package cam72cam.mod.event;

import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.entity.Player;
import cam72cam.mod.gui.helpers.GUIHelpers;
import cam72cam.mod.input.Mouse;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.render.EntityRenderer;
import cam72cam.mod.render.GlobalRender;
import cam72cam.mod.render.opengl.CustomTexture;
import cam72cam.mod.render.opengl.VBO;
import cam72cam.mod.world.World;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.registry.MutableRegistry;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/** Registry of events that fire off client side only.  Do not use directly! */
public class ClientEvents {

    private static net.minecraft.world.World clientLast = null;
    private static void registerClientEvents() {
        EntityRegistry.registerClientEvents();
        EntityRenderer.registerClientEvents();
        Mouse.registerClientEvents();
        GlobalRender.registerClientEvents();
        World.registerClientEvnets();
        CommonEvents.Entity.REGISTER.post(() -> REGISTER_ENTITY.execute(Runnable::run));

        VBO.registerClientEvents();
        CustomTexture.registerClientEvents();

        // There is no event for the client leaving a world
        TICK.subscribe(() -> {
            ClientWorld mcw = MinecraftClient.getInstance().world;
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
    public static final Event<Runnable> TICK_POST = new Event<>();
    public static final Event<Function<Player.Hand, Boolean>> DRAG = new Event<>();
    public static final Event<Function<Double, Boolean>> SCROLL = new Event<>();
    public static final Event<Function<Player.Hand, Boolean>> CLICK = new Event<>();
    public static final Event<Function<MouseGuiEvent, Boolean>> MOUSE_GUI = new Event<>();
    public static final Event<Runnable> MODEL_CREATE = new Event<>();
    public static final Event<Consumer<MutableRegistry<ModelIdentifier, BakedModel>>> MODEL_BAKE = new Event<>();
    public static final Event<Runnable> TEXTURE_STITCH = new Event<>();
    public static final Event<Runnable> REGISTER_ENTITY = new Event<>();
    public static final Event<Consumer<List<String>>> RENDER_DEBUG = new Event<>();
    public static final Event<Consumer<Float>> RENDER_OVERLAY = new Event<>();
    public static final Event<Consumer<Float>> RENDER_MOUSEOVER = new Event<>();
    public static final Event<Runnable> RELOAD = new Event<>();

    /** Entry points for the platform code and mixins, which translate what the game does into the events above */
    public static final class Hooks {
        private static Vec3d dragPos = null;

        public static void subscribeInternal() {
            registerClientEvents();
        }

        public static void tick() {
            TICK.execute(Runnable::run);
        }

        public static void tickPost() {
            TICK_POST.execute(Runnable::run);
        }

        /**
         * The current event of LWJGL's mouse while a screen is open
         * @return false if the screen must not handle this
         */
        public static boolean guiMouse() {
            int x = org.lwjgl.input.Mouse.getEventX() * GUIHelpers.getScreenWidth() / MinecraftClient.getInstance().width;
            int y = org.lwjgl.input.Mouse.getEventY() * GUIHelpers.getScreenHeight() / MinecraftClient.getInstance().height;
            int btn = org.lwjgl.input.Mouse.getEventButton();
            MouseAction action;
            if (org.lwjgl.input.Mouse.getEventButtonState()) {
                // click
                action = MouseAction.CLICK;
            } else if (btn != -1) {
                // release
                action = MouseAction.RELEASE;
            } else {
                // move
                action = MouseAction.MOVE;
            }

            double scroll = Math.signum(org.lwjgl.input.Mouse.getEventDWheel());
            if (scroll != 0) {
                action = MouseAction.SCROLL;
            }

            MouseGuiEvent event = new MouseGuiEvent(action, x, GUIHelpers.getScreenHeight() - y, btn, scroll);
            return MOUSE_GUI.executeCancellable(h -> h.apply(event));
        }

        /**
         * The current event of LWJGL's mouse while no screen is open
         * @return false if minecraft must not handle this
         */
        public static boolean worldMouse() {
            int button = org.lwjgl.input.Mouse.getEventButton();
            int wheel = org.lwjgl.input.Mouse.getEventDWheel();
            if (button == -1) {
                return wheel == 0 || scroll(wheel);
            }
            return click(button, org.lwjgl.input.Mouse.getEventButtonState());
        }

        /** False if the game must not handle it */
        public static boolean scroll(double amount) {
            return SCROLL.executeCancellable(x -> x.apply(Math.signum(amount)));
        }

        /** False if the game must not handle it */
        public static boolean click(int button, boolean pressed) {
            int attackID = MinecraftClient.getInstance().options.attackKey.getCode() + 100;
            int useID = MinecraftClient.getInstance().options.useKey.getCode() + 100;
            if (button != attackID && button != useID) {
                return true;
            }
            if (!pressed) {
                dragPos = null;
                return true;
            }

            Player.Hand hand = attackID == button ? Player.Hand.SECONDARY : Player.Hand.PRIMARY;
            if (!DRAG.executeCancellable(x -> x.apply(hand))) {
                dragPos = new Vec3d(0, 0, 0);
                return false;
            }
            return click(hand);
        }

        /** False if the game must not handle it */
        public static boolean click(Player.Hand hand) {
            return CLICK.executeCancellable(x -> x.apply(hand));
        }

        /** Mouse has been moved by this many pixels */
        public static void mouseMoved(int x, int y) {
            if (dragPos != null) {
                dragPos = dragPos.add(x, y, 0);
            }
        }

        public static Vec3d getDragPos() {
            return dragPos;
        }

        public static void modelsCreated() {
            MODEL_CREATE.execute(Runnable::run);
        }

        public static void modelsBaked(MutableRegistry<ModelIdentifier, BakedModel> models) {
            MODEL_BAKE.execute(x -> x.accept(models));
        }

        public static void sprites() {
            TEXTURE_STITCH.execute(Runnable::run);
        }

        public static void debugText(List<String> right) {
            RENDER_DEBUG.execute(x -> x.accept(right));
        }

        public static void overlay(float partialTicks) {
            RENDER_OVERLAY.execute(x -> x.accept(partialTicks));
        }

        public static void mouseover(float partialTicks) {
            RENDER_MOUSEOVER.execute(x -> x.accept(partialTicks));
        }
    }
}
