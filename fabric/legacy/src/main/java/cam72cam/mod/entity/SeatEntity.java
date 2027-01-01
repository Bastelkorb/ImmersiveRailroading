package cam72cam.mod.entity;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.platform.Platform;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.world.World;
import cam72cam.mod.platform.SpawnDataEntity;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Identifier;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.UUID;

/** Seat construct to make multiple riders actually work */
public class SeatEntity extends Entity implements SpawnDataEntity {
    static final Identifier ID = new Identifier(ModCore.MODID, "seat");
    // What it's a part of
    private UUID parent;
    // What is in the seat
    private UUID passenger;
    // If we should try to render the rider as standing or sitting (partial support!)
    boolean shouldSit = true;
    // If a passenger has mounted and then dismounted (if so, we can go away)
    private boolean hasHadPassenger = false;
    // ticks alive?
    private int ticks = 0;

    /** MC reflection */
    public SeatEntity(net.minecraft.world.World worldIn) {
        super(worldIn);
    }

    @Override
    protected void initDataTracker() {

    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound compound) {
        TagCompound data = new TagCompound(compound);
        parent = data.getUUID("parent");
        passenger = data.getUUID("passenger");
        shouldSit = data.getBoolean("shouldSit");
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound compound) {
        TagCompound data = new TagCompound(compound);
        data.setUUID("parent", parent);
        data.setUUID("passenger", passenger);
        data.setBoolean("shouldSit", shouldSit);
    }

    @Override
    public void tick() {
        ticks ++;
        if (world.isClient || ticks < 5) {
            return;
        }

        if (parent == null) {
            ModCore.debug("No parent, goodbye");
            this.remove();
            return;
        }
        if (passenger == null) {
            ModCore.debug("No passenger, goodbye");
            this.remove();
            return;
        }

        if (getPassengerList().isEmpty()) {
            if (this.ticks < 20) {
                if (!hasHadPassenger) {
                    cam72cam.mod.entity.Entity toRide = World.get(world).getEntity(passenger, cam72cam.mod.entity.Entity.class);
                    if (toRide != null) {
                        ModCore.debug("FORCE RIDER");
                        toRide.internal.startRiding(this, true);
                        hasHadPassenger = true;
                    }
                }
            } else {
                ModCore.debug("No passengers, goodbye");
                this.remove();
                return;
            }
        }

        if (getParent() == null) {
            if (ticks > 20) {
                ModCore.debug("No parent found, goodbye");
                this.remove();
            }
        }
    }

    public void setup(ModdedEntity moddedEntity, Entity passenger) {
        this.parent = moddedEntity.getUuid();
        this.updatePosition(moddedEntity.x, moddedEntity.y, moddedEntity.z);
        this.passenger = passenger.getUuid();
    }

    public void moveTo(ModdedEntity moddedEntity) {
        this.parent = moddedEntity.getUuid();
    }

    public cam72cam.mod.entity.Entity getParent() {
        cam72cam.mod.entity.Entity linked = World.get(world).getEntity(parent, cam72cam.mod.entity.Entity.class);
        if (linked != null && linked.internal instanceof ModdedEntity) {
            return linked;
        }
        return null;
    }

    @Override
    public double getMountedHeightOffset() {
        return 0;
    }

    static {
        World.onTick(SeatEntity::ticker);
        if (Platform.isClient()) {
            ClientEvents.TICK_POST.subscribe(() -> {
                if (MinecraftClient.isReady()) {
                    ticker(MinecraftClient.getPlayer().getWorld());
                }
            });
        }
    }

    /** All entities have been moved when this is called, so that riders are not one tick behind or ahead */
    private static void ticker(World world) {
        for (cam72cam.mod.entity.Entity entity : world.getEntities(e -> e.internal instanceof SeatEntity, cam72cam.mod.entity.Entity.class)) {
            SeatEntity seat = (SeatEntity) entity.internal;
            if (seat.lastUpdateTick != seat.ticks && !seat.getPassengerList().isEmpty()) {
                seat.lastUpdateTick = seat.ticks;
                cam72cam.mod.entity.Entity linked = seat.getParent();
                if (linked != null) {
                    ((ModdedEntity) linked.internal).updateSeat(seat);
                }
            }
        }
    }

    private int lastUpdateTick = -1;

    /** Called by the game while it ticks the seat. It would use the position of the seat, which is the middle of the entity. */
    @Override
    public final void updatePassengerPosition(net.minecraft.entity.Entity passenger) {
        cam72cam.mod.entity.Entity linked = getParent();
        Vec3d pos = linked == null ? null : ((ModdedEntity) linked.internal).calculateRiderWorldPosition(World.get(world).getEntity(passenger));
        if (pos == null) {
            super.updatePassengerPosition(passenger);
        } else {
            passenger.updatePosition(pos.x, pos.y, pos.z);
        }
    }

    /** Whether the passenger is displayed sitting, see MixinLivingEntityRenderer */
    public boolean shouldRiderSit() {
        return shouldSit;
    }

    @Override
    public final void removePassenger(net.minecraft.entity.Entity passenger) {
        cam72cam.mod.entity.Entity linked = World.get(world).getEntity(parent, cam72cam.mod.entity.Entity.class);
        if (linked != null && linked.internal instanceof ModdedEntity) {
            ((ModdedEntity) linked.internal).removeSeat(this);
        }
        super.removePassenger(passenger);
    }

    public cam72cam.mod.entity.Entity getEntityPassenger() {
        if (this.removed) {
            return null;
        }
        if (this.getPassengerList().size() == 0) {
            return null;
        }
        return World.get(world).getEntity(getPassengerList().get(0));
    }

    @Override
    public NbtCompound writeSpawnData() {
        TagCompound data = new TagCompound();
        data.setUUID("parent", parent);
        data.setUUID("passenger", passenger);
        // Everything in there may be changed by the entity afterwards, while the packet is still waiting
        return (NbtCompound) data.internal.copy();
    }

    @Override
    public void readSpawnData(NbtCompound additionalData) {
        TagCompound data = new TagCompound(additionalData);
        parent = data.getUUID("parent");
        passenger = data.getUUID("passenger");
    }

    @Override
    @Environment(EnvType.CLIENT)
    public boolean shouldRender(double distance) {
        return false;
    }
}
