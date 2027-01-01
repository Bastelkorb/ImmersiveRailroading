package cam72cam.mod.render;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.render.opengl.RenderContext;
import cam72cam.mod.render.opengl.RenderState;
import cam72cam.mod.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.particle.ParticleType;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.MathHelper;
import util.Matrix4;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Registry and Abstraction for Particles
 * <p>
 * Try not to allocate anything for each render frame...
 * */
public abstract class Particle {
    /** Current position of the particle */
    protected double posX;
    protected double posY;
    protected double posZ;

    /** Current alive ticks of the particle */
    protected long ticks;
    /** Used internally for multirendering */
    boolean canRender = true;
    /** Used internally for rendering */
    protected double renderX;
    protected double renderY;
    protected double renderZ;

    /** Simple registration */
    public static <P extends ParticleData> Consumer<P> register(Function<P, Particle> ctr) {
        return register(ctr, null);
    }

    /** Particle registration with multi-particle renderer (useful for efficient shaders / textures) */
    public static <P extends ParticleData, I extends Particle> Consumer<P> register(Function<P, I> ctr, MultiRenderer<I> renderer) {
        List<I> particles = new ArrayList<>();

        return data -> {
            I ip = ctr.apply(data);
            net.minecraft.client.particle.Particle p = new net.minecraft.client.particle.Particle(data.world.internal, data.pos.x, data.pos.y, data.pos.z, data.motion.x, data.motion.y, data.motion.z) {
                {
                    maxAge = data.lifespan;
                    velocityX = data.motion.x;
                    velocityY = data.motion.y;
                    velocityZ = data.motion.z;
                    ip.posX = field_13428;
                    ip.posY = field_13429;
                    ip.posZ = field_13430;
                }

                @Override
                public boolean method_12248() {
                    return !ip.depthTestEnabled();
                }

                @Override
                public void method_12241() {
                    super.method_12241();
                    ip.posX = field_13428;
                    ip.posY = field_13429;
                    ip.posZ = field_13430;
                }

                @Override
                public void draw(BufferBuilder buffer, Entity entityIn, float partialTicks, float rotationX, float rotationZ, float rotationYZ, float rotationXY, float rotationXZ) {
                    ip.ticks = age;
                    ip.renderX = field_13428 - field_1722 + this.velocityX * partialTicks;
                    ip.renderY = field_13429 - field_1723 + this.velocityY * partialTicks;
                    ip.renderZ = field_13430 - field_1724 + this.velocityZ * partialTicks;

                    if (renderer == null) {
                        RenderState state = new RenderState();
                        state.stage(RenderContext.Stage.ENTITY);
                        state.translate(ip.renderX, ip.renderY, ip.renderZ);
                        ip.render(state, partialTicks);
                    } else {
                        if (!ip.canRender) {
                            renderer.accept(particles, new RenderState(), partialTicks);
                            particles.forEach(p -> p.canRender = true);
                            particles.clear();
                        }
                        particles.add(ip);
                        ip.canRender = false;
                    }
                }
            };

            net.minecraft.client.MinecraftClient.getInstance().particleManager.method_12256(p);
        };
    }

    /** Should depth test be applied to this particle? */
    protected abstract boolean depthTestEnabled();

    /** Render this particle */
    protected abstract void render(RenderState state, float partialTicks);

    protected void lookAtPlayer(Matrix4 mat) {
        Vec3d eyes = MinecraftClient.getPlayer().getPositionEyes();
        double x = eyes.x - posX;
        double y = eyes.y - posY;
        double z = eyes.z - posZ;
        mat.rotate(Math.toRadians(180 - Math.toDegrees(MathHelper.atan2(-x, z))), 0, 1, 0);
        mat.rotate(Math.toRadians(180 - Math.toDegrees(MathHelper.atan2(Math.sqrt(z * z + x * x), y))) + 90, 1, 0, 0);
    }

    public static void renderVanilla(VanillaParticles vanilla, Vec3d pos, Vec3d velocity, float scale) {
        if (scale < 1E-7) return;

        int extraArgument = 0;

        if (vanilla == VanillaParticles.DIRT_DUST) {
            extraArgument = Block.getByBlockState(Blocks.DIRT.getDefaultState());
        } else if (vanilla == VanillaParticles.SAND_DUST) {
            extraArgument = Block.getByBlockState(Blocks.SAND.getDefaultState());
        }

        net.minecraft.client.particle.Particle particle;
        particle = net.minecraft.client.MinecraftClient.getInstance().particleManager.addParticle(
                vanilla.internal.getId(), pos.x, pos.y, pos.z, velocity.x, velocity.y, velocity.z, extraArgument);

        if (particle != null) {
            particle.scale(scale);
        }
    }

    /** Used to render multiple particles in the same function for efficiency */
    @FunctionalInterface
    public interface MultiRenderer<I extends Particle> {
        void accept(List<I> l, RenderState state, float pt);
    }

    /** Data to be stored for each particle (can be extended) */
    public static class ParticleData {
        public final World world;
        public final Vec3d pos;
        public final Vec3d motion;
        public final int lifespan;

        public ParticleData(World world, Vec3d pos, Vec3d motion, int lifespan) {
            this.world = world;
            this.pos = pos;
            this.motion = motion;
            this.lifespan = lifespan;
        }
    }

    public enum VanillaParticles {
        ANGRY_VILLAGER(ParticleType.ANGRY_VILLAGER),
        BUBBLE(ParticleType.BUBBLE),
        CRITICAL_HIT(ParticleType.CRIT),
        CRITICAL_MAGIC_HIT(ParticleType.CRIT_MAGIC),
        DIRT_DUST(ParticleType.BLOCK_DUST),
        EXPLOSION(ParticleType.HUGE_EXPLOSION),
        FLAME(ParticleType.FIRE),
        HAPPY_VILLAGER(ParticleType.HAPPY_VILLAGER),
        HEART(ParticleType.HEART),
        LAVA(ParticleType.LAVA),
        LAVA_DROP(ParticleType.LAVA_DRIP),
        LARGE_SMOKE(ParticleType.SMOKE_LARGE),
        NORMAL_SMOKE(ParticleType.SMOKE),
        NOTE(ParticleType.NOTE),
        REDSTONE(ParticleType.REDSTONE),
        RUNE(ParticleType.ENCHANTMENT_TABLE),
        SAND_DUST(ParticleType.BLOCK_DUST),
        SNOWBALL_BREAKING(ParticleType.SNOWBALL),
        SNOW_SHOVEL(ParticleType.SNOW_SHOVEL),
        WATER_DRIP(ParticleType.WATER_DRIP),
        WATER_SPLASH(ParticleType.WATER)
        ;

        private final ParticleType internal;

        VanillaParticles(ParticleType type) {
            this.internal = type;
        }
    }
}
