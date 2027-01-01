package cam72cam.mod.platform.client;

import cam72cam.mod.ModCore;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.particle.v1.ParticleRendererRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.ParticleGroupRenderState;

import java.util.List;

/** Particles which draw themselves. The game only knows how to draw pictures and a few of its own. */
public final class DrawnParticles extends ParticleGroup<DrawnParticles.Drawn> {
    public static final ParticleRenderType TYPE = new ParticleRenderType(ModCore.MODID + ":drawn"/*? if >=26.3 {*//*, "UMC"*//*?}*/);

    public abstract static class Drawn extends Particle {
        protected Drawn(ClientLevel level, double x, double y, double z, double xd, double yd, double zd) {
            super(level, x, y, z, xd, yd, zd);
        }

        public abstract void draw(Camera camera, float partialTicks);
    }

    private DrawnParticles(ParticleEngine engine) {
        super(engine);
    }

    public static void register() {
        ParticleRendererRegistry.register(TYPE, DrawnParticles::new);
    }

    @Override
    public ParticleGroupRenderState extractRenderState(Frustum frustum, Camera camera, float partialTicks) {
        List<Drawn> visible = List.copyOf(particles);
        return (collector, state) -> Batches.submit(collector, new PoseStack(), pose -> visible.forEach(particle -> particle.draw(camera, partialTicks)));
    }
}
