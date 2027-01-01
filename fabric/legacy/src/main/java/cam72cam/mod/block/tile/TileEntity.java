package cam72cam.mod.block.tile;

import cam72cam.mod.ModCore;
import cam72cam.mod.block.BlockEntity;
import cam72cam.mod.energy.IEnergy;
import cam72cam.mod.entity.boundingbox.BoundingBox;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.fluid.Fluid;
import cam72cam.mod.fluid.ITank;
import cam72cam.mod.item.IInventory;
import cam72cam.mod.platform.energy.IEnergyStorage;
import cam72cam.mod.platform.fluid.FluidStack;
import cam72cam.mod.platform.fluid.IFluidHandler;
import cam72cam.mod.platform.item.IItemHandlerModifiable;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.resource.Identifier;
import cam72cam.mod.resource.TransferContext;
import cam72cam.mod.serialization.SerializationException;
import cam72cam.mod.serialization.TagSerializer;
import cam72cam.mod.util.Facing;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.util.SingleCache;
import cam72cam.mod.world.World;
import com.google.common.collect.HashBiMap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.legacyfabric.fabric.api.registry.v2.RegistryHelper;
import net.legacyfabric.fabric.api.registry.v2.RegistryIds;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import java.util.Map;
import java.util.function.Supplier;

/**
 * TileEntity is an internal class that should only be extended when you need to implement
 * an interface.
 * <p>
 * If you need to create a standard tile entity and wound up here, take a look at BlockEntity instead.
 *
 * @see BlockEntity
 */
public class TileEntity extends net.minecraft.block.entity.BlockEntity {
    static {
        registerTileEntity(TileEntity.class, new Identifier(ModCore.MODID, "hack"));
    }

    // InstanceId -> Supplier mapping
    private static final Map<String, Supplier<BlockEntity>> registry = HashBiMap.create();

    // Set before initialization, used to lookup supplier
    private String instanceId;
    // Set during initialization
    private BlockEntity instance;

    // Cached
    private Vec3i umcPos;
    private World umcWorld;

    /**
     * Used only be Forge's reflection.
     * <ul>
     *     <li>Must be implemented in subclasses.</li>
     *     <li>Do not use directly.</li>
     * </ul>
     */
    public TileEntity() {
        super();
    }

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
        this();
        instanceId = id.toString();
    }

    /**
     * Allows us to construct a BlockEntity from an identifier.  Do not use directly.
     * @param instance constructor
     * @param id Block Entity ID
     */
    public static void register(Supplier<BlockEntity> instance, Identifier id) {
        registry.put(id.toString(), instance);
    }

    /**
     * Registers a tile entity class with forge.  Only use when implementing a new TileEntity directly.
     * @param cls TileEntity class to register
     * @param name Internal (forge) name
     */
    public static void registerTileEntity(Class<? extends TileEntity> cls, Identifier name) {
        net.minecraft.util.Identifier currentName = TileEntity.getIdentifier(cls);
        if (currentName != null) {
            if (!currentName.toString().equals(name.toString())) {
                throw new RuntimeException(String.format("Duplicate TileEntity registration with different name: %s : %s", currentName, name));
            } else {
                throw new RuntimeException(String.format("TileEntity %s has already been registered", name));
            }
        }
        RegistryHelper.register(RegistryIds.BLOCK_ENTITY_TYPES, new net.legacyfabric.fabric.api.util.Identifier(name.toString()), cls);
    }

    /** Wrap getPos() in a cached UMC Vec3i */
    public Vec3i getUMCPos() {
        if (umcPos == null || !umcPos.internal().equals(pos)) {
            umcPos = new Vec3i(pos);
        }
        return umcPos;
    }

    /** Wrap getWorld in cached UMC World */
    public World getUMCWorld() {
        if (umcWorld == null || umcWorld.internal != world) {
            umcWorld = World.get(world);
        }
        return umcWorld;
    }

    /**
     * So this get's called before readFromNBT and allows us to get a world object
     * <p>
     * This allows us to set the world object and actually be in a position to load the instance
     */
    @Override
    protected void method_13323(net.minecraft.world.World worldIn) {
        super.world = worldIn;
    }

    /*
    Standard Tile function overrides
    */

    /**
     * Initialize instance (if possible), deserialize into the instance and call the load method (explicit load)
     * @see TagSerializer
     */
    @Override
    public void fromNbt(NbtCompound compound) {
        super.fromNbt(compound);
        if (world != null && world.isClient && !updating) {
            // Vanilla uses this method for everything the server sends with a chunk
            handleUpdateTag(compound);
            return;
        }

        TagCompound data = new TagCompound(compound);

        if (instanceId == null) {
            // If this fails something is really wrong
            instanceId = data.getString("instanceId");
            if (instanceId == null) {
                throw new RuntimeException("Unable to load instanceid with " + data.toString());
            }
        }

        TagCompound instanceData = data.get("instanceData");
        if (instanceData == null) {
            // Legacy fallback
            instanceData = data;
        }

        if (instance(instanceData) != null) {
            try {
                TagSerializer.deserialize(instanceData, instance());
                instance().load(instanceData);
            } catch (SerializationException e) {
                // TODO how should we handle this?
                throw new RuntimeException(e);
            }
        }
    }

    /**
     * Serialize into the instance and call the save method (explicit save)
     * @see TagSerializer
     */
    @Override
    public NbtCompound toNbt(NbtCompound compound) {
        super.toNbt(compound);

        TagCompound data = new TagCompound(compound);

        data.setString("instanceId", instanceId);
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
        return compound;
    }

    /** Active Synchronization from markDirty */
    @Override
    public final BlockEntityUpdateS2CPacket getUpdatePacket() {
        return new BlockEntityUpdateS2CPacket(this.getPos(), 1, getUpdatePacketContent());
    }

    /** Active Synchronization from markDirty */
    @Override
    public final NbtCompound getUpdatePacketContent() {
        NbtCompound tag = super.getUpdatePacketContent();
        if (this.isLoaded()) {
            this.toNbt(tag);
            TagCompound umcUpdate = new TagCompound();
            try {
                instance().writeUpdate(umcUpdate);
            } catch (SerializationException e) {
                ModCore.catching(e);
            }
            tag.put("umcUpdate", umcUpdate.internal);
        }
        return tag;
    }

    private boolean updating = false;

    /** Active Synchronization from markDirty, see MixinClientPlayNetworkHandler */
    public final void handleUpdateTag(NbtCompound tag) {
        try {
            updating = true;
            this.fromNbt(tag);
            if (instance(new TagCompound(tag)) != null) {
                try {
                    instance().readUpdate(new TagCompound(tag.getCompound("umcUpdate")));
                } catch (SerializationException e) {
                    ModCore.catching(e);
                }
            }
        } catch (Exception ex) {
            ModCore.error("IN UPDATE: %s", tag);
            ModCore.catching(ex);
        } finally {
            updating = false;
        }
        world.onRenderRegionUpdate(getPos(), getPos());
    }

    /** Fire off update packet if on server, re-render if on client */
    @Override
    public void markDirty() {
        super.markDirty();
        if (!world.isClient) {
            world.method_11481(getPos(), world.getBlockState(getPos()), world.getBlockState(getPos()), 1 + 2 + 8);
            world.method_13692(pos, this.getBlock(), true);
        }
    }

    /**
     * @return Instance's render distance
     * @see BlockEntity
     */
    @Override
    public double getSquaredRenderDistance() {
        return instance() != null ? instance().getRenderDistance() * instance().getRenderDistance() : Integer.MAX_VALUE;
    }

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
                return target.get(slot).internal;
            }

            @NotNull
            @Override
            public ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {
                return target.insert(slot, new cam72cam.mod.item.ItemStack(stack), TransferContext.of(simulate)).internal;
            }

            @NotNull
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return target.extract(slot, amount, TransferContext.of(simulate)).internal;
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
        return instance() != null;
    }

    /** @return The instance of the BlockEntity if possible */
    public BlockEntity instance() {
        return instance(null);
    }

    /**
     * So this is a fun one...<br>
     * <br>
     * First we require the world object to have been set.  Without that we can't do much at all.<br>
     * Secondly we need to see if we are on the client or server.  Server side is easy, if a TE has been created
     * server side, it's no problem to load the instance as there's no waiting for packets.  Client side is a bit more
     * interesting.  There's a few paths into it, but the idea is that we can only load the TE once the client has
     * received a copy of the tile data from the server.<br>
     *<br>
     * If there are bugs in loading / synchronizing / faking TE's look here first...
     *
     * @param data
     * @return The instance of the BlockEntity if possible
     */
    private BlockEntity instance(TagCompound data) {
        if (this.instance == null) {
            if (hasWorld() && (!world.isClient || data != null)) {
                if (this.instanceId == null) {
                    ModCore.debug("WAT NULL");
                }
                if (!registry.containsKey(instanceId)) {
                    ModCore.debug("WAT " + instanceId);
                }
                this.instance = registry.get(this.instanceId).get();
                this.instance.internal = this;
                if (data != null) {
                    try {
                        TagSerializer.deserialize(data, this.instance);
                        this.instance.load(data);
                    } catch (SerializationException e) {
                        throw new RuntimeException(e);
                    }
                }
            }
        }
        return this.instance;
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
}
