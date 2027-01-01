package cam72cam.mod.render;

import cam72cam.mod.entity.Entity;
import cam72cam.mod.entity.EntityRegistry;
import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.entity.SeatEntity;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.platform.client.Batches;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import com.mojang.blaze3d.vertex.PoseStack;
//? if >=26.4 {
/*import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.entity.EntityRenderers;
*///?} else
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.Map;

/** Entity Rendering Registry */
public class EntityRenderer<T extends ModdedEntity> extends net.minecraft.client.renderer.entity.EntityRenderer<T, EntityRenderer.State> {
    private static final Map<Class<? extends Entity>, IEntityRender> renderers = new HashMap<>();

    public static void registerClientEvents() {
        // Hook in our entity renderer which will dispatch to the IEntityRenderers
        ClientEvents.REGISTER_ENTITY.subscribe(() -> renderers.forEach((cls, renderer) ->
                /*? if >=26.4 {*//*EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, *//*?} else {*/EntityRendererRegistry.register(/*?}*/EntityRegistry.type(cls), new EntityRendererProvider<ModdedEntity>() {
                    // Must not be the same one for all of them, as the registry of the game refuses that
                    @Override
                    public EntityRenderer<ModdedEntity> create(Context context) {
                        return new EntityRenderer<>(context);
                    }
                })));

        // Don't render seat entities
        ClientEvents.REGISTER_ENTITY.subscribe(() -> registerInvisible(SeatEntity.TYPE, SeatEntity.class));
    }

    static <E extends net.minecraft.world.entity.Entity> void registerInvisible(EntityType<E> type, Class<E> cls) {
        /*? if >=26.4 {*//*EntityRenderers.register(BuiltInClientRegistries.ENTITY_RENDERER, *//*?} else {*/EntityRendererRegistry.register(/*?}*/type, manager -> new net.minecraft.client.renderer.entity.EntityRenderer<E, EntityRenderState>(manager) {
            @Override
            public EntityRenderState createRenderState() {
                return new EntityRenderState();
            }
        });
    }

    /** Internal, do not use */
    public EntityRenderer(EntityRendererProvider.Context factory) {
        super(factory);
    }

    /** This is how you register your entities renderer */
    public static void register(Class<? extends Entity> type, IEntityRender render) {
        renderers.put(type, render);
    }

    /** What is drawn is no longer the entity itself. Our models need all of it though, and are drawn in the same frame. */
    public static class State extends EntityRenderState {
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
        state.yaw = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        state.partialTicks = partialTicks;
    }

    @Override
    protected AABB getBoundingBoxForCulling(T entity/*? if >=26.3 {*//*, float partialTicks*//*?}*/) {
        return entity.getBoundingBoxForCulling();
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        ModdedEntity entity = state.entity;
        float yaw = state.yaw;
        float partialTicks = state.partialTicks;
        int light = state.lightCoords;
        Batches.submit(collector, pose, matrices -> render(entity, matrices, light, yaw, partialTicks));
    }

    private static void render(ModdedEntity stock, PoseStack pose, int light, float entityYaw, float partialTicks) {
        Entity self = stock.getSelf();

        int j = (light >> 4) & 0xF;
        int k = (light >> 20) & 0xF;

        RenderState state = new RenderState(pose).lightmap(j / 15f, k / 15f);
        state.rotate(180 - entityYaw, 0, 1, 0);
        state.rotate(self.getRotationPitch(partialTicks), 1, 0, 0);
        state.rotate(self.getRotationRoll(partialTicks), 0, 0, 1);
        state.rotate(-90, 0, 1, 0);
        state.stage(RenderContext.Stage.ENTITY);

        //Set up our own light state
        RenderContext.lastLightX = j / 15f;
        RenderContext.lastLightY = k / 15f;

        // State may be modified in render, before calling in to post-render
        IEntityRender renderer = renderers.get(self.getClass());
        renderer.render(self, state.clone(), partialTicks);
        renderer.postRender(self, state, partialTicks);
    }
}
