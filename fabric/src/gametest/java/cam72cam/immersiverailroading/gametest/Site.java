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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/** Its own piece of land far away from all the other tests, with a player that uses items like a real one */
class Site {
    /** Height of the grass in flat worlds */
    static final int GRASS = /*? if >=1.18 {*/-61/*?} else {*//*3*//*?}*/;

    private static final AtomicInteger COUNT = new AtomicInteger();
    static final float EAST = -90;

    final ServerLevel level;
    final World world;
    final ServerPlayer player;
    /** Top layer of the ground */
    final BlockPos ground;

    Site(GameTestHelper helper, int length, int width) {
        this(helper.getLevel(), new BlockPos(0, 100, 2000 + 500 * COUNT.getAndIncrement()), /*? if >=1.20 {*/helper.makeMockServerPlayerInLevel()/*?} else {*//*mockPlayer(helper.getLevel())*//*?}*/);
        // Nothing is ticked otherwise, as there is no real player
        for (int x = (ground.getX() - 10) >> 4; x <= (ground.getX() + length) >> 4; x++) {
            for (int z = (ground.getZ() - width) >> 4; z <= (ground.getZ() + width) >> 4; z++) {
                level.setChunkForced(x, z, true);
            }
        }
        for (int x = -10; x <= length; x++) {
            for (int z = -width; z <= width; z++) {
                level.setBlock(ground.offset(x, 0, z), Blocks.STONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        move(0, 0);
    }

    /** Time of the day, 6000 is noon */
    static void setTime(ServerLevel level, int ticks) {
        //? if >=26.1 {
        /*level.clockManager().setTotalTicks(level.registryAccess().getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD), ticks);
        *///?} else
        level.setDayTime(ticks);
    }

    //? if <1.20 {
    /*/^* GameTestHelper has this since 1.20 ^/
    private static ServerPlayer mockPlayer(ServerLevel level) {
        ServerPlayer player = new ServerPlayer(level.getServer(), level, new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "test-mock-player")/^? if <1.17 {^//^, new net.minecraft.server.level.ServerPlayerGameMode(level)^//^?}^/) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return true;
            }
        };
        giveProfileCache(level.getServer());
        level.getServer().getPlayerList().placeNewPlayer(new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), player);
        return player;
    }

    /^* The test server has no profile cache, but players cannot join without one in these versions ^/
    private static void giveProfileCache(net.minecraft.server.MinecraftServer server) {
        if (server.getProfileCache() != null) {
            return;
        }
        try {
            for (java.lang.reflect.Field field : net.minecraft.server.MinecraftServer.class.getDeclaredFields()) {
                //? if >=1.19 {
                if (field.getType() == net.minecraft.server.Services.class) {
                    field.setAccessible(true);
                    net.minecraft.server.Services old = (net.minecraft.server.Services) field.get(server);
                    java.io.File file = java.io.File.createTempFile("profiles", ".json");
                    file.deleteOnExit();
                    field.set(server, new net.minecraft.server.Services(old.sessionService(), old.serviceSignatureValidator(), old.profileRepository(),
                            new net.minecraft.server.players.GameProfileCache(old.profileRepository(), file)));
                }
                //?} else {
                /^if (field.getType() == net.minecraft.server.players.GameProfileCache.class) {
                    field.setAccessible(true);
                    java.io.File file = java.io.File.createTempFile("profiles", ".json");
                    file.deleteOnExit();
                    field.set(server, new net.minecraft.server.players.GameProfileCache(server.getProfileRepository(), file));
                }
                ^///?}
            }
        } catch (ReflectiveOperationException | java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }
    *///?}

    Site(ServerLevel level, BlockPos ground, ServerPlayer player) {
        this.level = level;
        this.world = World.get(level);
        this.ground = ground;
        this.player = player;
    }

    static GameTestAssertException failure(String message) {
        return new GameTestAssertException(/*? if >=1.21.11 {*//*net.minecraft.network.chat.Component.literal(message), 0*//*?} else {*/message/*?}*/);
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
        player./*? if >=1.21.11 {*//*snapTo*//*?} else {*/moveTo/*?}*/(ground.getX() + x + 0.5, ground.getY() + 3, ground.getZ() + z + 0.5, EAST, 0);
        player.setYHeadRot(EAST);
    }

    /** Same as what the server does after a right click */
    InteractionResult use(ItemStack stack, BlockPos pos) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack.internal());
        BlockHitResult hit = new BlockHitResult(new Vec3(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5), Direction.UP, pos, false);
        return player.gameMode.useItemOn(player, level, player.getItemInHand(InteractionHand.MAIN_HAND), InteractionHand.MAIN_HAND, hit);
    }

    /** Uses a blueprint, the track starts above this position of the ground and leads to the east */
    void track(int x, int z, Consumer<RailSettings.Mutable> settings) {
        ItemStack blueprint = new ItemStack(IRItems.ITEM_TRACK_BLUEPRINT, 1);
        RailSettings.from(blueprint).with(settings).write(blueprint);
        move(x, z);
        InteractionResult result = use(blueprint, ground.offset(x, 0, z));
        check(result.consumesAction(), "Blueprint: " + result);
        if (rail(x, 1, z) == null) {
            // Tell why
            PlacementInfo placement = new PlacementInfo(new Vec3d(0.5, 0, 0.5), TrackDirection.NONE, EAST, null);
            BuilderBase builder = new RailInfo(blueprint, placement, null).getBuilder(world, new Vec3i(ground.offset(x, 1, z)));
            for (TrackBase track : builder.getTracksForRender()) {
                if (!track.canPlaceTrack()) {
                    throw failure("Can not place track at " + track.getPos() + ", solid ground: " + track.isDownSolid(true)
                            + ", there is " + level.getBlockState(track.getPos().internal()) + " above " + level.getBlockState(track.getPos().down().internal()) + ", bed: " + track.getBedFillPos());
                }
            }
        }
    }

    TileRailBase rail(int x, int y, int z) {
        return world.getBlockEntity(new Vec3i(ground.offset(x, y, z)), TileRailBase.class);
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
        BlockPos pos = ground.offset(x, 1, z);
        InteractionResult result = use(stack, pos);
        check(result.consumesAction(), "Stock item: " + result);
        for (T stock : world.getEntities(type)) {
            if (!before.contains(stock)) {
                return stock;
            }
        }
        throw failure("No new " + id);
    }
}
