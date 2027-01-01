package cam72cam.mod.render;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.entity.Player;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.util.With;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.CameraView;
import net.minecraft.client.render.CullingCameraView;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.entity.EntityRenderDispatcher;

import java.util.ArrayList;
import java.util.List;

/** Global Render Registry and helper functions */
public class GlobalRender {
    // Fire these off every tick
    private static final List<RenderFunction> renderFuncs = new ArrayList<>();

    /** Internal, hooked into event system directly */
    public static void registerClientEvents() {
        // Nice to have GPU info in F3
        ClientEvents.RENDER_DEBUG.subscribe(right -> {
            if (GPUInfo.hasGPUInfo()) {
                int i;
                for (i = 0; i < right.size(); i++) {
                    if (right.get(i).startsWith("Display: ")) {
                        i++;
                        break;
                    }
                }
                right.add(i, GPUInfo.debug());
            }
        });
    }

    /** Register a function that is called (with partial ticks) during the Block Entity render phase */
    public static void registerRender(RenderFunction func) {
        renderFuncs.add(func);
    }

    /** Register a function that is called (with partial ticks) during the UI render phase */
    public static void registerOverlay(RenderFunction func) {
        ClientEvents.RENDER_OVERLAY.subscribe(partialTicks ->
                func.render(new RenderState().stage(RenderContext.Stage.GUI), partialTicks));
    }

    /** Register a function that is called to render during the mouse over phase (only if a block is moused over) */
    public static void registerItemMouseover(CustomItem item, MouseoverEvent fn) {
        ClientEvents.RENDER_MOUSEOVER.subscribe(partialTicks -> {
            if (MinecraftClient.getBlockMouseOver() != null) {
                Player player = MinecraftClient.getPlayer();
                if (item.internal == player.getHeldItem(Player.Hand.PRIMARY).internal.getItem()) {
                    fn.render(player, player.getHeldItem(Player.Hand.PRIMARY), MinecraftClient.getBlockMouseOver(), MinecraftClient.getPosMouseOver(),
                              new RenderState().stage(RenderContext.Stage.OVERLAY), partialTicks);
                }
            }
        });
    }

    /** Is MC in the Transparent Render Pass? */
    public static boolean isTransparentPass() {
        return false; // Only Forge renders entities more than once
    }

    /** Get global position of the player's eyes (with partialTicks taken into account) */
    public static Vec3d getCameraPos(float partialTicks) {
        net.minecraft.entity.Entity playerRender = net.minecraft.client.MinecraftClient.getInstance().getCameraEntity();
        double d0 = playerRender.prevTickX + (playerRender.x - playerRender.prevTickX) * partialTicks;
        double d1 = playerRender.prevTickY + (playerRender.y - playerRender.prevTickY) * partialTicks;
        double d2 = playerRender.prevTickZ + (playerRender.z - playerRender.prevTickZ) * partialTicks;
        return new Vec3d(d0, d1, d2);
    }

    /** Internal camera helper */
    static CameraView getCamera(float partialTicks) {
        Frustum ch = new Frustum();
        ch.start();
        CameraView camera = new CullingCameraView(ch); // Must be new instance per Johni0702 otherwise will be affected by weird global state!
        Vec3d cameraPos = getCameraPos(partialTicks);
        camera.setPos(cameraPos.x, cameraPos.y, cameraPos.z);
        return camera;
    }

    /** Return the render distance in meters */
    public static int getRenderDistance() {
        return net.minecraft.client.MinecraftClient.getInstance().options.viewDistance * 16;
    }


    /** Similar to drawNameplate */
    public static void drawText(String str, RenderState state, Vec3d pos, float scale, float rotate)
    {
        EntityRenderDispatcher renderManager = net.minecraft.client.MinecraftClient.getInstance().getEntityRenderManager();
        float viewerYaw = renderManager.yaw + rotate;
        float viewerPitch = renderManager.pitch;
        boolean isThirdPersonFrontal = renderManager.options.perspective == 2;

        TextRenderer fontRendererIn = net.minecraft.client.MinecraftClient.getInstance().textRenderer;

        state = state.clone()
                .lighting(false)
                .depth_test(false)
                .color(1, 1, 1, 1)
                .translate(pos.x, pos.y, pos.z)
                .rotate(-viewerYaw, 0.0F, 1.0F, 0.0F)
                .rotate((float) (isThirdPersonFrontal ? -1 : 1) * viewerPitch, 1.0F, 0.0F, 0.0F)
                .scale(scale, scale, scale)
                .scale(-0.025F, -0.025F, 0.025F)
                .stage(RenderContext.Stage.OVERLAY_TEXT);

        try (With ctx = RenderContext.apply(state)) {
            fontRendererIn.draw(str, -fontRendererIn.getStringWidth(str) / 2, 0, -1);
        }
    }

    /** Draws centered text (does not rotate towards player) */
    public static void drawRawCenteredText(String str, RenderState state, int color)
    {
        TextRenderer fontRendererIn = net.minecraft.client.MinecraftClient.getInstance().textRenderer;

        state.color(1,1,1,1).alpha_test(true).stage(RenderContext.Stage.OVERLAY_TEXT);

        try (With ignored = RenderContext.apply(state)) {
            fontRendererIn.draw(str, -fontRendererIn.getStringWidth(str) / 2, 0, color);
        }
    }

    /** Draws left-oriented text (does not rotate towards player) */
    public static void drawRawLeftOrientedText(String str, RenderState state, int color)
    {
        TextRenderer fontRendererIn = net.minecraft.client.MinecraftClient.getInstance().textRenderer;

        state.color(1,1,1,1).alpha_test(true);
        state.stage(RenderContext.Stage.OVERLAY_TEXT);

        try (With ignored = RenderContext.apply(state)) {
            fontRendererIn.draw(str, 0, 0, color);
        }
    }

    /** Draws right-oriented text (does not rotate towards player) */
    public static void drawRawRightOrientedText(String str, RenderState state, int color)
    {
        TextRenderer fontRendererIn = net.minecraft.client.MinecraftClient.getInstance().textRenderer;

        state.color(1,1,1,1).alpha_test(true).stage(RenderContext.Stage.OVERLAY_TEXT);

        try (With ignored = RenderContext.apply(state)) {
            fontRendererIn.draw(str, -fontRendererIn.getStringWidth(str), 0, color);
        }
    }

    /**
     * Converts rgb to single 24bit-integer (can be used for methods using 'int color')
     * Values should be between 0 and 255, there is no validation.
     */
    public static int rgbToInt(int red, int green, int blue){

        return 255 << 24 | red << 16 | green << 8 | blue;
    }

    @FunctionalInterface
    public interface MouseoverEvent {
        void render(Player player, ItemStack stack, Vec3i pos, Vec3d offset, RenderState state, float partialTicks);
    }

    /** Internal, don't use*/
    public static void renderGlobalFuncs(RenderState state, float partialTicks) {
        renderFuncs.forEach(r -> r.render(state, partialTicks));
    }
}
