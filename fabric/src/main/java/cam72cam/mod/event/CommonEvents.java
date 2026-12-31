package cam72cam.mod.event;

import cam72cam.mod.entity.ModdedEntity;
import cam72cam.mod.event.platform.RegisterAdvancementEvent;
import cam72cam.mod.event.platform.RegisterBlockTagEvent;
import cam72cam.mod.event.platform.RegisterItemTagEvent;
import cam72cam.mod.event.platform.RegisterRecipeEvent;
import cam72cam.mod.platform.Registrar;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.chunk.ChunkAccess;

import java.util.function.Consumer;

/** Registry of events that fire off on both client and server.  Do not use directly! */
public class CommonEvents {
    public static final class World {
        public static final Event<Consumer<Level>> LOAD = new Event<>();
        public static final Event<Consumer<Level>> UNLOAD = new Event<>();
        public static final Event<Consumer<ServerLevel>> SAVE = new Event<>();
        public static final Event<Consumer<Level>> TICK = new Event<>();
        public static final Event<Consumer<ChunkAccess>> LOAD_CHUNK = new Event<>();
    }

    public static final class Block {
        public static final Event<Consumer<Registrar<net.minecraft.world.level.block.Block>>> REGISTER = new Event<>();
        public static final Event<BlockBrokenEvent> BROKEN = new Event<>();
        public static final Event<Consumer<RegisterBlockTagEvent>> TAGS = new Event<>();
    }

    public static final class Tile {
        public static final Event<Consumer<Registrar<BlockEntityType<?>>>> REGISTER = new Event<>();
    }

    public static final class Item {
        public static final Event<Consumer<Registrar<net.minecraft.world.item.Item>>> REGISTER = new Event<>();
        public static final Event<Consumer<RegisterItemTagEvent>> TAGS = new Event<>();
    }

    public static final class Recipe {
        public static final Event<Consumer<RegisterRecipeEvent>> REGISTER = new Event<>();
        public static final Event<Consumer<RegisterAdvancementEvent>> RECIPE_ADVENCEMENTS = new Event.TransientEvent<>();
    }

    public static final class Entity {
        public static final Event<Consumer<Registrar<EntityType<?>>>> REGISTER = new Event<>();
        public static final Event<EntityJoinEvent> JOIN = new Event<>();
    }

    public static final Event<Consumer<Registrar<MenuType<?>>>> CONTAINER_REGISTRY = new Event<>();

    @FunctionalInterface
    public interface EntityJoinEvent {
        boolean onJoin(Level world, net.minecraft.world.entity.Entity entity);
    }

    @FunctionalInterface
    public interface BlockBrokenEvent {
        boolean onBroken(Level world, BlockPos pos, Player player);
    }

    /** Entry points for the platform code and mixins, which translate what the game does into the events above */
    public static final class Hooks {
        public static void subscribeInternal() {
            cam72cam.mod.world.World.registerEvents();
            cam72cam.mod.entity.EntityRegistry.registerEvents();
            cam72cam.mod.gui.GuiRegistry.registerEvents();
        }

        public static void registerContent() {
            Block.REGISTER.execute(x -> x.accept(Registrar.of(BuiltInRegistries.BLOCK)));
            Tile.REGISTER.execute(x -> x.accept(Registrar.of(BuiltInRegistries.BLOCK_ENTITY_TYPE)));
            Item.REGISTER.execute(x -> x.accept(Registrar.of(BuiltInRegistries.ITEM)));
            Entity.REGISTER.execute(x -> x.accept(Registrar.of(BuiltInRegistries.ENTITY_TYPE)));
            CONTAINER_REGISTRY.execute(x -> x.accept(Registrar.of(BuiltInRegistries.MENU)));
        }

        public static void worldLoad(Level level) {
            World.LOAD.execute(x -> x.accept(level));
        }

        public static void worldUnload(Level level) {
            World.UNLOAD.execute(x -> x.accept(level));
        }

        public static void worldSave(ServerLevel level) {
            World.SAVE.execute(x -> x.accept(level));
        }

        public static void worldTick(ServerLevel level) {
            World.TICK.execute(x -> x.accept(level));
        }

        public static void chunkLoad(ChunkAccess chunk) {
            World.LOAD_CHUNK.execute(x -> x.accept(chunk));
        }

        /** @return false if the entity must not be added to the world */
        public static boolean entityJoin(Level level, net.minecraft.world.entity.Entity entity) {
            return Entity.JOIN.executeCancellable(x -> x.onJoin(level, entity));
        }

        public static void entityChangedSection(net.minecraft.world.entity.Entity entity, long oldSection, long newSection) {
            if (entity instanceof ModdedEntity modded) {
                cam72cam.mod.world.World.get(modded.level()).tracker.move(modded, oldSection, newSection);
            }
        }

        /** @return false if the block must not be broken */
        public static boolean blockBreak(Level level, BlockPos pos, Player player) {
            return Block.BROKEN.executeCancellable(x -> x.onBroken(level, pos, player));
        }

        public static void blockTags(RegisterBlockTagEvent event) {
            Block.TAGS.execute(x -> x.accept(event));
        }

        public static void itemTags(RegisterItemTagEvent event) {
            Item.TAGS.execute(x -> x.accept(event));
        }

        public static void recipes(RegisterRecipeEvent event) {
            Recipe.REGISTER.execute(x -> x.accept(event));
        }

        public static void advancements(RegisterAdvancementEvent event) {
            Recipe.RECIPE_ADVENCEMENTS.execute(x -> x.accept(event));
        }
    }
}
