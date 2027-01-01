package cam72cam.mod.entity;

import cam72cam.mod.MinecraftClient;
import cam72cam.mod.ModCore;
import cam72cam.mod.entity.boundingbox.BoundingBox;
import cam72cam.mod.entity.boundingbox.IBoundingBox;
import cam72cam.mod.entity.custom.*;
import cam72cam.mod.entity.sync.TagSync;
import cam72cam.mod.item.ClickResult;
import cam72cam.mod.math.Vec3d;
import cam72cam.mod.math.Vec3i;
import cam72cam.mod.net.Packet;
import cam72cam.mod.serialization.*;
import cam72cam.mod.platform.SpawnDataEntity;
import cam72cam.mod.util.SingleCache;
import net.minecraft.entity.Entity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.apache.commons.lang3.tuple.Pair;

import java.util.*;
import java.util.stream.Collectors;

/** Internal class which extends MC's Entity.  Do not use directly */
public class ModdedEntity extends Entity implements SpawnDataEntity {
    // Reference to the entity that this is representing
    private CustomEntity self;

    // Keeps track of where passengers are within this entity
    @TagField(value = "passengers", mapper = PassengerMapper.class)
    private Map<UUID, Vec3d> passengerPositions = new HashMap<>();

    //Data synchronization
    static final TrackedData<Float> PREV_ROLL = DataTracker.registerData(ModdedEntity.class, TrackedDataHandlerRegistry.FLOAT);
    static final TrackedData<Float> ROLL = DataTracker.registerData(ModdedEntity.class, TrackedDataHandlerRegistry.FLOAT);
    //Data storage
    @TagField
    private float roll = 0;
    @TagField
    private float prevRoll = 0;

    // All of the known seats attached to this entity
    private final List<SeatEntity> seats = new ArrayList<>();

    // Registry name of self
    private String type;

    // Views of self that implement different interfaces
    private IWorldData iWorldData;
    private ITickable iTickable;
    private IClickable iClickable;
    private IKillable iKillable;
    private IRidable iRidable;
    private ICollision iCollision;

    private final SingleCache<IBoundingBox, Box> cachedCollisionBB = new SingleCache<>(BoundingBox::from);
    private final SingleCache<IBoundingBox, Box> cachedRenderBB = new SingleCache<>(internal -> {
        Box bb = BoundingBox.from(internal);
        /*
         So why do we wrap this with a new AABB here instead of passing the BB straight through?
         Good question
         Certain mods (like IR) use custom bounding boxes that do some really funky shit to break
         the axis constraint.  We don't care about that when rendering, just want a worst-case sized BB
        */
        return new Box(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ);
    });

    Pair<String, TagCompound> refusedToJoin = null;

    /** Standard forge constructor */
    public ModdedEntity(World world) {
        super(world);

        super.inanimate = true;
    }

    @Override
    protected final void initDataTracker() {
        this.dataTracker.startTracking(ROLL, 0f);
        this.dataTracker.startTracking(PREV_ROLL, 0f);
    }

    /** Setup self if we have not done so already.  This happens during entity data load. */
    protected final void initSelf(String type) {
        if (self == null) {
            this.type = type;
            self = EntityRegistry.create(type, this);

            super.isFireImmune = self.isImmuneToFire();
            super.pushSpeedReduction = self.getCollisionReduction();

            iWorldData = IWorldData.get(self);
            iTickable = ITickable.get(self);
            iClickable = IClickable.get(self);
            iKillable = IKillable.get(self);
            iRidable = IRidable.get(self);
            iCollision = ICollision.get(self);
        }
    }

    /** Registry name of self */
    public String getTypeName() {
        return type;
    }

    public CustomEntity getSelf() {
        return self;
    }

    /* IWorldData */

    /** @see #load */
    @Override
    protected final void readCustomDataFromNbt(NbtCompound compound) {
        load(new TagCompound(compound));
    }

    /**
     * Deserializes data into this, self, and calls self.load.
     * @see IWorldData
     */
    private void load(TagCompound data) {
        String type = data.getString("custom_mob_type");
        if (type == null) {
            // Legacy...
            type = data.getString("id");
        }
        if (type == null) {
            throw new RuntimeException("Invalid entity data: " + data);
        }
        // Setup self construct (if not done so already)
        initSelf(type);

        // Deserialize data into this using annotations
        try {
            TagSerializer.deserialize(data, this);
        } catch (SerializationException e) {
            ModCore.catching(e, "Error during entity load: %s - %s", this, data);
        }
        applySavedVelocity(data);

        if (!this.world.isClient) {
            dataTracker.set(ROLL, this.roll);
            dataTracker.set(PREV_ROLL, this.prevRoll);
        }

        TagCompound selfData = data.get("selfData");
        if (selfData == null) {
            // Old style used to save everything in one giant NBT blob.  New versions save self in a sub tag.
            selfData = data;
        }

        // Deserialize self
        try {
            TagSerializer.deserialize(selfData, self);
        } catch (SerializationException e) {
            ModCore.catching(e, "Error during entity load: %s - %s", self, selfData);
        }
        String error = self.tryJoinWorld();
        if (error != null) {
            refusedToJoin = Pair.of(error, selfData);
        } else {
            iWorldData.load(selfData);
        }
    }

    /** @see #save */
    @Override
    protected final void writeCustomDataToNbt(NbtCompound compound) {
        save(new TagCompound(compound));
    }

    /**
     * Inverse of load
     * @see IWorldData
     * @see #load
     */
    private void save(TagCompound data) {
        data.setString("custom_mob_type", type);
        this.roll = dataTracker.get(ROLL);
        this.prevRoll = dataTracker.get(PREV_ROLL);

        try {
            TagSerializer.serialize(data, this);
        } catch (SerializationException e) {
            ModCore.catching(e, "Error during entity save: %s", this);
        }

        TagCompound selfData;
        if (refusedToJoin == null) {
            selfData = new TagCompound();
            try {
                TagSerializer.serialize(selfData, self);
            } catch (SerializationException e) {
                ModCore.catching(e, "Error during entity save: %s", self);
            }
            iWorldData.save(selfData);
        } else {
            selfData = refusedToJoin.getValue();
        }

        data.set("selfData", selfData);
    }

    /* ISpawnData */

    /** @see #load */
    @Override
    public final void readSpawnData(NbtCompound additionalData) {
        if (cam72cam.mod.world.World.get(world) == null) {
            // This can happen during a sudden disconnect...
            return;
        }
        TagCompound data = new TagCompound(additionalData);
        load(data);
        try {
            self.sync.receive(data.get("sync"));
        } catch (SerializationException e) {
            ModCore.catching(e, "Invalid sync payload %s for %s", data.get("sync"), this);
        }
    }

    @Override
    public final NbtCompound writeSpawnData() {
        TagCompound data = new TagCompound();
        TagCompound sync = new TagCompound();
        try {
            TagSerializer.serialize(sync, getSelf(), TagSync.class);
        } catch (Exception e) {
            ModCore.catching(e);
        }
        data.set("sync", sync);
        save(data);
        // Everything in there may be changed by the entity afterwards, while the packet is still waiting
        return (NbtCompound) data.internal.copy();
    }

    /* ITickable */

    /**
     * Hooks into #ITickable and runs server/client data synchronization.  Also does some seat management.
     *
     * @see ITickable
     */
    @Override
    public final void tick() {
        if (!world.isClient) {
            this.dataTracker.set(PREV_ROLL, this.dataTracker.get(ROLL));
        }
        iTickable.onTick();
        try {
            self.sync.send();
        } catch (SerializationException e) {
            ModCore.catching(e, "Unable to send sync data for %s - %s", this, self.sync);
        }

        if (!seats.isEmpty()) {
            seats.removeAll(seats.stream().filter(x -> x.removed).collect(Collectors.toList()));
            seats.forEach(seat -> seat.updatePosition(x, y, z));
        }
    }

    /* Player Interact */
    /** @see IClickable */
    @Override
    public final boolean interact(PlayerEntity player, Hand hand) {
        return iClickable.onClick(new Player(player), Player.Hand.from(hand)) == ClickResult.ACCEPTED;
    }

    /* Death */

    /** @see IKillable */
    @Override
    public final boolean damage(DamageSource damagesource, float amount) {
        cam72cam.mod.entity.Entity wrapEnt = damagesource.getAttacker() != null ? self.getWorld().getEntity(damagesource.getAttacker()) : null;
        DamageType type;
        if (damagesource.isExplosive()) {
            type = DamageType.EXPLOSION;
        } else if (damagesource.isProjectile()) {
            type = DamageType.PROJECTILE;
        } else if (damagesource.isFire()) {
            type = DamageType.FIRE;
        } else if (damagesource.getMagic()) {
            type = DamageType.MAGIC;
        } else {
            type = DamageType.OTHER;
        }
        iKillable.onDamage(type, wrapEnt, amount, damagesource.bypassesArmor());

        return false;
    }

    /** @see IKillable */
    @Override
    public final void remove() {
        if (!this.removed) {
            super.remove();
            iKillable.onRemoved();
        }
    }

    /* Ridable */
    /** @see IRidable#canFitPassenger */
    @Override
    public boolean canAddPassenger(Entity passenger) {
        return iRidable.canFitPassenger(self.getWorld().getEntity(passenger));
    }

    Vec3d calculateRiderWorldPosition(cam72cam.mod.entity.Entity entity) {
        Vec3d offset = passengerPositions.get(entity.getUUID());
        return offset == null ? null : calculatePassengerPosition(iRidable.getPassengerPosition(entity, offset));
    }

    private final RiderMovement riderMovement = new RiderMovement(this);

    IRidable getRidable() {
        return iRidable;
    }

    RiderMovement getRiderMovement() {
        return riderMovement;
    }

    Vec3d getRiderOffset(UUID rider) {
        return passengerPositions.get(rider);
    }

    void setRiderOffset(UUID rider, Vec3d offset) {
        passengerPositions.put(rider, offset);
    }

    /** Passenger offset from entity center rotated by entity yaw */
    private Vec3d calculatePassengerOffset(cam72cam.mod.entity.Entity passenger) {
        return passenger.getPosition().subtract(self.getPosition()).rotateYaw(self.getRotationYaw());
    }

    /** Rotate offset around entity center by entity yaw and add entity center */
    private Vec3d calculatePassengerPosition(Vec3d offset) {
        return offset.rotateYaw(-self.getRotationYaw()).add(self.getPosition());
    }

    /**
     * Don't actually add passengers to the Entity, add a seat which follows the entity instead.
     *
     * Only functions on the server.
     *
     * @see IRidable#getMountOffset
     */
    @Override
    public final void addPassenger(Entity entity) {
        if (!world.isClient) {
            SeatEntity seat = new SeatEntity(world);
            seat.setup(this, entity);
            cam72cam.mod.entity.Entity passenger = self.getWorld().getEntity(entity);
            passengerPositions.put(entity.getUuid(), iRidable.getMountOffset(passenger, calculatePassengerOffset(passenger)));
            entity.ride(seat);
            //updateSeat(seat); Don't do this here, can cause StackOverflow
            world.spawnEntity(seat);
            new PassengerPositionsPacket(this).sendToObserving(self);
        }
    }

    /**
     * Returns passengers that are riding via seats
     * @see CustomEntity#getPassengers
     */
    List<cam72cam.mod.entity.Entity> getActualPassengers() {
        return seats.stream()
                .map(SeatEntity::getEntityPassenger)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    /**
     * Helper function that updates a seat's position and it's rider's position
     * 
     * @see SeatEntity#updatePassengerPosition 
     */
    void updateSeat(SeatEntity seat) {
        if (!seats.contains(seat)) {
            seats.add(seat);
        }

        cam72cam.mod.entity.Entity passenger = seat.getEntityPassenger();
        if (passenger == null) return;

        Vec3d offset = passengerPositions.get(passenger.getUUID());

        if (!world.isClient) {
            if (offset == null) {
                offset = iRidable.getMountOffset(passenger, calculatePassengerOffset(passenger));
            }
            offset = iRidable.onPassengerUpdate(passenger, offset);
            //Seat may be transported to another parent entity here
            //We don't want the passenger being added back in this case
            if (!seat.getParent().equals(self) || !seat.hasPassenger(passenger.internal)) {
                return;
            }
            passengerPositions.put(passenger.getUUID(), offset);
        } else if (offset != null && MinecraftClient.isReady() && passenger.internal == MinecraftClient.getPlayer().internal) {
            offset = riderMovement.clientTick(passenger, offset, MinecraftClient.getWalkingInput());
            passengerPositions.put(passenger.getUUID(), offset);
        }

        if (offset == null) return;

        Vec3d pos = calculatePassengerPosition(iRidable.getPassengerPosition(passenger, offset));
        Vec3d motion = new Vec3d(velocityX, velocityY, velocityZ);

        passenger.setPosition(pos);
        if (!world.isClient) {
            passenger.setVelocity(motion);
        }

        float delta = yaw - prevYaw;
        passenger.internal.yaw = passenger.internal.yaw + delta;

        seat.shouldSit = iRidable.shouldRiderSit(passenger);

        if (!world.isClient) {
            new PassengerPositionsPacket(this).sendToObserving(self);
        }
    }

    /** @see CustomEntity#isPassenger */
    boolean isPassenger(cam72cam.mod.entity.Entity passenger) {
        return getActualPassengers().stream().anyMatch(p -> p.getUUID().equals(passenger.getUUID()));
    }

    public void moveRiderTo(cam72cam.mod.entity.Entity entity, CustomEntity other) {
        if (other.internal.iRidable.canFitPassenger(entity)) {
            SeatEntity seat = (SeatEntity) entity.internal.getVehicle();
            this.seats.remove(seat);
            seat.moveTo(other.internal);
            other.internal.seats.add(seat);
            Vec3d realPos = calculateRiderWorldPosition(entity);
            if (realPos == null) {
                realPos = entity.getPosition();
            }
            Vec3d offset = realPos.subtract(other.getPosition()).rotateYaw(other.getRotationYaw());
            other.internal.passengerPositions.put(entity.getUUID(), other.internal.iRidable.getMountOffset(entity, offset));
            this.passengerPositions.remove(entity.getUUID());
            this.riderMovement.forget(entity.getUUID());
            if (!world.isClient) {
                new PassengerSeatPacket(other, entity).sendToObserving(self);
                new PassengerPositionsPacket(this).sendToObserving(self);
            }
        }
    }

    /**
     * @see IRidable#onDismountPassenger
     * @see SeatEntity#removePassenger
     */
    void removeSeat(SeatEntity seat) {
        cam72cam.mod.entity.Entity passenger = seat.getEntityPassenger();
        if (passenger != null) {
            Vec3d offset = passengerPositions.get(passenger.getUUID());
            if (offset != null) {
                offset = iRidable.onDismountPassenger(passenger, offset);

                Vec3d pos = calculatePassengerPosition(offset);

                Vec3d adjusted = pos;
                for (int i = 0; i < 6; i++) {
                    if (world.isAir(new Vec3i(adjusted).internal()) && world.isAir(new Vec3i(adjusted).up().internal())) {
                        pos = adjusted;
                        break;
                    }
                    adjusted = adjusted.add(0, 1, 0);
                }
                passenger.setPosition(pos);
            }
            passengerPositions.remove(passenger.getUUID());
            riderMovement.forget(passenger.getUUID());
        }
        seats.remove(seat);
    }

    /** @see CustomEntity#removePassenger */
    void removePassenger(cam72cam.mod.entity.Entity passenger) {
        for (SeatEntity seat : this.seats) {
            cam72cam.mod.entity.Entity seatPass = seat.getEntityPassenger();
            if (seatPass != null && seatPass.getUUID().equals(passenger.getUUID())) {
                passenger.internal.stopRiding();
                break;
            }
        }
    }

    public int getPassengerCount() {
        return seats.size();
    }

    /* ICollision NOTE: set width/height if implementing LivingEntity */
    /** @see #getBoundingBox() */
    @Override
    public Box getBox() {
        return getBoundingBox();
    }

    /**
     * Only generates a new BB object when the underlying self.getCollision() changes
     *
     * @see ICollision
     */
    @Override
    public Box getBoundingBox() {
        if (refusedToJoin != null) {
            // Entity is added to a chunk but not world (yay minecraft)
            return super.getBoundingBox();
        }
        return cachedCollisionBB.get(iCollision.getCollision());
    }

    /**
     * Only generates a new BB object when the underlying self.getCollision() changes
     * TODO provide a way of specifying a render bounding box without a collision bounding box
     * @see ICollision
     */
    @Override
    public Box getVisibilityBoundingBox() {
        return cachedRenderBB.get(iCollision.getCollision());
    }

    /* Hacks */
    /** Needed for right click, probably a forge or MC bug */
    @Override
    public boolean collides() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return self.canBePushed();
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void updateTrackedPositionAndAngles(double x, double y, double z, float yaw, float pitch, int posRotationIncrements, boolean teleport) {
        if (self.allowsDefaultMovement()) {
            super.updateTrackedPositionAndAngles(x, y, z, yaw, pitch, posRotationIncrements, teleport);
        }
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void setVelocityClient(double x, double y, double z) {
        if (self.allowsDefaultMovement()) {
            super.setVelocityClient(x, y, z);
        }
    }

    private void applySavedVelocity(TagCompound data) {
        NbtList vel = data.internal.getList("Motion", 6);
        double x = vel.getDouble(0);
        double y = vel.getDouble(1);
        double z = vel.getDouble(2);
        super.velocityX = x;
        super.velocityY = y;
        super.velocityZ = z;
    }

    @Override
    public String getTranslationKey() {
        return this.type;
    }

    /*
    Passenger helpers
     */

    private static class PassengerMapper implements TagMapper<Map<UUID, Vec3d>> {
        @Override
        public TagAccessor<Map<UUID, Vec3d>> apply(Class<Map<UUID, Vec3d>> type, String fieldName, TagField tag) {
            return new TagAccessor<>(
                (d, o) -> d.setMap(fieldName, o, UUID::toString, (Vec3d pos) -> new TagCompound().setVec3d("pos", pos)),
                d -> d.getMap(fieldName, UUID::fromString, t -> t.getVec3d("pos"))
            );
        }
    }

    public static class PassengerPositionsPacket extends Packet {
        @TagField
        private cam72cam.mod.entity.Entity target;

        @TagField(mapper = PassengerMapper.class)
        private Map<UUID, Vec3d> passengerPositions = new HashMap<>();

        public PassengerPositionsPacket() {}

        public PassengerPositionsPacket(ModdedEntity target) {
            this.target = target.self;
            this.passengerPositions = target.passengerPositions;
        }

        @Override
        public void handle() {
            if (target != null && target.internal instanceof ModdedEntity) {
                ModdedEntity target = (ModdedEntity) this.target.internal;
                target.passengerPositions.forEach((rider, offset) -> {
                    if (target.riderMovement.isPredicted(rider)) {
                        this.passengerPositions.computeIfPresent(rider, (id, older) -> offset);
                    }
                });
                target.passengerPositions = this.passengerPositions;
            }
        }
    }

    public static class PassengerSeatPacket extends Packet {
        @TagField
        private CustomEntity target;
        @TagField
        private cam72cam.mod.entity.Entity rider;

        public PassengerSeatPacket() {}

        public PassengerSeatPacket(CustomEntity target, cam72cam.mod.entity.Entity rider) {
            this.target = target;
            this.rider = rider;
        }


        @Override
        protected void handle() {
            if (target != null && rider != null) {
                target.addPassenger(rider);
            }
        }
    }
}
