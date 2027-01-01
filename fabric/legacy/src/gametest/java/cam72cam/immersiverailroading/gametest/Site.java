package cam72cam.immersiverailroading.gametest;

import cam72cam.immersiverailroading.IRItems;
import cam72cam.immersiverailroading.entity.EntityRollingStock;
import cam72cam.immersiverailroading.items.nbt.RailSettings;
import cam72cam.immersiverailroading.registry.DefinitionManager;
import cam72cam.immersiverailroading.registry.EntityRollingStockDefinition;
import cam72cam.immersiverailroading.tile.TileRailBase;
import cam72cam.immersiverailroading.library.TrackDirection;
import cam72cam.immersiverailroading.track.BuilderBase;
import cam72cam.immersiverailroading.track.TrackBase;
import cam72cam.immersiverailroading.util.PlacementInfo;
import cam72cam.immersiverailroading.util.RailInfo;
import cam72cam.mod.item.CustomItem;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import cam72cam.immersiverailroading.gametest.framework.GameTestAssertException;
import cam72cam.immersiverailroading.gametest.framework.GameTestHelper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.ActionResult;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** Its own piece of land far away from all the other tests, with a player that uses items like a real one */
class Site {
    /** Height of the grass in flat worlds */
    static final int GRASS = 3;

    private static final AtomicInteger COUNT = new AtomicInteger();
    static final float EAST = -90;

    final ServerWorld level;
    final World world;
    final ServerPlayerEntity player;
    /** Top layer of the ground */
    final BlockPos ground;

    Site(GameTestHelper helper, int length, int width) {
        this(helper.getLevel(), new BlockPos(0, GRASS, 2000 + 500 * COUNT.getAndIncrement()), mockPlayer(helper.getLevel()));
        // Nothing is ticked otherwise, as there is no real player
        for (int x = (ground.getX() - 10) >> 4; x <= (ground.getX() + length) >> 4; x++) {
            for (int z = (ground.getZ() - width) >> 4; z <= (ground.getZ() + width) >> 4; z++) {
                forced(level).add(new Vec3i(x << 4, 0, z << 4));
            }
        }
        keepLoaded(level);
        for (int x = -10; x <= length; x++) {
            for (int z = -width; z <= width; z++) {
                level.setBlockState(ground.add(x, 0, z), Blocks.STONE.getDefaultState(), 2);
            }
        }
        move(0, 0);
    }

    static {
        net.legacyfabric.fabric.api.event.lifecycle.v1.ServerTickEvents.START_WORLD_TICK.register(Site::keepLoaded);
    }

    private static final java.util.Map<ServerWorld, java.util.Set<Vec3i>> FORCED = new java.util.WeakHashMap<>();

    private static java.util.Set<Vec3i> forced(ServerWorld level) {
        return FORCED.computeIfAbsent(level, key -> new java.util.LinkedHashSet<>());
    }

    /** There are no forced chunks in this version, so use those that the mod keeps for its trains */
    static void keepLoaded(ServerWorld level) {
        World world = World.get(level);
        forced(level).forEach(world::keepLoaded);
    }

    static boolean forceLoaded(ServerWorld level, int x) {
        boolean added = forced(level).add(new Vec3i(x, 0, 0));
        keepLoaded(level);
        return added;
    }

    /** Time of the day, 6000 is noon */
    static void setTime(ServerWorld level, int ticks) {
        level.setTimeOfDay(ticks);
    }

    /** GameTestHelper has this since 1.20 */
    private static ServerPlayerEntity mockPlayer(ServerWorld level) {
        ServerPlayerEntity player = new ServerPlayerEntity(level.getServer(), level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-mock-player"), new net.minecraft.server.network.ServerPlayerInteractionManager(level)) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return true;
            }
        };
        level.getServer().getPlayerManager().method_12827(new net.minecraft.network.ClientConnection(net.minecraft.network.NetworkSide.SERVERBOUND), player);
        return player;
    }

    Site(ServerWorld level, BlockPos ground, ServerPlayerEntity player) {
        this.level = level;
        this.world = World.get(level);
        this.ground = ground;
        this.player = player;
    }

    static GameTestAssertException failure(String message) {
        return new GameTestAssertException(message);
    }

    static void check(boolean condition, String message) {
        if (!condition) {
            throw failure(message);
        }
    }

    /** The game ends normally even after failed steps, but whoever has started it has to notice them */
    static void failProcessAtExit(int failures) {
        if (failures > 0) {
            Runtime.getRuntime().addShutdownHook(new Thread(() -> Runtime.getRuntime().halt(1)));
        }
    }

    void move(int x, int z) {
        player.refreshPositionAndAngles(ground.getX() + x + 0.5, ground.getY() + 3, ground.getZ() + z + 0.5, EAST, 0);
        player.setHeadYaw(EAST);
    }

    /** Same as what the server does after a right click */
    ActionResult use(ItemStack stack, BlockPos pos) {
        player.equipStack(Hand.MAIN_HAND, stack.internal);
        return player.interactionManager.method_12792(player, level, player.getStackInHand(Hand.MAIN_HAND), Hand.MAIN_HAND, pos, Direction.UP, 0.5f, 1, 0.5f);
    }

    /** Uses a blueprint, the track starts above this position of the ground and leads to the east */
    void track(int x, int z, Consumer<RailSettings.Mutable> settings) {
        ItemStack blueprint = new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1);
        RailSettings.from(blueprint).with(settings).write(blueprint);
        move(x, z);
        ActionResult result = use(blueprint, ground.add(x, 0, z));
        check(result == net.minecraft.util.ActionResult.SUCCESS, "Blueprint: " + result);
        if (rail(x, 1, z) == null) {
            // Tell why
            PlacementInfo placement = new PlacementInfo(new Vec3d(0.5, 0, 0.5), TrackDirection.NONE, EAST, null);
            BuilderBase builder = new RailInfo(blueprint, placement, null).getBuilder(world, new Vec3i(ground.add(x, 1, z)));
            for (TrackBase track : builder.getTracksForRender()) {
                if (!track.canPlaceTrack()) {
                    throw failure("Can not place track at " + track.getPos() + ", solid ground: " + track.isDownSolid(true)
                            + ", there is " + level.getBlockState(track.getPos().internal()) + " above " + level.getBlockState(track.getPos().down().internal()) + ", bed: " + track.getBedFillPos());
                }
            }
        }
    }

    TileRailBase rail(int x, int y, int z) {
        return world.getBlockEntity(new Vec3i(ground.add(x, y, z)), TileRailBase.class);
    }

    int countRails(int x1, int x2, int z1, int z2) {
        int count = 0;
        for (int x = x1; x <= x2; x++) {
            for (int z = z1; z <= z2; z++) {
                for (int y = 0; y < 5; y++) {
                    if (rail(x, y, z) != null) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    static EntityRollingStockDefinition definition(String id) {
        EntityRollingStockDefinition definition = DefinitionManager.getDefinition(id);
        if (definition == null) {
            throw new IllegalArgumentException("No such stock: " + id);
        }
        return definition;
    }

    /** Uses the item of the stock on the track */
    <T extends EntityRollingStock> T stock(CustomItem item, String id, Class<T> type, int x, int z) {
        EntityRollingStockDefinition definition = definition(id);
        ItemStack stack = new ItemStack(item, 1);
        TagCompound tag = stack.getTagCompound();
        tag.setString("defID", definition.defID);
        stack.setTagCompound(tag);

        List<T> before = world.getEntities(type);
        move(x, z);
        BlockPos pos = ground.add(x, 1, z);
        ActionResult result = use(stack, pos);
        check(result == net.minecraft.util.ActionResult.SUCCESS, "Stock item: " + result);
        for (T stock : world.getEntities(type)) {
            if (!before.contains(stock)) {
                return stock;
            }
        }
        throw failure("No new " + id);
    }
}
