package cam72cam.mod.block.tile;

import cam72cam.mod.platform.Nbt;
import java.util.Set;
import cam72cam.mod.ModCore;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.block.BlockTypeEntity;
import cam72cam.mod.energy.IEnergy;
import cam72cam.mod.entity.boundingbox.BoundingBox;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.event.CommonEvents;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.fluid.ITank;
import cam72cam.mod.item.IInventory;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.platform.energy.IEnergyStorage;
import cam72cam.mod.platform.fluid.FluidStack;
import cam72cam.mod.platform.fluid.IFluidHandler;
import cam72cam.mod.platform.item.IItemHandlerModifiable;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.resource.TransferContext;
import cam72cam.mod.serialization.SerializationException;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.serialization.TagSerializer;
import cam72cam.mod.util.Facing;
import cam72cam.mod.util.SingleCache;
import cam72cam.mod.world.World;
import com.google.common.collect.HashBiMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
//? if >=1.20.5
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * TileEntity is an internal class that should only be extended when you need to implement
 * an interface.
 * <p>
 * If you need to create a standard tile entity and wound up here, take a look at BlockEntity instead.
 *
 * @see BlockEntity
 */
public class TileEntity extends net.minecraft.world.level.block.entity.BlockEntity /*? if <1.20.1 {*//*implements net.fabricmc.fabric.api.rendering.data.v1.RenderAttachmentBlockEntity*//*?}*/ {
    public static final AABB INFINITE_EXTENT_AABB = new net.minecraft.world.phys.AABB(Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY);

    private static final Map<String, BlockEntityType<? extends TileEntity>> types = HashBiMap.create();
    // InstanceId -> Supplier mapping
    private static final Map<String, Supplier<BlockEntity>> registry = HashBiMap.create();
    private static final Map<String, BlockTypeEntity> blocks = HashBiMap.create();

    //? if <1.21.11 {
    /** What the client has to draw far beyond the block, such as a whole track. See BlockRender */
    public static final Set<TileEntity> large = java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
    //?}

    // Set during initialization
    private final BlockEntity instance;
    public boolean hasTileData;

    // Cached
    private Vec3i umcPos;
    private World umcWorld;

    /**
     * Used only by BlockEntity to construct an instance to register.
     * <ul>
     *     <li>Must be implemented in subclasses.</li>
     *     <li>Do not use directly.</li>
     * </ul>
     *
     * @see BlockEntity
     * @param id Block Entity ID
     */
    public TileEntity(Identifier id) {
        //? if >=1.17 {
        super(types.get(id.toString()), new BlockPos.MutableBlockPos() {
            @Override
            public BlockPos immutable() {
                return this; // BAHAHAHAHA
            }
        }, new StateDefinition.Builder<Block, BlockState>(BuiltInRegistries.BLOCK.get(id.internal))
                .create(Block::defaultBlockState, BlockState::new).any());
        //?} else {
        /*super(types.get(id.toString()));
        *///?}
        instance = registry.get(id.toString()).get();
        instance.internal = this;
    }

    //? if >=1.21.1 {
    /** Not known while this is being constructed, see above */
    @Override
    public boolean isValidBlockState(BlockState state) {
        return true;
    }
    //?}

    //? if >=1.17 {
    public void setPos(BlockPos pos) {
        ((BlockPos.MutableBlockPos)worldPosition).set(pos);
    }
    //?} else {
    /*public void setPos(BlockPos pos) {
        setPosition(pos);
    }

    /^? if >=1.15 {^/
    public void setLevel(net.minecraft.world.level.Level level) {
        setLevelAndPosition(level, worldPosition);
    }
    /^?}^/

    @Override
    public double getViewDistance() {
        /^? if >=1.16 {^/return instance() != null ? instance().getRenderDistance() : super.getViewDistance();
        /^?} else {^//^// This is the square of it
        return instance() != null ? instance().getRenderDistance() * instance().getRenderDistance() : super.getViewDistance();
        ^//^?}^/
    }
    *///?}

    public static TagCompound legacyConverter(TagCompound data) {
        for (Function<CompoundTag, BlockState> migration : migrations) {
            if (migration.apply(data.internal) != null) {
                break;
            }
        }
        return data;
    }

    private static final List<Function<CompoundTag, BlockState>> migrations = new ArrayList<>();
    public static void registerLegacyTE(Identifier legacyID) {
        registerLegacyTE(legacyID, null);
    }
    public static void registerLegacyTE(Identifier legacyID, BlockState state) {
        migrations.add(data -> {
            if (data != null && legacyID.toString().equals(Nbt.getString(data, "id"))) {
                BlockState myState = state;
                if (myState == null) {
                    myState = blocks.get(Nbt.getString(data, "instanceId")).internal.defaultBlockState();
                }
                BlockPos pos = new BlockPos(Nbt.getInt(data, "x"), Nbt.getInt(data, "y"), Nbt.getInt(data, "z"));
                data.putString("id", BlockEntityType.getKey(((EntityBlock)myState.getBlock()).newBlockEntity(/*? if >=1.17 {*/pos, Blocks.AIR.defaultBlockState()/*?} else {*//*null*//*?}*/).getType()).toString());
                return myState;
            }
            return null;
        });
    }
    static {
        registerLegacyTE(new Identifier(ModCore.MODID, "hack"));

        CommonEvents.World.LOAD_CHUNK.subscribe(chunk -> {
            //TODO figure out if still needed in 1.19+
//            if(chunk instanceof LevelChunk) {
//                return;
//            }
            for (BlockPos pos : chunk.getBlockEntitiesPos()) {
                CompoundTag data = chunk.getBlockEntityNbt(pos);
                for (Function<CompoundTag, BlockState> migration : migrations) {
                    BlockState state = migration.apply(data);
                    if (state != null) {
                        // Usually this is a ChunkPrimer which does not propagate changes
                        chunk.setBlockState(pos, state/*? if <1.21.11 {*/, false/*?}*/);
                        break;
                    }
                }
            }
        });
    }

    /**
     * Allows us to construct a BlockEntity from an identifier.  Do not use directly.
     * @param instance constructor
     * @param id Block Entity ID
     */
    public static void register(Supplier<BlockEntity> instance, Identifier id, BlockTypeEntity blockType) {
        registry.put(id.toString(), instance);
        blocks.put(id.toString(), blockType);

        BlockEntity example = instance.get();

        CommonEvents.Tile.REGISTER.subscribe(helper -> {
            BlockEntityType<TileEntity> type = new BlockEntityType<>((/*? if >=1.17 {*/pos, state/*?}*/) -> {
                TileEntity tile = example.supplier(id);
                //? if >=1.17 {
                tile.setBlockState(state);
                tile.setPos(pos);
                //?}
                return tile;
            }, Set.of(blockType.internal)/*? if <1.21.4 {*/, null/*?}*/);
            types.put(id.toString(), type);
            helper.register(id.internal, type);

            // Force legacy registration
            example.supplier(id);
        });
    }

    public static BlockEntityType<TileEntity> getType(Identifier type) {
        return (BlockEntityType<TileEntity>) types.get(type.toString());
    }

    /** Wrap getPos() in a cached UMC Vec3i */
    public Vec3i getUMCPos() {
        if (umcPos == null || !umcPos.internal().equals(worldPosition)) {
            umcPos = new Vec3i(worldPosition);
        }
        return umcPos;
    }

    /** Wrap getWorld in cached UMC World */
    public World getUMCWorld() {
        if (umcWorld == null || umcWorld.internal != level) {
            umcWorld = World.get(level);
        }
        return umcWorld;
    }

    /*
    Standard Tile function overrides
    */

    /**
     * Initialize instance (if possible), deserialize into the instance and call the load method (explicit load)
     * @see TagSerializer
     */
    @Override
    //? if >=1.21.11 {
    /*public final void loadAdditional(net.minecraft.world.level.storage.ValueInput input) {
        super.loadAdditional(input);
        CompoundTag compound = Nbt.read(input);
    *///?} else if >=1.20.5 {
    public final void loadAdditional(CompoundTag compound, HolderLookup.Provider provider) {
        super.loadAdditional(compound, provider);
    //?} else if >=1.17 || <1.16 {
    /*public final void load(CompoundTag compound) {
        super.load(compound);
    *///?} else {
    /*public final void load(BlockState state, CompoundTag compound) {
        super.load(state, compound);
    *///?}
        if (level != null && level.isClientSide()) {
            // Vanilla uses this method for everything the server sends (chunk data and getUpdatePacket)
            handleServerUpdate(compound);
        } else {
            loadInstance(compound);
        }
    }

    private void handleServerUpdate(CompoundTag tag) {
        try {
            loadInstance(tag);
            if (instance() != null && tag.contains("umcUpdate")) {
                try {
                    instance().readUpdate(new TagCompound(Nbt.getCompound(tag, "umcUpdate")));
                } catch (SerializationException e) {
                    ModCore.catching(e);
                }
            }
        } catch (Exception ex) {
            ModCore.error("IN UPDATE: %s", tag);
            ModCore.catching(ex);
        }
        //? if <1.21.11 {
        if (instance() != null) {
            IBoundingBox box = instance().getRenderBoundingBox();
            if (box.max().x - box.min().x > 1) {
                large.add(this);
            }
        }
        //?}
        BlockState state = level.getBlockState(worldPosition);
        level.sendBlockUpdated(worldPosition, state, state, 3);
    }

    private void loadInstance(CompoundTag compound) {
        hasTileData = true;
        //Add check here in order to avoid accessing newly created TE which doesn't have this field
        if(compound.contains("x")){
            // Hack; Because of the new BlockEntity Constructor we now have to set the position manually after loading the BE
            setPos(new BlockPos(Nbt.getInt(compound, "x"), Nbt.getInt(compound, "y"), Nbt.getInt(compound, "z")));
        }
        TagCompound data = new TagCompound(compound);
        TagCompound instanceData = data.get("instanceData");
        if (instanceData == null) {
            // Legacy fallback
            instanceData = data;
        }

        try {
            TagSerializer.deserialize(instanceData, instance);
            instance.load(instanceData);
        } catch (SerializationException e) {
            // TODO how should we handle this?
            throw new RuntimeException(e);
        }
    }

    /**
     * Serialize into the instance and call the save method (explicit save)
     * @see TagSerializer
     */
    @Override
    //? if >=1.21.11 {
    /*public void saveAdditional(net.minecraft.world.level.storage.ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag compound = new CompoundTag();
        saveInstance(compound);
        Nbt.write(output, compound);
    }

    /^* Everything that is lost with the block entity, which is already gone when the block is told about it ^/
    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (instance() != null) {
            instance().onBreak();
        }
        super.preRemoveSideEffects(pos, state);
    }

    private void saveInstance(CompoundTag compound) {
    *///?} else if >=1.20.5 {
    public void saveAdditional(CompoundTag compound, HolderLookup.Provider provider) {
        super.saveAdditional(compound, provider);
    //?} else if >=1.18 {
    /*public void saveAdditional(CompoundTag compound) {
        super.saveAdditional(compound);
    *///?} else {
    /*public CompoundTag save(CompoundTag compound) {
        saveAdditional(super.save(compound));
        return compound;
    }

    private void saveAdditional(CompoundTag compound) {
    *///?}

        TagCompound data = new TagCompound(compound);

        if (instance() != null) {
            TagCompound instanceData = new TagCompound();
            try {
                TagSerializer.serialize(instanceData, instance());
                instance().save(instanceData);
            } catch (SerializationException e) {
                // TODO how should we handle this?
                throw new RuntimeException(e);
            }
            data.set("instanceData", instanceData);
        }
    }

    /** Active Synchronization from markDirty */
    @Override
    public final ClientboundBlockEntityDataPacket getUpdatePacket() {
        //? if >=1.20.5 {
        return ClientboundBlockEntityDataPacket.create(this, (e, access) -> getUpdateTag(true, access));
        //?} else {
        /*// The type is meant for vanilla, see MixinClientPacketListener
        return /^? if >=1.18 {^/ClientboundBlockEntityDataPacket.create(this, e -> getUpdateTag(true))/^?} else {^//^new ClientboundBlockEntityDataPacket(worldPosition, 1, getUpdateTag(true))^//^?}^/;
        *///?}
    }

    /** Active Synchronization from markDirty */
    @Override
    //? if >=1.20.5 {
    public final CompoundTag getUpdateTag(/*? if >=26.4 {*//*net.minecraft.core.HolderGetter*//*?} else {*/HolderLookup/*?}*/.Provider provider) {
        return getUpdateTag(false, provider);
    }
    public final CompoundTag getUpdateTag(boolean writeUpdate, /*? if >=26.4 {*//*net.minecraft.core.HolderGetter*//*?} else {*/HolderLookup/*?}*/.Provider provider) {
        CompoundTag tag = super.getUpdateTag(provider);
    //?} else {
    /*public final CompoundTag getUpdateTag() {
        return getUpdateTag(false);
    }
    public final CompoundTag getUpdateTag(boolean writeUpdate) {
        CompoundTag tag = super.getUpdateTag();
    *///?}
        if (this.isLoaded()) {
            //? if >=1.21.11 {
            /*this.saveInstance(tag);
            *///?} else if >=1.20.5 {
            this.saveAdditional(tag, provider);
            //?} else {
            /*this.saveAdditional(tag);
            *///?}
            TagCompound umcUpdate = new TagCompound();
            if (writeUpdate) {
                try {
                    instance().writeUpdate(umcUpdate);
                } catch (SerializationException e) {
                    ModCore.catching(e);
                }
            }
            tag.put("umcUpdate", umcUpdate.internal);
        }
        return tag;
    }

    /** Fire off update packet if on server, re-render if on client */
    @Override
    public void setChanged() {
        super.setChanged();
        if (!level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), level.getBlockState(getBlockPos()), level.getBlockState(getBlockPos()), 1 + 2 + 8);
            level.updateNeighborsAt(worldPosition, level.getBlockState(getBlockPos()).getBlock());
        }
    }

        public final SingleCache<IBoundingBox, AABB> bbCache =
            new SingleCache<>(internal -> BoundingBox.from(internal).move(getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ()));

    /* Moved to cam72cam.mod.render.BlockRender
      @Override
      public net.minecraft.world.phys.AABB getRenderBoundingBox() {
          if (instance() != null) {
              return bbCache.get(instance().getRenderBoundingBox());
          }
          return INFINITE_EXTENT_AABB;
      }
      */

    /**
     * @return Instance's render distance
     * @see BlockEntity
     */
    /* Moved to BlockEntityRenderer
    @Override
    public double getViewDistance() {
        return instance() != null ? instance().getRenderDistance() * instance().getRenderDistance() : Integer.MAX_VALUE;
    }*/

    public IItemHandlerModifiable getItemHandler(@Nullable Direction side) {
        IInventory target = getInventory(Facing.from(side));
        if (target == null) {
            return null;
        }
        return new IItemHandlerModifiable() {
            @Override
            public int getSlots() {
                return target.getSlotCount();
            }

            @Override
            public void setStackInSlot(int slot, @NotNull ItemStack stack) {
                target.set(slot, new cam72cam.mod.item.ItemStack(stack));
            }

            @NotNull
            @Override
            public ItemStack getStackInSlot(int slot) {
                return target.get(slot).internal();
            }

            @NotNull
            @Override
            public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return target.insert(slot, new cam72cam.mod.item.ItemStack(stack), TransferContext.of(simulate)).internal();
            }

            @NotNull
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return target.extract(slot, amount, TransferContext.of(simulate)).internal();
            }

            @Override
            public int getSlotLimit(int slot) {
                return target.getLimit(slot);
            }

            @Override
            public boolean isItemValid(int slot, @NotNull ItemStack stack) {
                return true; //TODO 1.14.4
            }
        };
    }

    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        ITank target = getTank(Facing.from(side));
        if (target == null) {
            return null;
        }
        return new IFluidHandler() {
            @Override
            public int getTanks() {
                return 1;
            }

            @NotNull
            @Override
            public FluidStack getFluidInTank(int tank) {
                return target.getContents().internal;
            }

            @Override
            public int getTankCapacity(int tank) {
                return target.getCapacity();
            }

            @Override
            public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
                return target.allows(Fluid.getFluid(stack.getFluid()));
            }

            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return target.fill(new cam72cam.mod.fluid.FluidStack(resource), TransferContext.of(action));
            }

            @NotNull
            @Override
            public FluidStack drain(FluidStack resource, FluidAction action) {
                return target.drain(new cam72cam.mod.fluid.FluidStack(resource), TransferContext.of(action)).internal;
            }

            @NotNull
            @Override
            public FluidStack drain(int maxDrain, FluidAction action) {
                if (target.getContents().internal.isEmpty()) {
                    return FluidStack.EMPTY;
                }
                return target.drain(new cam72cam.mod.fluid.FluidStack(new FluidStack(target.getContents().internal.getFluid(), maxDrain)),
                                    TransferContext.of(action)).internal;
            }
        };
    }

    public IEnergyStorage getEnergyStorage(@Nullable Direction side) {
        IEnergy target = getEnergy(Facing.from(side));
        if (target == null) {
            return null;
        }
        return new IEnergyStorage() {
            @Override
            public int receiveEnergy(int maxReceive, boolean simulate) {
                return target.receive(maxReceive, TransferContext.of(simulate));
            }

                @Override
                public int extractEnergy(int maxExtract, boolean simulate) {
                    return target.extract(maxExtract, TransferContext.of(simulate));
                }

            @Override
            public int getEnergyStored() {
                return target.getCurrent();
            }

            @Override
            public int getMaxEnergyStored() {
                return target.getMax();
            }

            @Override
            public boolean canExtract() {
                return true;
            }

            @Override
            public boolean canReceive() {
                return true;
            }
        };
    }

    /*
    New Functionality
    */

    /** @return If the BlockEntity instance is loaded */
    public boolean isLoaded() {
        return level != null && (!level.isClientSide() || hasTileData);
    }

    /** @return The instance of the BlockEntity if possible */
    public BlockEntity instance() {
        return isLoaded() ? this.instance : null;
    }

    /* Capabilities */

    public IInventory getInventory(Facing side) {
        return instance() != null ? instance().getInventory(side) : null;
    }

    public ITank getTank(Facing side) {
        return instance() != null ? instance().getTank(side) : null;
    }

    public IEnergy getEnergy(Facing side) {
        return instance() != null ? instance().getEnergy(side) : null;
    }

    /* Render */
    /** Passed to {@link cam72cam.mod.render.BlockRender} while a chunk is rebuilt */
    @Override
    public final Object /*? if >=1.20.1 {*/getRenderData/*?} else {*//*getRenderAttachmentData*//*?}*/() {
        return this;
    }

    /* 1.16+ caching */
    private final SingleCache<IBoundingBox, VoxelShape> shapeCache = new SingleCache<>((IBoundingBox box) -> Shapes.create(BoundingBox.from(box)));
    public VoxelShape getShape() {
        if (instance() != null) {
            return shapeCache.get(this.instance().getBoundingBox());
        }
        return null;
    }
}
