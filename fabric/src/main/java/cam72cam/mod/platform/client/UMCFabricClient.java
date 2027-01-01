package cam72cam.mod.platform.client;

import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.resource.BuiltinPack;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
//? if >=1.16 {
//? if >=1.21.11 {
/*import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
*///?} else
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
//?}
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/** Client entrypoint, connects Fabric's client events to UMC */
@Environment(EnvType.CLIENT)
public class UMCFabricClient implements ClientModInitializer {
    /** Called before anything is registered, unlike the entrypoint itself */
    public static void subscribeInternal() {
        ClientEvents.Hooks.subscribeInternal();
    }

    @Override
    public void onInitializeClient() {
        ClientTickEvents.START_CLIENT_TICK.register(client -> ClientEvents.Hooks.tick());
        ClientTickEvents.END_CLIENT_TICK.register(client -> ClientEvents.Hooks.tickPost());
        //? if <1.19.3 {
        /*net.fabricmc.fabric.api.event.client.ClientSpriteRegistryCallback.event(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS)
                .register((atlas, registry) -> ClientEvents.Hooks.sprites(new cam72cam.mod.event.platform.RegisterTextureSpriteEvent(registry::register)));
        *///?}
        ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> CommonEvents.Hooks.chunkLoad(chunk));

        // MixinLevelRenderer and MixinMouseHandlerScreens do this in older versions
        //? if >=1.21.11 {
        /*DrawnParticles.register();
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, outline) -> {
            float partialTicks = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            //? if >=26.3 {
            /^Batches.submit(context.submitNodeCollector(), context.matrices(), pose -> ClientEvents.Hooks.mouseover(pose, partialTicks));
            ^///?} else
            ClientEvents.Hooks.mouseover(context.matrices(), partialTicks);
            return true;
        });
        //? if >=26.3 {
        /^// MixinRenderGlobal does this in older versions
        net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents.END_EXTRACTION.register(context -> cam72cam.mod.render.common.TransparentParts.begin());
        WorldRenderEvents.COLLECT_SUBMITS.register(context -> Batches.submit(context.submitNodeCollector(), context.matrices(), pose -> {
            float partialTicks = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
            cam72cam.mod.math.Vec3d camera = cam72cam.mod.render.GlobalRender.getCameraPos(partialTicks);
            cam72cam.mod.render.GlobalRender.renderGlobalFuncs(
                    new cam72cam.mod.render.opengl.RenderState(pose).translate(-camera.x, -camera.y, -camera.z), partialTicks);
            // Nothing else is added to the world after this
            cam72cam.mod.render.common.TransparentParts.end(cam72cam.mod.math.Vec3d.ZERO);
        }));
        ^///?}
        *///?} else if >=1.16 {
        WorldRenderEvents.BLOCK_OUTLINE.register((context, outline) -> {
            if (context.matrixStack() != null) {
                ClientEvents.Hooks.mouseover(context.matrixStack(), context./*? if >=1.21 {*/tickCounter().getGameTimeDeltaPartialTick(true)/*?} else {*//*tickDelta()*//*?}*/);
            }
            return true;
        });
        //?}

        //? if >=1.16 {
        // Dragging is missing here, see MixinMouseHandler
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            ScreenMouseEvents.allowMouseClick(screen).register((current, /*? if >=1.21.11 {*//*event*//*?} else {*/x, y, button/*?}*/) ->
                    ClientEvents.Hooks.guiMouse(ClientEvents.MouseAction.CLICK, /*? if >=1.21.11 {*//*event.x(), event.y(), event.button()*//*?} else {*/x, y, button/*?}*/, 0));
            ScreenMouseEvents.allowMouseRelease(screen).register((current, /*? if >=1.21.11 {*//*event*//*?} else {*/x, y, button/*?}*/) ->
                    ClientEvents.Hooks.guiMouse(ClientEvents.MouseAction.RELEASE, /*? if >=1.21.11 {*//*event.x(), event.y(), event.button()*//*?} else {*/x, y, button/*?}*/, 0));
            ScreenMouseEvents.allowMouseScroll(screen).register((current, x, y, horizontal, vertical) ->
                    ClientEvents.Hooks.guiMouse(ClientEvents.MouseAction.SCROLL, x, y, -1, vertical));
        });
        //?}
    }

    /** Called right before the resource packs are discovered for the first time, OpenGL is available */
    public static void setupResources(Minecraft minecraft) {
        ModCore.setupResources();
        // Has to be the first one, as others may depend on what is loaded here
        ((ReloadableResourceManager) minecraft.getResourceManager()).registerReloadListener(new Loader());
    }

    /** Loads the mods while the loading screen is displayed */
    private static class Loader implements PreparableReloadListener {
        private boolean initialized = false;

        @Override
        //? if >=1.21.11 {
        /*public CompletableFuture<Void> reload(SharedState state, Executor background, PreparationBarrier barrier, Executor game) {
        *///?} else {
        public CompletableFuture<Void> reload(PreparationBarrier barrier, ResourceManager manager,
                                              /*? if <1.21.4 {*/ProfilerFiller prepareProfiler, ProfilerFiller applyProfiler, /*?}*/Executor background, Executor game) {
        //?}
            boolean first = !initialized;
            initialized = true;
            return CompletableFuture.runAsync(() -> {
                if (first) {
                    crashOnFailure(ModCore::initialize);
                }
            }, background).thenCompose(barrier::wait).thenRunAsync(() -> {
                if (first) {
                    crashOnFailure(ModCore::finish);
                    //? if <1.19.3 {
                    /*cam72cam.mod.item.CustomItem.contentLoaded = true;
                    Minecraft.getInstance().createSearchTrees();
                    *///?}
                }
                ClientEvents.fireReload();
                BuiltinPack.reload();
            }, game);
        }

        /** Minecraft would silently retry without any resource pack otherwise */
        private static void crashOnFailure(Runnable phase) {
            try {
                phase.run();
            } catch (Throwable e) {
                ModCore.catching(e);
                Minecraft.getInstance().delayCrash(/*? if <1.19 && >=1.18 {*//*() -> *//*?}*/CrashReport.forThrowable(e, "Loading Immersive Railroading"));
                throw e;
            }
        }

        //? if >=1.15
        @Override
        public String getName() {
            return ModCore.NAME;
        }
    }
}
