package cam72cam.mod.world;

import cam72cam.mod.platform.fluid.IFluidHandler;
import cam72cam.mod.platform.item.IItemHandlerModifiable;
import cam72cam.mod.platform.transfer.BlockStorages;
import net.minecraft.block.PlantBlock;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.block.BlockType;
import cam72cam.mod.block.IBlockTypeBlock;
import cam72cam.mod.block.tile.TileEntity;
import cam72cam.mod.entity.*;
import cam72cam.mod.entity.boundingbox.BoundingBox;
import cam72cam.mod.entity.boundingbox.DefaultBoundingBox;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.fluid.ITank;
import cam72cam.mod.item.IInventory;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.util.Facing;
import cam72cam.mod.serialization.TagCompound;
import net.minecraft.block.*;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.world.LightType;
import net.minecraft.world.chunk.Chunk;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Wraps both ClientWorld and ServerWorld */
public class World {

    /* Static access to loaded worlds */
    private static final Map<Integer, World> clientWorlds = new HashMap<>();
    private static final Map<Integer, World> serverWorlds = new HashMap<>();
    private static final Queue<Consumer<World>> onTicks = new ConcurrentLinkedDeque<>();

    /** Internal, do not use */
    public final net.minecraft.world.World internal;
    /** isClient == world.isRemote */
    public final boolean isClient;
    /** isServer != world.isRemote */
    public final boolean isServer;

    private final Map<Integer, Entity> entityByID = new HashMap<>();
    private final Map<UUID, Entity> entityByUUID = new HashMap<>();
    private final Map<Class<?>, List<Entity>> entitiesByClass = new HashMap<>();

    public final WorldEntityTracker tracker = new WorldEntityTracker();

    /* World Initialization */

    private World(net.minecraft.world.World world) {
        internal = world;
        isClient = world.isClient;
        isServer = !world.isClient;
    }

    /** Helper function to get a world map (client or server) */
    private static Map<Integer, World> getWorldMap(net.minecraft.world.World world) {
        return world.isClient ? clientWorlds : serverWorlds;
    }
    /** Helper function to get a world in it's respective map */
    private static World getWorld(net.minecraft.world.World world){
        return getWorldMap(world).get(world.dimension.getDimensionType().getId());
    }

    /** Load world hander, sets up maps and internal handlers */
    private static void loadWorld(net.minecraft.world.World world) {
        //HACK for fake world created by other mods
        if(world.isClient && world instanceof ClientWorld
                && (((ClientWorld) world).clientNetHandler == null
                || ((ClientWorld)world).clientNetHandler.getClass() != ClientPlayNetworkHandler.class)){
            return;
        }

        World existing = getWorld(world);
        if (existing == null || existing.internal != world) {
            World worldWrap = new World(world);
            getWorldMap(world).put(worldWrap.getId(), worldWrap);
            world.addListener(new WorldEventListener(worldWrap));
        }
    }

    /** Called from Event system, wires into common world events */
    public static void registerEvents() {
        CommonEvents.World.LOAD.subscribe(World::loadWorld);

        CommonEvents.World.UNLOAD.subscribe(world -> {
            // A late unload must not detach a replacement world with the same dimension ID.
            World current = getWorld(world);
            if (current != null && current.internal != world) return;
            World removed = getWorldMap(world).remove(world.dimension.getDimensionType().getId());
            if (removed != null) {
                removed.entityByID.clear();
                removed.entityByUUID.clear();
                removed.entitiesByClass.clear();
            }
        });

        CommonEvents.World.TICK.subscribe(world -> onTicks.forEach(fn -> fn.accept(get(world))));

        CommonEvents.World.TICK.subscribe(world -> get(world).checkLoadedEntities());
    }

    public static void registerClientEvnets() {
        ClientEvents.TICK.subscribe(() -> {
            if (MinecraftClient.isReady()) {
                MinecraftClient.getPlayer().getWorld().checkLoadedEntities();
            }
        });
    }

    private void checkLoadedEntities() {
        // Once a second scan entities that may have de-sync'd with the UMC world
        if (this.getTicks() % 20 == 0) {
            for (net.minecraft.entity.Entity entity : this.internal.loadedEntities) {
                if (!this.entityByID.containsKey(entity.getEntityId())) {
                    ModCore.debug("Adding entity that was not wrapped correctly %s - %s", entity.getUuid(), entity);
                    if (entity instanceof ServerPlayerEntity && !this.internal.playerEntities.contains(entity)) {
                        // if player is no longer online then remove player from loadedEntityList
                        this.internal.loadedEntities.remove(entity);
                        ModCore.warn("Removing entity with uuid %s from loadedEntityList", entity.getUuid());
                        return;
                    }
                    this.onEntityAdded(entity);
                }
            }
            for (int entityId : new ArrayList<>(this.entityByID.keySet())) {
                if (this.internal.getEntityById(entityId) == null) {
                    Entity entity = this.entityByID.get(entityId);
                    if (entity != null && !this.internal.loadedEntities.contains(entity.internal)) {
                        ModCore.warn("Dropping entity that was not removed correctly %s - %s", entity.getUUID(), entity);
                        this.onEntityRemoved(entity.internal);
                    }
                }
            }
        }
    }

    /** Turn a MC world into a UMC world */
    public static World get(net.minecraft.world.World world) {
        if (world == null) {
            return null;
        }
        if (getWorld(world) == null) {
            // WTF forge
            // I should NOT need to do this
            loadWorld(world);
        }

        return getWorld(world);
    }

    /** Based on dim/isRemote get the corresponding UMC world.  Not recommended for general use. */
    public static World get(int dimID, boolean isClient) {
        return (isClient ? clientWorlds : serverWorlds).get(dimID);
    }

    /** Add tick handler */
    public static void onTick(Consumer<World> fn) {
        onTicks.add(fn);
    }

    /** World's internal ID, Not recommended for general use. */
    public int getId() {
        return internal.dimension.getDimensionType().getId();
    }

    /** Namespaced dimension ID shared by both sides, not a unique ID for the save. */
    public String getStringId() {
        return dimensionId(getId());
    }

    static String dimensionId(int id) {
        // Forge dimension IDs need not match their type IDs; several worlds can share a type.
        switch (id) {
            case 0: return "minecraft:overworld";
            case -1: return "minecraft:the_nether";
            case 1: return "minecraft:the_end";
            default: return "umc:dim_" + id;
        }
    }

    /* Event Methods */

    /**
     * Handle tracking entities that have been added to the internal world.
     * Wiring from WorldEventListener
     */
    void onEntityAdded(net.minecraft.entity.Entity entityIn) {
        if (entityByID.containsKey(entityIn.getEntityId())) {
            // Dupe
            return;
        }

        Entity entity;
        if (entityIn instanceof ModdedEntity) {
            entity = ((ModdedEntity) entityIn).getSelf();
            tracker.join((ModdedEntity) entityIn);
        } else if (entityIn instanceof PlayerEntity) {
            entity = new Player((PlayerEntity) entityIn);
        } else if (entityIn instanceof MobEntity) {
            entity = new Living((MobEntity) entityIn);
        } else if (entityIn instanceof ItemEntity) {
            entity = new cam72cam.mod.entity.ItemEntity((ItemEntity) entityIn);
        } else {
            entity = new Entity(entityIn);
        }
        entitiesByClass.putIfAbsent(entity.getClass(), new ArrayList<>());
        entitiesByClass.get(entity.getClass()).add(entity);
        entityByID.put(entityIn.getEntityId(), entity);
        entityByUUID.put(entity.getUUID(), entity);
    }

    /**
     * Handle tracking entities that have been removed from the internal world.
     * Wiring from WorldEventListener
     */
    void onEntityRemoved(net.minecraft.entity.Entity entity) {
        if(entity == null) {
            ModCore.warn("Somehow removed a null entity?");
            return;
        }
        for (List<Entity> value : entitiesByClass.values()) {
            value.removeIf(inner -> inner.getUUID().equals(entity.getUuid()));
        }
        entityByID.remove(entity.getEntityId());
        entityByUUID.remove(entity.getUuid());
        if (entity instanceof ModdedEntity){
            tracker.leave((ModdedEntity) entity);
        }
    }

    /* Entity Methods */

    /** Find a UMC entity by MC entity */
    public Entity getEntity(net.minecraft.entity.Entity entity) {
        return getEntity(entity.getUuid(), Entity.class);
    }

    /** Find a UMC entity by MC ID and Entity class */
    public <T extends Entity> T getEntity(int id, Class<T> type) {
        Entity ent = entityByID.get(id);
        if (ent == null) {
            return null;
        }
        if (!type.isInstance(ent)) {
            ModCore.warn("When looking for entity %s by id %s, we instead got a %s", type, id, ent.getClass());
            return null;
        }
        return (T) ent;
    }

    /** Find UMC entity by MC Entity, assuming type */
    public <T extends Entity> T getEntity(UUID id, Class<T> type) {
        Entity ent = entityByUUID.get(id);
        if (ent == null) {
            return null;
        }
        if (!type.isInstance(ent)) {
            ModCore.warn("When looking for entity %s by id %s, we instead got a %s", type, id, ent.getClass());
            return null;
        }
        return (T) ent;
    }

    /** Find UMC entities by type */
    public <T extends Entity> List<T> getEntities(Class<T> type) {
        return getEntities((T val) -> true, type);
    }

    /** Find UMC Entities which match the filter and are of the given type */
    public <T extends Entity> List<T> getEntities(Predicate<T> filter, Class<T> type) {
        List<T> list = new ArrayList<>();
        for (Class<?> key : entitiesByClass.keySet()) {
            if (type.isAssignableFrom(key)) {
                for (Entity entity : entitiesByClass.get(key)) {
                    T as = entity.as(type);
                    if (as != null) {
                        if (filter.test(as)) {
                            list.add(as);
                        }
                    }
                }
            }
        }
        return list;
    }

    /**
     * Find UMC Entities which within the BB and are of the given type
     * <p>
     * More performant when region is known
     * */
    public <T extends Entity> List<T> getEntitiesWithinBB(IBoundingBox bb, Class<T> type) {
        return getEntitiesWithinBB(bb, (T val) -> true, type);
    }

    /**
     * Find UMC Entities which within the BB, match the filter and are of the given type
     * <p>
     * More performant when region is known
     * */
    public <T extends Entity> List<T> getEntitiesWithinBB(IBoundingBox bb , Predicate<T> filter, Class<T> type) {
        List<net.minecraft.entity.Entity> entitiesWithinAABB = internal.getEntitiesInBox(net.minecraft.entity.Entity.class,
                                    bb instanceof DefaultBoundingBox
                                    ? ((DefaultBoundingBox)bb).internal
                                    : new Box(bb.min().x, bb.min().y, bb.min().z, bb.max().x, bb.max().y, bb.max().z));

        return entitiesWithinAABB.stream()
                                 .map(this::getEntity)
                                 .filter(type::isInstance)
                                 .map(type::cast)
                                 .filter(filter)
                                 .collect(Collectors.toList());
    }

    /** Add a constructed entity to the world */
    public boolean spawnEntity(Entity ent) {
        return internal.spawnEntity(ent.internal);
    }

    /** Kill an entity */
    public void removeEntity(Entity entity) {
        internal.removeEntity(entity.internal);
    }

    /** Force a chunk for up to 5s */
    public void keepLoaded(Vec3i pos) {
        ChunkManager.flagEntityPos(this, pos);
    }

    /** Force load a chunk */
    public void forceLoadChunkAt(Vec3i pos) {
        if (this.isServer) {
            internal.getChunk(pos.x >> 4, pos.z >> 4);
        }
    }

    /** Internal, do not use */
    public <T extends net.minecraft.block.entity.BlockEntity> T getTileEntity(Vec3i pos, Class<T> cls) {
        return getTileEntity(pos, cls, true);
    }

    /** Internal, do not use */
    public <T extends net.minecraft.block.entity.BlockEntity> T getTileEntity(Vec3i pos, Class<T> cls, boolean create) {
        net.minecraft.block.entity.BlockEntity ent = internal.getChunk(pos.internal()).getBlockEntity(pos.internal(), create ? Chunk.Status.IMMEDIATE : Chunk.Status.CHECK);
        if (cls.isInstance(ent)) {
            return (T) ent;
        }
        return null;
    }

    /** Get all block entities of the given type */
    public <T extends BlockEntity> List<T> getBlockEntities(Class<T> cls) {
        return internal.blockEntities.stream()
                .filter(x -> x instanceof TileEntity && ((TileEntity) x).isLoaded() && cls.isInstance(((TileEntity) x).instance()))
                .map(x -> (T) ((TileEntity) x).instance())
                .collect(Collectors.toList());
    }

    /** Get a block entity at the position, assuming type */
    public <T extends BlockEntity> T getBlockEntity(Vec3i pos, Class<T> cls) {
        TileEntity te = getTileEntity(pos, TileEntity.class);
        if (te == null) {
            return null;
        }
        BlockEntity instance = te.instance();
        if (cls.isInstance(instance)) {
            return (T) instance;
        }
        return null;
    }

    /** Does this block have a block entity of the given type? */
    public <T extends BlockEntity> boolean hasBlockEntity(Vec3i pos, Class<T> cls) {
        TileEntity te = getTileEntity(pos, TileEntity.class);
        if (te == null) {
            return false;
        }
        return cls.isInstance(te.instance());
    }

    /**
     * Turn the given data back into a block
     *
     * @see BlockEntity#getData
     */
    public BlockEntity reconstituteBlockEntity(TagCompound data) {
        TileEntity te = (TileEntity) TileEntity.create(internal, data.internal);
        if (te == null) {
            ModCore.warn("BAD TE DATA " + data);
            return null;
        }
        if (te.instance() == null) {
            ModCore.warn("Loaded " + te.isLoaded() + " " + data);
        }
        return te.instance();
    }

    /** Set the block entity at pos to given entity */
    public void setBlockEntity(Vec3i pos, BlockEntity entity) {
        internal.setBlockEntity(pos.internal(), entity != null ? entity.internal : null);
        if (entity != null) {
            entity.markDirty();
        }
    }

    /** World time in ticks (Day/Night cycle time)*/
    public long getTime() {
        return internal.getTimeOfDay();
    }

    /** Time since world was originally created (updated when loaded) */
    public long getTicks() {
        return internal.getLastUpdateTime();
    }

    /** Ticks per second (with up to N samples) */
    public double getTPS(int sampleSize) {
        if (internal.getServer() == null) {
            return 20;
        }

        long[] ttl = internal.getServer().lastTickLengths;

        sampleSize = Math.min(sampleSize, ttl.length);
        double ttus = 0;
        // A ring buffer, the last finished tick is the one before the current
        int last = internal.getServer().getTicks() - 1;
        for (int i = 0; i < sampleSize; i++) {
            ttus += ttl[Math.floorMod(last - i, ttl.length)] / (double) sampleSize;
        }

        if (ttus == 0) {
            ttus = 0.01;
        }

        double ttms = ttus * 1.0E-6D;
        return Math.min(1000.0 / ttms, 20);
    }

    /** Height of the ground for precipitation purposes at the given block */
    public Vec3i getPrecipitationHeight(Vec3i pos) {
        return new Vec3i(internal.method_8562(pos.internal()));
    }

    /** Set the given pos to air */
    public void setToAir(Vec3i pos) {
        internal.setAir(pos.internal());
    }

    /** If the block at pos is air */
    public boolean isAir(Vec3i ph) {
        return internal.isAir(ph.internal());
    }

    /** Set the snow level to the given depth (1-8) */
    public void setSnowLevel(Vec3i ph, int snowDown) {
        snowDown = Math.max(1, Math.min(8, snowDown));
        if (snowDown == 8) {
            internal.setBlockState(ph.internal(), Blocks.SNOW.getDefaultState());
        } else {
            internal.setBlockState(ph.internal(), Blocks.SNOW_LAYER.getDefaultState().with(SnowLayerBlock.LAYERS, snowDown));
        }
    }

    /** Get the snow level (1-8) */
    public int getSnowLevel(Vec3i ph) {
        BlockState state = internal.getBlockState(ph.internal());
        if (state.getBlock() == Blocks.SNOW_LAYER) {
            return state.get(SnowLayerBlock.LAYERS);
        }
        if (state.getBlock() == Blocks.SNOW) {
            return 8;
        }
        return 0;
    }

    /** If this block is snow or snow layers */
    public boolean isSnow(Vec3i ph) {
        Block block = internal.getBlockState(ph.internal()).getBlock();
        return block == Blocks.SNOW || block == Blocks.SNOW_LAYER;
    }

    /** If it is snowing or raining */
    public boolean isPrecipitating() {
        return internal.isRaining();
    }

    /** If it is is raining */
    public boolean isRaining(Vec3i position) {
        return isPrecipitating() && internal.getBiome(position.internal()).method_3830();
    }

    /** If it is snowing */
    public boolean isSnowing(Vec3i position) {
        return isPrecipitating() && internal.getBiome(position.internal()).isMutatedBiome();
    }

    /** Temp in celsius */
    public float getTemperature(Vec3i pos) {
        float mctemp = internal.getBiome(pos.internal()).getTemperature(pos.internal());
        //https://www.reddit.com/r/Minecraft/comments/3eh7yu/the_rl_temperature_of_minecraft_biomes_revealed/ctex050/
        return (13.6484805403f * mctemp) + 7.0879687222f;
    }

    /** Drop a stack on the ground at pos */
    public cam72cam.mod.entity.ItemEntity dropItem(ItemStack stack, Vec3i pos) {
        return dropItem(stack, new Vec3d(pos), Vec3d.ZERO);
    }

    /** Drop a stack on the ground at pos */
    public cam72cam.mod.entity.ItemEntity dropItem(ItemStack stack, Vec3d pos) {
        return dropItem(stack, pos, Vec3d.ZERO);
    }

    /** Drop a stack on the ground at pos with velocity.
     * <p>
     * Note that if system property <code>forge.debugBlockSnapshot</code> is true and forge is capturing block snapshot, item entity will not be spawned and this method will return null!
     */
    public cam72cam.mod.entity.ItemEntity dropItem(ItemStack stack, Vec3d pos, Vec3d velocity) {
        ItemEntity entity = new ItemEntity(internal, pos.x, pos.y, pos.z, stack.internal);
        entity.addVelocity(velocity.x, velocity.y, velocity.z);
        entity.velocityModified = true;
        internal.spawnEntity(entity);
        return getEntity(entity.getUuid(), cam72cam.mod.entity.ItemEntity.class);
    }

    /** Check if the block is currently in a loaded chunk */
    public boolean isBlockLoaded(Vec3i parent) {
        return internal.blockExists(parent.internal());
    }

    /** Check if block at pos collides with a BB */
    public boolean doesBlockCollideWith(Vec3i bp, IBoundingBox bb) {
        Box cbb = internal.getBlockState(bp.internal()).method_11726(internal, bp.internal());
        if (cbb == null) {
           return false;
        }
        return bb.intersects(IBoundingBox.from(cbb.offset(bp.internal())));
    }

    public List<Vec3i> blocksInBounds(IBoundingBox bb) {
        return internal.doesBoxCollide(null, BoundingBox.from(bb)).stream()
                .map(blockBox -> new Vec3i(blockBox.minX, blockBox.minY, blockBox.minZ))
                .collect(Collectors.toList());
    }

    /** Break block (with in-world drops) */
    public void breakBlock(Vec3i pos) {
        this.breakBlock(pos, true);
    }

    /** Break block with sound effecnts, particles and optional drops */
    public void breakBlock(Vec3i pos, boolean drop) {
        internal.removeBlock(pos.internal(), drop);
    }

    /** If block is the given type */
    public boolean isBlock(Vec3i pos, BlockType block) {
        return internal.getBlockState(pos.internal()).getBlock() == block.internal;
    }

    /** Set block to a given block type */
    public void setBlock(Vec3i pos, BlockType block) {
        internal.setBlockState(pos.internal(), block.internal.getDefaultState());
    }

    /** Set a block to given stack (best guestimate) */
    public void setBlock(Vec3i pos, ItemStack stack) {
        BlockState state = Block.getBlockFromItem(stack.internal.getItem()).stateFromData(stack.internal.getData());
        internal.setBlockState(pos.internal(), state);
    }

    /** Is the top of the block solid?  Based on some AABB nonsense */
    public boolean isTopSolid(Vec3i pos) {
        return internal.getBlockState(pos.internal()).method_11739();
    }

    /** How hard is the block? */
    public float getBlockHardness(Vec3i pos) {
        return internal.getBlockState(pos.internal()).getHardness(internal, pos.internal());
    }

    /** Get max redstone power surrounding this block */
    public int getRedstone(Vec3i pos) {
        int power = 0;
        for (Facing facing : Facing.values()) {
            power = Math.max(power, internal.getEmittedRedstonePower(pos.offset(facing).internal(), facing.internal));
        }
        return power;
    }

    /** If the sky is visible at this position */
    public boolean canSeeSky(Vec3i position) {
        return internal.hasDirectSunlight(position.internal());
    }

    /**
     * Some generic rules for if a block is replaceable
     *
     * This mainly relies on Block.isReplaceable, but not all mod authors hook into it correctly.
     */
    public boolean isReplaceable(Vec3i pos) {
        if (isAir(pos)) {
            return true;
        }

        Block block = internal.getBlockState(pos.internal()).getBlock();

        if (block.method_8638(internal, pos.internal())) {
            return true;
        }
        if (block instanceof Growable && !(block instanceof GrassBlock)) {
            return true;
        }
        if (block instanceof PlantBlock) {
            return true;
        }
        if (block instanceof AbstractFluidBlock) {
            return true;
        }
        if (block instanceof SnowLayerBlock) {
            return true;
        }
        if (block instanceof LeavesBlock) {
            return true;
        }
        return false;
    }

    /* Storages */

    /** Get the inventory at this block (accessed from any side) */
    public IInventory getInventory(Vec3i offset) {
        for (Facing value : Facing.values()) {
            IInventory inv = getInventory(offset, value);
            if (inv != null) {
                return inv;
            }
        }
        return getInventory(offset, null);
    }

    /** Get the inventory at this block (accessed from given side) */
    public IInventory getInventory(Vec3i offset, Facing dir) {
        IItemHandlerModifiable inv = BlockStorages.findItems(internal, offset.internal(), dir != null ? dir.internal : null);
        return inv != null ? IInventory.from(inv) : null;
    }

    /** Get the tank at this block (accessed from any side) */
    public List<ITank> getTank(Vec3i offset) {
        for (Facing value : Facing.values()) {
            List<ITank> tank = getTank(offset, value);
            if (tank != null) {
                return tank;
            }
        }
        return getTank(offset, null);
    }

    /** Get the tank at this block (accessed from given side) */
    public List<ITank> getTank(Vec3i offset, Facing dir) {
        IFluidHandler tank = BlockStorages.findFluids(internal, offset.internal(), dir != null ? dir.internal : null);
        return tank != null ? ITank.getTank(tank) : null;
    }

    /** Get stack equiv of block at pos (Unreliable!) */
    public ItemStack getItemStack(Vec3i pos) {
        BlockState state = internal.getBlockState(pos.internal());
        try {
            return new ItemStack(state.getBlock().getItemStack(internal, pos.internal(), state));
        } catch (Exception ex) {
            return new ItemStack(new net.minecraft.item.ItemStack(state.getBlock(), 1, state.getBlock().getMeta(state)));
        }
    }

    /** Get dropped items within the given area */
    public List<ItemStack> getDroppedItems(IBoundingBox bb) {
        List<ItemEntity> items = internal.getEntitiesInBox(ItemEntity.class, BoundingBox.from(bb));
        return items.stream().map((ItemEntity::getItemStack)).map(ItemStack::new).collect(Collectors.toList());
    }

    /** Get a BlockInfo that can be used to overwrite a block in the future.  Does not currently include TE data */
    public BlockInfo getBlock(Vec3i pos) {
        return new BlockInfo(internal.getBlockState(pos.internal()));
    }

    /** Overwrite the block at pos from the given info */
    public void setBlock(Vec3i pos, BlockInfo info) {
        internal.removeBlockEntity(pos.internal());
        internal.setBlockState(pos.internal(), info.internal);
    }

    /** Opt in collision overriding */
    public boolean canEntityCollideWith(Vec3i bp, Entity entity) {
        BlockState state = internal.getBlockState(bp.internal());
        Block block = state.getBlock();

        if (block instanceof IConditionalCollision && ((IConditionalCollision) block).canCollide(internal, bp.internal(), state, entity.internal))
            return true;

        if (block instanceof IBlockTypeBlock) {
            BlockType type = ((IBlockTypeBlock) block).getType();
            if (type instanceof IBlockEntityCollision) {
                return ((IBlockEntityCollision) type).canCollide(this, bp, entity);
            }
        }
        return false;
    }

    /** Spawn a particle */
    public void createParticle(ParticleType type, Vec3d position, Vec3d velocity) {
        internal.addParticle(type.internal, position.x, position.y, position.z, velocity.x, velocity.y, velocity.z);
    }

    /**
     *
     * Updates the blocks around the position.
     * Value updateObservers will be ignored in some MC versions.
     *
     * @param pos
     * @param blockType
     * @param updateObservers
     */
    public void notifyNeighborsOfStateChange(Vec3i pos, BlockType blockType, boolean updateObservers){
        this.internal.method_13692(pos.internal(), blockType.internal, updateObservers);
    }

    public enum ParticleType {
        SMOKE(net.minecraft.client.particle.ParticleType.SMOKE),
        // Incomplete
        ;

        private final net.minecraft.client.particle.ParticleType internal;

        ParticleType(net.minecraft.client.particle.ParticleType internal) {
            this.internal = internal;
        }
    }

    public float getBlockLightLevel(Vec3i pos) {
        return internal.getLightAtPos(LightType.BLOCK, pos.internal()) / 15f;
    }

    public float getSkyLightLevel(Vec3i pos) {
        return internal.getLightAtPos(LightType.SKY, pos.internal()) / 15f;
    }
}
