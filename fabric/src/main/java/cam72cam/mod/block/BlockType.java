package cam72cam.mod.block;

import cam72cam.mod.entity.Player;
import cam72cam.mod.entity.boundingbox.BoundingBox;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.item.ItemStack;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.platform.transfer.BlockStorages;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.util.Facing;
import cam72cam.mod.util.SingleCache;
import cam72cam.mod.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
//? if >=1.20.5 && <1.21.4
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.Nullable;

/** A standard block with no attached entity */
public abstract class BlockType {
    /*
    Hook into the Block Broken event (not specific per block)
     */
    static {
        CommonEvents.Block.BROKEN.subscribe((world, pos, player) -> {
            net.minecraft.world.level.block.Block block = world.getBlockState(pos).getBlock();
            if (block instanceof BlockInternal) {
                return ((BlockInternal) block).tryBreak(world, pos, player);
            }
            return true;
        });
    }

    /** Wraps the minecraft construct, do not use directly. */
    public net.minecraft.world.level.block.Block internal;

    /** Mod/name of the block */
    public final Identifier id;

    /**
     * Construct a new BlockType (backed by a std minecraft block)<br>
     * <br>
     * Should be called during ModEvent.CONSTRUCT
     */
    public BlockType(String modID, String name) {
        this.id = new Identifier(modID, name);
        CommonEvents.Block.REGISTER.subscribe(helper -> {
            internal = getBlock();
            helper.register(id.internal, internal);
            BlockStorages.expose(internal);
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
    protected static final IBoundingBox defaultBox = IBoundingBox.from(new AABB(0, 0, 0, 1, 1, 1));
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
    public class BlockInternal extends net.minecraft.world.level.block.Block
                               implements LiquidBlockContainer {
        public BlockInternal() {
            super(Block.Properties./*? if >=1.20 {*/of().mapColor(getMaterial().internal)/*?} else {*//*of(BlockType.this.getMaterial().internal)*//*?}*/
                    .sound(BlockType.this.getMaterial().soundType)
                    .strength(BlockType.this.getHardness(), BlockType.this.getExplosionResistance())
                    //? if >=1.21.4
                    /*.setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.BLOCK, id.internal))*/
                    //? if >=1.15
                    .noOcclusion()
                    .dynamicShape());
        }

        /** Called server side at the end of the block break call chain as cleanup */
        //? if >=1.21.11 {
        /*@Override
        protected void affectNeighborsAfterRemoval(BlockState state, net.minecraft.server.level.ServerLevel world, BlockPos pos, boolean isMoving) {
            // Those with a block entity are told by it, see TileEntity#preRemoveSideEffects
            if (!state.hasBlockEntity()) {
                BlockType.this.onBreak(World.get(world), new Vec3i(pos));
            }
            super.affectNeighborsAfterRemoval(state, world, pos, isMoving);
        }
        *///?} else {
        @Override
        public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean isMoving) {
            BlockType.this.onBreak(World.get(world), new Vec3i(pos));
            super.onRemove(state, world, pos, newState, isMoving);
        }
        //?}

        /** Called both client and server side when a player right clicks on a block.  Can cancel the event by returning true (handled) */
        //? if >=1.20.5 {
        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos, net.minecraft.world.entity.player.Player player, BlockHitResult hit) {
            return BlockType.this.onClick(World.get(world), new Vec3i(pos), new Player(player), Player.Hand.PRIMARY, Facing.from(hit.getDirection()), new Vec3d(hit.getLocation()).subtract(new Vec3i(pos))) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }

        @Override
        protected /*? if >=1.21.4 {*//*InteractionResult*//*?} else {*/ItemInteractionResult/*?}*/ useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level world, BlockPos pos, net.minecraft.world.entity.player.Player player, InteractionHand hand, BlockHitResult hit) {
            return BlockType.this.onClick(World.get(world), new Vec3i(pos), new Player(player), Player.Hand.from(hand), Facing.from(hit.getDirection()), new Vec3d(hit.getLocation()).subtract(new Vec3i(pos))) ? /*? if >=1.21.4 {*//*InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND*//*?} else {*/ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION/*?}*/;
        }
        //?} else {
        /*@Override
        public /^? if >=1.15 {^/InteractionResult/^?} else {^//^boolean^//^?}^/ use(BlockState state, Level world, BlockPos pos, net.minecraft.world.entity.player.Player player, InteractionHand hand, BlockHitResult hit) {
            return BlockType.this.onClick(World.get(world), new Vec3i(pos), new Player(player), Player.Hand.from(hand), Facing.from(hit.getDirection()), new Vec3d(hit.getLocation()).subtract(new Vec3i(pos)))/^? if >=1.15 {^/ ? InteractionResult.SUCCESS : InteractionResult.PASS/^?}^/;
        }
        *///?}

        @Override
        //? if >=1.21.4 {
        /*public net.minecraft.world.item.ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
        *///?} else if >=1.20.3 {
        public net.minecraft.world.item.ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        //?} else {
        /*public net.minecraft.world.item.ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        *///?}
            World world = getWorldOrNull(level, pos);
            if (world != null) {
                return BlockType.this.onPick(world, new Vec3i(pos)).internal();
            }
            return net.minecraft.world.item.ItemStack.EMPTY;
        }

        @Override
        //? if >=1.21.4 {
        /*public void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn, @Nullable net.minecraft.world.level.redstone.Orientation orientation, boolean isMoving) {
            // The game does not tell anymore which neighbor it was
            BlockType.this.onNeighborChange(World.get(worldIn), new Vec3i(pos), new Vec3i(pos));
        *///?} else {
        public void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn, BlockPos fromPos, boolean isMoving) {
            BlockType.this.onNeighborChange(World.get(worldIn), new Vec3i(pos), new Vec3i(fromPos));
        //?}
        }

        /*
        Overrides
         */

        @Override
        public RenderShape getRenderShape(BlockState state) {
            // TESR Renderer TODO OPTIONAL!@!!!!
            return RenderShape.MODEL;
        }

        //? if <1.15 {
        /*@Override
        public net.minecraft.world.level.BlockLayer getRenderLayer() {
            return net.minecraft.world.level.BlockLayer.CUTOUT_MIPPED;
        }
        *///?}

        protected World getWorldOrNull(BlockGetter source, BlockPos pos) {
            return source instanceof Level ? World.get((Level) source) : null;
        }

        private final SingleCache<IBoundingBox, VoxelShape> bbCache = new SingleCache<>((IBoundingBox box) -> Shapes.create(BoundingBox.from(box)));
        @Override
        public VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
            World world = getWorldOrNull(worldIn, pos);
            if (world != null) {
                return bbCache.get(BlockType.this.getBoundingBox(world, new Vec3i(pos)));
            }
            return super.getShape(state, worldIn, pos, context);
        }

        public boolean tryBreak(LevelAccessor worldIn, BlockPos pos, net.minecraft.world.entity.player.Player player) {
            World world = getWorldOrNull(worldIn, pos);
            if (world != null) {
                return BlockType.this.tryBreak(world, new Vec3i(pos), new Player(player));
            }
            return true;

        }

        /* Redstone */

        @Override
        public int getSignal(BlockState blockState, BlockGetter blockAccess, BlockPos pos, Direction side)
        {
            World world = getWorldOrNull(blockAccess, pos);
            if (world != null) {
                return BlockType.this.isRedstoneProvider() ? BlockType.this.getWeakPower(world, new Vec3i(pos), Facing.from(side)) : 0;
            }
            return 0;
        }

        @Override
        public int getDirectSignal(BlockState blockState, BlockGetter blockAccess, BlockPos pos, Direction side)
        {
            World world = getWorldOrNull(blockAccess, pos);
            if (world != null) {
                return BlockType.this.isRedstoneProvider() ? BlockType.this.getStrongPower(world, new Vec3i(pos), Facing.from(side)) : 0;
            }
            return 0;
        }

        @Override
        public boolean isSignalSource(BlockState state)
        {
            return BlockType.this.isRedstoneProvider();
        }

        /* TODO 1.15.2
        @Override
        public BlockRenderLayer getRenderLayer() {
            return BlockRenderLayer.CUTOUT_MIPPED;
        }
         */

        @Override
        public boolean useShapeForLightOcclusion(BlockState state) {
            return true;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState state/*? if <1.21.4 {*/, BlockGetter reader, BlockPos pos/*?}*/) {
            return true;
        }

        @Override
        public VoxelShape getOcclusionShape(BlockState state/*? if <1.21.4 {*/, BlockGetter worldIn, BlockPos pos/*?}*/) {
            return Shapes.empty();
        }

        //Blocks liquid movement for now
        //? if >=1.20.2 {
        public boolean canPlaceLiquid(@Nullable /*? if >=1.21.11 {*//*net.minecraft.world.entity.LivingEntity*//*?} else {*/net.minecraft.world.entity.player.Player/*?}*/ p_295256_, BlockGetter p_54766_, BlockPos p_54767_, BlockState p_54768_, /*? if >=26.4 {*//*FluidState*//*?} else {*/Fluid/*?}*/ p_54769_) {
        //?} else {
        /*public boolean canPlaceLiquid(BlockGetter p_54766_, BlockPos p_54767_, BlockState p_54768_, Fluid p_54769_) {
        *///?}
            return false;
        }

        public boolean placeLiquid(LevelAccessor p_54770_, BlockPos p_54771_, BlockState p_54772_, FluidState p_54773_) {
            return false;
        }
    }
}
