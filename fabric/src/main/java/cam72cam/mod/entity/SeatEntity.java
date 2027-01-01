package cam72cam.mod.entity;

import cam72cam.mod.platform.Platform;
import cam72cam.mod.platform.SpawnDataEntity;
import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.event.ClientEvents;
import cam72cam.mod.serialization.TagCompound;
import cam72cam.mod.world.World;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/** Seat construct to make multiple riders actually work */
public class SeatEntity extends Entity implements SpawnDataEntity {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(ModCore.MODID, "seat");
    public static final EntityType<SeatEntity> TYPE = makeType();

    private static EntityType<SeatEntity> makeType() {
        EntityType.EntityFactory<SeatEntity> ctr = SeatEntity::new;
        //? if <1.16 {
        /*return new cam72cam.mod.platform.TrackedEntityType<>(ctr, 512, 20, true);
        *///?} else {
        EntityType<SeatEntity> et = EntityType.Builder.of(ctr, MobCategory.MISC)
                //? if >=1.20.5 {
                .alwaysUpdateVelocity(false)
                //?}
                .clientTrackingRange(512)
                // The entity moves its seats on both sides, a position from the server would be outdated. Before 1.19
                // the server needs it itself, as it looks at the last one it has sent to find out who sees the seat.
                .updateInterval(/*? if >=1.19 {*/Integer.MAX_VALUE/*?} else {*//*20*//*?}*/)
                .fireImmune()
//                .setCustomClientFactory((msg, world) -> new SeatEntity(BuiltInRegistries.ENTITY_TYPE.byId(msg.getTypeId()), world))
                .build(/*? if >=1.21.4 {*//*net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, SeatEntity.ID)*//*?} else {*/SeatEntity.ID.toString()/*?}*/);
        return et;
        //?}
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

    //? if <1.19.3 {
    /*@Override
    public net.minecraft.network.protocol.Packet<?> getAddEntityPacket() {
        return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this);
    }
    *///?}
    private static void ticker(World world) {
        for (cam72cam.mod.entity.Entity entity : world.getEntities(e -> e.internal instanceof SeatEntity, cam72cam.mod.entity.Entity.class)) {
            List<Entity> passengers = entity.internal.getPassengers();
            if (!passengers.isEmpty()) {
                ((SeatEntity) entity.internal).updatePassengerPreTick(passengers.get(0));
            }
        }
    }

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

    public SeatEntity(EntityType type, Level worldIn) {
        super(type, worldIn);
    }

    //? if >=1.21.4 {
    /*@Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }
    *///?}

    @Override
    protected void readAdditionalSaveData(/*? if >=1.21.11 {*//*net.minecraft.world.level.storage.ValueInput input*//*?} else {*/CompoundTag compound/*?}*/) {
        TagCompound data = new TagCompound(/*? if >=1.21.11 {*//*cam72cam.mod.platform.Nbt.read(input)*//*?} else {*/compound/*?}*/);
        parent = data.getUUID("parent");
        passenger = data.getUUID("passenger");
        shouldSit = data.getBoolean("shouldSit");
    }

    @Override
    protected void addAdditionalSaveData(/*? if >=1.21.11 {*//*net.minecraft.world.level.storage.ValueOutput output*//*?} else {*/CompoundTag compound/*?}*/) {
        TagCompound data = new TagCompound(/*? if <1.21.11 {*/compound/*?}*/);
        data.setUUID("parent", parent);
        data.setUUID("passenger", passenger);
        data.setBoolean("shouldSit", shouldSit);
        //? if >=1.21.11
        /*cam72cam.mod.platform.Nbt.write(output, data.internal);*/
    }

    @Override
    //? if >=1.20.5 {
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    //?} else {
    /*protected void defineSynchedData() {
    *///?}

    }

    @Override
    public void tick() {
        ticks ++;
        if (ticks < 5) {
            return;
        }

        if (parent == null) {
            ModCore.debug("No parent, goodbye");
            this.remove(RemovalReason.KILLED);
            return;
        }
        if (passenger == null) {
            ModCore.debug("No passenger, goodbye");
            this.remove(RemovalReason.KILLED);
            return;
        }

        if (getPassengers().isEmpty()) {
            if (this.ticks < 20) {
                if (!hasHadPassenger) {
                    cam72cam.mod.entity.Entity toRide = World.get(level()).getEntity(passenger, cam72cam.mod.entity.Entity.class);
                    if (toRide != null) {
                        ModCore.debug("FORCE RIDER");
                        toRide.internal.startRiding(this, true/*? if >=1.21.11 {*//*, true*//*?}*/);
                        hasHadPassenger = true;
                    }
                }
            } else {
                ModCore.debug("No passengers, goodbye");
                this.remove(RemovalReason.KILLED);
                return;
            }
        }

        if (getParent() == null) {
            if (ticks > 20) {
                ModCore.debug("No parent found, goodbye");
                this.remove(RemovalReason.KILLED);
            }
        }
    }

    public void setup(ModdedEntity moddedEntity, Entity passenger) {
        this.parent = moddedEntity.getUUID();
        this.passenger = passenger.getUUID();
        this.setPos(moddedEntity.getX(), moddedEntity.getY(), moddedEntity.getZ());
    }

    public void moveTo(ModdedEntity moddedEntity) {
        this.parent = moddedEntity.getUUID();
    }

    public cam72cam.mod.entity.Entity getParent() {
        cam72cam.mod.entity.Entity linked = World.get(level()).getEntity(parent, cam72cam.mod.entity.Entity.class);
        if (linked != null && linked.internal instanceof ModdedEntity) {
            return linked;
        }
        return null;
    }

    @Override
    //? if >=1.20.2 {
    public Vec3 getPassengerRidingPosition(Entity entity) {
        return super.getPassengerRidingPosition(entity);
    //?} else {
    /*public double /^? if >=1.16 {^/getPassengersRidingOffset/^?} else {^//^getRideHeight^//^?}^/() {
        return 0;
    *///?}
    }

    /**
     * Also called by the game itself, each time the seat is ticked and for some packets. It would use the position of
     * the seat, which is the middle of the entity.
     */
    @Override
    //? if >=1.20 {
    protected void positionRider(Entity rider, Entity.MoveFunction move) {
    //?} else {
    /*public void positionRider(Entity rider) {
    *///?}
        cam72cam.mod.entity.Entity linked = getParent();
        cam72cam.mod.math.Vec3d pos = linked == null ? null : ((ModdedEntity) linked.internal).calculateRiderWorldPosition(World.get(level()).getEntity(rider));
        if (pos == null) {
            super.positionRider(rider/*? if >=1.20 {*/, move/*?}*/);
        } else {
            //? if >=1.20 {
            move.accept(rider, pos.x, pos.y, pos.z);
            //?} else
            /*rider.setPos(pos.x, pos.y, pos.z);*/
        }
    }

    int lastUpdateTick = -1;
    //@Override
    public final void updatePassengerPreTick(net.minecraft.world.entity.Entity passenger) {
        if (lastUpdateTick != this.ticks) {
            lastUpdateTick = this.ticks;
            cam72cam.mod.entity.Entity linked = World.get(level()).getEntity(parent, cam72cam.mod.entity.Entity.class);
            if (linked != null && linked.internal instanceof ModdedEntity) {
                ((ModdedEntity) linked.internal).updateSeat(this);
            }
        }
    }

    /** Checked by {@link cam72cam.mod.mixin.fabric.MixinLivingEntityRenderer} */
    public boolean shouldRiderSit() {
        return shouldSit;
    }

    @Override
    public final void removePassenger(net.minecraft.world.entity.Entity passenger) {
        cam72cam.mod.entity.Entity linked = World.get(level()).getEntity(parent, cam72cam.mod.entity.Entity.class);
        if (linked != null && linked.internal instanceof ModdedEntity) {
            if (!(passenger instanceof ServerPlayer serverPlayer && serverPlayer.hasDisconnected())) {
                //We want to preserve ModdedEntity's passenger data on player disconnect
                //TODO Does this have bug on dedicated server?
                ((ModdedEntity) linked.internal).removeSeat(this);
            }
            //? if <1.16 {
            /*else {
                // The game takes the seat out of the level, but does not mark it. The entity would keep it forever.
                removed = true;
            }
            *///?}
        }
        super.removePassenger(passenger);
    }


    // See MixinLivingEntity for older versions
    //? if >=1.16 {
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity livingEntity) {
        return livingEntity.position();
    }
    //?}

//    @Override
//    public Packet<ClientGamePacketListener> getAddEntityPacket() {
//        return NetworkHooks.getEntitySpawningPacket(this);
//    }

    public cam72cam.mod.entity.Entity getEntityPassenger() {
        if (!this.isAlive()) {
            return null;
        }
        if (this.getPassengers().size() == 0) {
            return null;
        }
        return World.get(level()).getEntity(getPassengers().get(0));
    }

    @Override
    public CompoundTag writeSpawnData() {
        TagCompound data = new TagCompound();
        data.setUUID("parent", parent);
        data.setUUID("passenger", passenger);
        return data.internal;
    }

    @Override
    public void readSpawnData(CompoundTag additionalData) {
        TagCompound data = new TagCompound(additionalData);
        parent = data.getUUID("parent");
        passenger = data.getUUID("passenger");
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return false;
    }
}
