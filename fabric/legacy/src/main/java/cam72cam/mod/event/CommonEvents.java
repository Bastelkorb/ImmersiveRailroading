package cam72cam.mod.event;

import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.world.ChunkPos;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;

import java.io.File;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Registry of events that fire off on both client and server.  Do not use directly! */
public class CommonEvents {
    public static final class World {
        public static final Event<Consumer<net.minecraft.world.World>> LOAD = new Event<>();
        public static final Event<Consumer<net.minecraft.world.World>> UNLOAD = new Event<>();
        public static final Event<Consumer<net.minecraft.world.World>> TICK = new Event<>();
    }

    /**
     * Server-side persistence events. The directory is {@code <save>/umc/<dimension>} (e.g.
     * {@code umc/minecraft_overworld}). Each mod should create its own subdirectory when writing.
     * LOAD runs after the world is registered and UNLOAD before it is removed.
     */
    public static final class WorldData {
        public static final Event<BiConsumer<cam72cam.mod.world.World, File>> LOAD = new Event<>();
        public static final Event<BiConsumer<cam72cam.mod.world.World, File>> SAVE = new Event<>();
        public static final Event<BiConsumer<cam72cam.mod.world.World, File>> UNLOAD = new Event<>();

        static File directory(File saveRoot, String dimensionId) {
            return new File(new File(saveRoot, "umc"), dimensionId.replace(':', '_'));
        }
    }

    public static final class Block {
        public static final Event<Runnable> REGISTER = new Event<>();
        public static final Event<BlockBrokenEvent> BROKEN = new Event<>();
    }

    public static final class Item {
        public static final Event<Runnable> REGISTER = new Event<>();
    }

    public static final class Recipe {
        public static final Event<Runnable> REGISTER = new Event<>();
    }

    public static final class Entity {
        public static final Event<Runnable> REGISTER = new Event<>();
        public static final Event<EntityJoinEvent> JOIN = new Event<>();
    }

    @FunctionalInterface
    public interface BlockBrokenEvent {
        boolean onBroken(net.minecraft.world.World world, BlockPos pos, PlayerEntity player);
    }

    @FunctionalInterface
    public interface EntityJoinEvent {
        boolean onJoin(net.minecraft.world.World world, net.minecraft.entity.Entity entity);
    }

    /** Entry points for the platform code and mixins, which translate what the game does into the events above */
    public static final class Hooks {
        public static void subscribeInternal() {
            cam72cam.mod.world.World.registerEvents();
            cam72cam.mod.entity.EntityRegistry.registerEvents();
        }

        public static void registerContent() {
            Block.REGISTER.execute(Runnable::run);
            Item.REGISTER.execute(Runnable::run);
            Entity.REGISTER.execute(Runnable::run);
        }

        /** Everything that recipes may refer to has to be there by then */
        public static void registerRecipes() {
            Recipe.REGISTER.execute(Runnable::run);
        }

        public static void worldLoad(net.minecraft.world.World world) {
            World.LOAD.execute(x -> x.accept(world));
            fireWorldData(world, WorldData.LOAD);
        }

        public static void worldSave(net.minecraft.world.World world) {
            fireWorldData(world, WorldData.SAVE);
        }

        public static void worldUnload(net.minecraft.world.World world) {
            try {
                fireWorldData(world, WorldData.UNLOAD);
            } finally {
                World.UNLOAD.execute(x -> x.accept(world));
            }
        }

        private static void fireWorldData(net.minecraft.world.World level, Event<BiConsumer<cam72cam.mod.world.World, File>> callbacks) {
            if (level.isClient) return;

            // Look up the registered wrapper without creating a world during unload.
            cam72cam.mod.world.World world = cam72cam.mod.world.World.get(level.dimension.getDimensionType().getId(), false);
            if (world == null || world.internal != level) return;

            File directory = WorldData.directory(level.getSaveHandler().getWorldFolder(), world.getStringId());
            callbacks.execute(callback -> callback.accept(world, directory));
        }

        public static void worldTick(net.minecraft.world.World world) {
            World.TICK.execute(x -> x.accept(world));
        }

        /** @return false if the block must not be broken */
        public static boolean blockBreak(net.minecraft.world.World world, BlockPos pos, PlayerEntity player) {
            return Block.BROKEN.executeCancellable(x -> x.onBroken(world, pos, player));
        }

        /** @return false if the entity must not be added to the world */
        public static boolean entityJoin(net.minecraft.world.World world, net.minecraft.entity.Entity entity) {
            return Entity.JOIN.executeCancellable(x -> x.onJoin(world, entity));
        }

        public static void entityEnteringChunk(net.minecraft.entity.Entity entity, int newX, int newZ) {
            if (entity instanceof ModdedEntity) {
                ModdedEntity modded = (ModdedEntity) entity;
                cam72cam.mod.world.World.get(modded.world).tracker
                        .move(modded,
                              //Don't calculate Y in 1.16- as no corresponding event posted
                              ChunkPos.asLong(entity.chunkX, 0, entity.chunkZ),
                              ChunkPos.asLong(newX, 0, newZ));
            }
        }
    }
}
