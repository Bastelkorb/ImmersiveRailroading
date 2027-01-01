package cam72cam.mod.block;

import cam72cam.mod.entity.Player;
import cam72cam.mod.entity.boundingbox.BoundingBox;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.util.Facing;
import cam72cam.mod.util.SingleCache;
import cam72cam.mod.world.World;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderLayer;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockView;
import net.legacyfabric.fabric.api.registry.v2.RegistryHelper;
import net.legacyfabric.fabric.api.registry.v2.RegistryIds;

/** A standard block with no attached entity */
public abstract class BlockType {
    /*
    Hook into the Block Broken event (not specific per block)
     */
    static {
        CommonEvents.Block.BROKEN.subscribe((world, pos, player) -> {
            net.minecraft.block.Block block = world.getBlockState(pos).getBlock();
            if (block instanceof BlockInternal) {
                return ((BlockInternal) block).tryBreak(world, pos, player);
            }
            return true;
        });
    }

    /** Wraps the minecraft construct, do not use directly. */
    public final net.minecraft.block.Block internal;

    /** Mod/name of the block */
    public final Identifier id;

    /**
     * Construct a new BlockType (backed by a std minecraft block)<br>
     * <br>
     * Should be called during ModEvent.CONSTRUCT
     */
    public BlockType(String modID, String name) {
        this.id = new Identifier(modID, name);
        internal = getBlock();
        CommonEvents.Block.REGISTER.subscribe(() -> {
            RegistryHelper.register(RegistryIds.BLOCKS, new net.legacyfabric.fabric.api.util.Identifier(id.toString()), internal);
            // Registering sets a key with a dot
            internal.setTranslationKey(id.toString());
        });
    }

    /** Override to provide a custom Minecraft Block implementation (ex: support tile entities) */
    protected BlockInternal getBlock() {
        return new BlockInternal();
    }

    /** @return false if the in-progress break should be cancelled */
    public abstract boolean tryBreak(World world, Vec3i pos, Player player);

    /*
    Properties
     */

    public Material getMaterial() {
        return Material.METAL;
    }
    public float getHardness() {
        return 1.0f;
    }
    public float getExplosionResistance() {
        return getHardness() * 5;
    }

    /** @return if fencing / glass should connect to it */
    public boolean isConnectable() {
        return true;
    }
    /** @return true if redstone functions below should be wired in */
    public boolean isRedstoneProvider() {
        return false;
    }


    /*
    Public functionality
     */

    /** Called when the block is broken */
    public abstract void onBreak(World world, Vec3i pos);

    /**
     * Called when a player right-clicks a block.
     * @return true if this accepts the click (stop processing it after this call)
     */
    public abstract boolean onClick(World world, Vec3i pos, Player player, Player.Hand hand, Facing facing, Vec3d hit);

    /**
     * Called when a player performs the pick operation on this block.
     * @return An ItemStack representing this block.  Must NOT be null, return ItemStack.EMPTY instead.
     */
    public abstract ItemStack onPick(World world, Vec3i pos);

    /**
     * Called when a neighboring block has changed state
     */
    public abstract void onNeighborChange(World world, Vec3i pos, Vec3i neighbor);

    /**
     * Shape of the block.
     */
    protected static final IBoundingBox defaultBox = IBoundingBox.from(new Box(0, 0, 0, 1, 1, 1));
    public IBoundingBox getBoundingBox(World world, Vec3i pos) {
        return defaultBox;
    }

    /**
     * Only applicable if isRedstoneProvider returns true
     * @return strong redstone power
     */
    public int getStrongPower(World world, Vec3i vec3i, Facing from) {
        return 0;
    }

    /**
     * Only applicable if isRedstoneProvider returns true
     * @return strong redstone power
     */
    public int getWeakPower(World world, Vec3i vec3i, Facing from) {
        return 0;
    }

    /**
     * BlockInternal is an internal class that should only be extended when you need to implement
     * an interface.
     */
    public class BlockInternal extends net.minecraft.block.Block implements IBlockTypeBlock {
        public BlockType getType() {
            return BlockType.this;
        }

        public BlockInternal() {
            super(BlockType.this.getMaterial().internal);
            BlockType type = BlockType.this;
            setStrength(type.getHardness());
            setBlockSoundGroup(type.getMaterial().soundType);
        }

        /** Called server side at the end of the block break call chain as cleanup */
        @Override
        public final void onBreaking(net.minecraft.world.World world, BlockPos pos, BlockState state) {
            BlockType.this.onBreak(World.get(world), new Vec3i(pos));
            super.onBreaking(world, pos, state);
            removeBlockEntity(world, pos);
        }

        protected void removeBlockEntity(net.minecraft.world.World world, BlockPos pos) {
        }

        /** Called both client and server side when a player right clicks on a block.  Can cancel the event by returning true (handled) */
        @Override
        public final boolean use(net.minecraft.world.World world, BlockPos pos, BlockState state, PlayerEntity player, Hand hand, Direction facing, float hitX, float hitY, float hitZ) {
            return BlockType.this.onClick(World.get(world), new Vec3i(pos), new Player(player), Player.Hand.from(hand), Facing.from(facing), new Vec3d(hitX, hitY, hitZ));
        }

        @Override
        public final net.minecraft.item.ItemStack getItemStack(net.minecraft.world.World world, BlockPos pos, BlockState state) {
            return BlockType.this.onPick(World.get(world), new Vec3i(pos)).internal;
        }

        @Override
        public void neighborUpdate(BlockState state, net.minecraft.world.World worldIn, BlockPos pos, net.minecraft.block.Block blockIn, BlockPos fromPos) {
            this.onNeighborChange(worldIn, pos, fromPos);
        }

        private void onNeighborChange(BlockView world, BlockPos pos, BlockPos neighbor) {
            BlockType.this.onNeighborChange(World.get((net.minecraft.world.World) world), new Vec3i(pos), new Vec3i(neighbor));
        }

        /*
        Overrides
         */
        @Override
        public final float getBlastResistance(Entity exploder) {
            return BlockType.this.getExplosionResistance();
        }


        @Override
        public final BlockRenderType getRenderType(BlockState state) {
            // TESR Renderer TODO OPTIONAL!@!!!!
            return BlockRenderType.MODEL;
        }


        @Override
        public final boolean isFullBoundsCubeForCulling(BlockState state) {
            return false;
        }

        @Override
        public final boolean method_11562(BlockState state) {
            return false;
        }

        @Override
        public Box method_8640(BlockState state, BlockView source, BlockPos pos) {
            return getCollisionBox(state, source, pos);
        }

        protected World getWorldOrNull(BlockView source, BlockPos pos) {
            return source instanceof net.minecraft.world.World ? World.get((net.minecraft.world.World)source) : null;
        }

        private final SingleCache<IBoundingBox, Box> bbCache = new SingleCache<>(BoundingBox::from);
        @Override
        public Box getCollisionBox(BlockState state, BlockView source, BlockPos pos) {
            World world = getWorldOrNull(source, pos);
            if (world != null) {
                return bbCache.get(
                        BlockType.this.getBoundingBox(world, new Vec3i(pos))
                );
            }
            return super.getCollisionBox(state, source, pos);
        }

        @Override
        public Box method_11563(BlockState state, net.minecraft.world.World worldIn, BlockPos pos) {
            return method_8640(state, worldIn, pos).offset(pos);
        }

        @Override
        public int getData(BlockState state) {
            return 0;
        }

        /** Rail beds look like any other block, grass has transparent parts on its sides */
        @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
        @Override
        public net.minecraft.client.render.RenderLayer getRenderLayerType() {
            return net.minecraft.client.render.RenderLayer.CUTOUT_MIPPED;
        }

        /*
         * Fence, glass override
         */
        @Deprecated
        @Override
        public BlockRenderLayer getRenderLayer(BlockView p_193383_1_, BlockState p_193383_2_, BlockPos p_193383_3_, Direction p_193383_4_) {
            if (BlockType.this.isConnectable()) {
                return super.getRenderLayer(p_193383_1_, p_193383_2_, p_193383_3_, p_193383_4_);
            }
            return BlockRenderLayer.UNDEFINED;
        }

        public boolean tryBreak(net.minecraft.world.World world, BlockPos pos, PlayerEntity player) {
            return BlockType.this.tryBreak(World.get(world), new Vec3i(pos), new Player(player));
        }

        /* Redstone */

        @Override
        public int getWeakRedstonePower(BlockState blockState, BlockView blockAccess, BlockPos pos, Direction side)
        {
            World world = getWorldOrNull(blockAccess, pos);
            if (world != null) {
                return BlockType.this.isRedstoneProvider() ? BlockType.this.getWeakPower(world, new Vec3i(pos), Facing.from(side)) : 0;
            }
            return 0;
        }

        @Override
        public int getStrongRedstonePower(BlockState blockState, BlockView blockAccess, BlockPos pos, Direction side)
        {
            World world = getWorldOrNull(blockAccess, pos);
            if (world != null) {
                return BlockType.this.isRedstoneProvider() ? BlockType.this.getStrongPower(world, new Vec3i(pos), Facing.from(side)) : 0;
            }
            return 0;
        }

        @Override
        public boolean emitsRedstonePower(BlockState state)
        {
            return BlockType.this.isRedstoneProvider();
        }

        /* TODO
        @Environment(EnvType.CLIENT)
        public BlockRenderLayer getBlockLayer() {
            return BlockRenderLayer.CUTOUT_MIPPED;
        }
        */

    }
}
