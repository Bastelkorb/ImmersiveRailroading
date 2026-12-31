package cam72cam.mod.render;

import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.entity.SeatEntity;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
//? if >=1.17
import net.minecraft.client.renderer.entity.EntityRendererProvider;
//? if >=1.17 {
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
//?} else if >=1.15 {
/*import net.fabricmc.fabric.api.client.rendereregistry.v1.EntityRendererRegistry;
*///?} else {
/*import net.fabricmc.fabric.api.client.render.EntityRendererRegistry;
*///?}
import net.minecraft.resources.ResourceLocation;

import org.jetbrains.annotations.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Entity Rendering Registry */
public class EntityRenderer<T extends ModdedEntity> extends net.minecraft.client.renderer.entity.EntityRenderer<T/*? if >=1.21.4 {*//*, EntityRenderer.State*//*?}*/> {
    private static Map<Class<? extends Entity>, IEntityRender> renderers = new HashMap<>();

    static {
        /*
        ClientEvents.REGISTER_ENTITY.subscribe(() -> {
            ModCore.info("Attempting to detect optifine...");
            try {
                Class<?> opticlass = Class.forName("net.optifine.Config");
                ModCore.debug("Optifine class" + opticlass);

                ModCore.warn("===========================================================================");
                ModCore.warn("             DETECTED OPTIFINE, PATCHING CRAP THAT IT BROKE...             ");
                ModCore.warn("===========================================================================");

                OPTIFINE_SUCKS.subscribe(EntityRenderer::renderLargeEntities);
            } catch (ClassNotFoundException e) {
                ModCore.info("Optifine not detected, phew");
            }
        });*/
    }

    public static void registerClientEvents() {
        // Hook in our entity renderer which will dispatch to the IEntityRenderers
        ClientEvents.REGISTER_ENTITY.subscribe(() -> {
            //? if >=1.15 {
            renderers.forEach((cls, renderer) -> {
                EntityRendererRegistry./*? if >=1.17 {*/register(EntityRegistry.type(cls), EntityRenderer::new)/*?} else {*//*INSTANCE.register(EntityRegistry.type(cls), (manager, context) -> new EntityRenderer<>(manager))*//*?}*/;
            });
            //?} else
            /*EntityRendererRegistry.INSTANCE.register(ModdedEntity.class, (manager, context) -> new EntityRenderer<>(manager));*/
        });

        // Don't render seat entities
        ClientEvents.REGISTER_ENTITY.subscribe(() -> registerInvisible(SeatEntity.TYPE, SeatEntity.class));
        //? if <1.17
        /*ClientEvents.REGISTER_ENTITY.subscribe(Light::registerRenderers);*/
    }

    static <E extends net.minecraft.world.entity.Entity> void registerInvisible(net.minecraft.world.entity.EntityType<E> type, Class<E> cls) {
        EntityRendererRegistry./*? if >=1.17 {*/register(type, manager/*?} else {*//*INSTANCE.register(/^? if >=1.15 {^/type/^?} else {^//^cls^//^?}^/, (manager, context)*//*?}*/ -> new net.minecraft.client.renderer.entity.EntityRenderer<E/*? if >=1.21.4 {*//*, net.minecraft.client.renderer.entity.state.EntityRenderState*//*?}*/>(manager) {
            //? if >=1.21.4 {
            /*@Override
            public net.minecraft.client.renderer.entity.state.EntityRenderState createRenderState() {
                return new net.minecraft.client.renderer.entity.state.EntityRenderState();
            }
            *///?} else {
            @Nullable
            @Override
            public ResourceLocation getTextureLocation(E entity) {
                return null;
            }
            //?}
        });
    }

    /** Internal, do not use */
    public EntityRenderer(/*? if >=1.17 {*/EntityRendererProvider.Context/*?} else {*//*net.minecraft.client.renderer.entity.EntityRenderDispatcher*//*?}*/ factory) {
        super(factory);
    }

    /** This is how you register your entities renderer */
    public static void register(Class<? extends Entity> type, IEntityRender render) {
        renderers.put(type, render);
    }

    /** Fixed in 1.15? Minecraft yes! Optifine Broke it!
     * Sooo this is a fun one...
     * <p>
     * MC culls out entities in chunks that are not in view, which breaks when entities span chunk boundaries
     * <p>
     * For 1-2 block entities, this is barely noticeable.  For large entities it's a problem.
     * <p>
     * We try to detect entities in this edge case and render them here to prevent the issue.
     *
     */
    /*
    private static void renderLargeEntities(RenderWorldLastEvent event) {
        if (GlobalRender.isTransparentPass()) {
            return;
        }

        Minecraft.getInstance().getProfiler().push("large_entity_helper");

        float partialTicks = event.getPartialTicks();
        EntityRenderDispatcher renderManager = Minecraft.getInstance().getEntityRenderDispatcher();

        Camera info = GlobalRender.getCamera(event.getPartialTicks());
        Vec3 vec3d = info.getPosition();
        double camX = vec3d.x();
        double camY = vec3d.y();
        double camZ = vec3d.z();

        ClippingHelper camera = new ClippingHelper(event.getMatrixStack().last().pose(), event.getProjectionMatrix());
        camera.prepare(camX, camY, camZ);

        World world = MinecraftClient.getPlayer().getWorld();
        List<Entity> entities = world.getEntities(Entity.class);
        for (Entity entity : entities) {
            if (!(entity.internal instanceof ModdedEntity)) {
                continue;
            }

            // Duplicate forge logic and render entity if the chunk is not rendered but entity is visible (MC entitysize issues/optimization)
            double yoff = ((int)entity.getPosition().y) >> 4 << 4;
            Vec3d min = entity.getBlockPosition().toChunkMin();
            min = new Vec3d(min.x, yoff, min.z);
            Vec3d max = entity.getBlockPosition().toChunkMax();
            max = new Vec3d(max.x, yoff + 16, max.z);
            AABB chunk = new AABB(min.internal(), max.internal());
            if (!camera.isVisible(chunk) && camera.isVisible(entity.internal.getBoundingBoxForCulling())) {
                net.minecraft.world.entity.Entity entityIn = entity.internal;
                double d0 = MathHelper.lerp(partialTicks, entityIn.xo, entityIn.getX());
                double d1 = MathHelper.lerp(partialTicks, entityIn.yo, entityIn.getY());
                double d2 = MathHelper.lerp(partialTicks, entityIn.zo, entityIn.getZ());
                float f = MathHelper.lerp(partialTicks, entityIn.yRotO, entityIn.yRot);
                renderManager.render(entityIn, d0 - camX, d1 - camY, d2 - camZ, f, partialTicks, event.getMatrixStack(), Minecraft.getInstance().renderBuffers().bufferSource(), renderManager.getPackedLightCoords(entityIn, partialTicks));
            }
        }

        Minecraft.getInstance().getProfiler().pop();
    }*/

    //? if >=1.21.4 {
    /*/^* What is drawn is no longer the entity itself. Our models need all of it though, and are drawn right after this has been filled. ^/
    public static class State extends net.minecraft.client.renderer.entity.state.EntityRenderState {
        private ModdedEntity entity;
        private float yaw;
        private float partialTicks;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(T entity, State state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        state.entity = entity;
        state.yaw = net.minecraft.util.Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        state.partialTicks = partialTicks;
    }

    @Override
    protected net.minecraft.world.phys.AABB getBoundingBoxForCulling(T entity) {
        return entity.getBoundingBoxForCulling();
    }
    *///?}

    @Override
    //? if >=1.21.4 {
    /*public void render(State rendered, PoseStack p_225623_4_, MultiBufferSource p_225623_5_, int i) {
        ModdedEntity stock = rendered.entity;
        float entityYaw = rendered.yaw;
        float partialTicks = rendered.partialTicks;
    *///?} else if >=1.15 {
    public void render(T stock, float entityYaw, float partialTicks, PoseStack p_225623_4_, MultiBufferSource p_225623_5_, int i) {
    //?} else {
    /*public void render(T stock, double x, double y, double z, float entityYaw, float partialTicks) {
        PoseStack p_225623_4_ = new PoseStack(x, y, z);
        int i = stock.getLightColor();
    *///?}
        Entity self = stock.getSelf();

        RenderType.cutout().setupRenderState();

        int j = (i >> 4) & 0xF;
        int k = (i >> 20) & 0xF;
        RenderState state = new RenderState(p_225623_4_).lightmap(j / 15f, k / 15f);
        state.rotate(180 - entityYaw, 0, 1, 0);
        state.rotate(self.getRotationPitch(partialTicks), 1, 0, 0);
        state.rotate(self.getRotationRoll(partialTicks), 0, 0, 1);
        state.rotate(-90, 0, 1, 0);
        state.stage(RenderContext.Stage.ENTITY);
        //Set up our own light state
        RenderContext.lastLightX = j / 15f;
        RenderContext.lastLightY = k / 15f;

        setupLight(true);
        // State may be modified in render, before calling in to post-render
        renderers.get(self.getClass()).render(self, state.clone(), partialTicks);
        setupLight(false);
        RenderType.cutout().clearRenderState();

        //Enable translucent for post render
        RenderType.translucent().setupRenderState();
        setupLight(true);
        renderers.get(self.getClass()).postRender(self, state, partialTicks);
        setupLight(false);
        RenderType.translucent().clearRenderState();
    }

    /** The shaders take care of this since 1.17, and it is always on for entities before 1.15 */
    private static void setupLight(boolean on) {
        //? if <1.17 && >=1.15 {
        /*if (on) {
            com.mojang.blaze3d.platform.Lighting.turnBackOn();
            net.minecraft.client.Minecraft.getInstance().gameRenderer.lightTexture().turnOnLightLayer();
        } else {
            net.minecraft.client.Minecraft.getInstance().gameRenderer.lightTexture().turnOffLightLayer();
            com.mojang.blaze3d.platform.Lighting.turnOff();
        }
        *///?}
    }

    //? if <1.21.4 {
    @Nullable
    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return null;
    }
    //?}
}
