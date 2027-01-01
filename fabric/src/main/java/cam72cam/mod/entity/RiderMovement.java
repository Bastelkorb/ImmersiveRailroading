package cam72cam.mod.entity;

import cam72cam.mod.math.Vec3d;
import cam72cam.mod.net.Packet;
import cam72cam.mod.net.PacketDirection;
import cam72cam.mod.serialization.TagField;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Players walk around in the entity that they ride like they do outside: The client moves its own player right away and
 * tells the server, which goes the same way and only answers if it ends up somewhere else.
 */
public class RiderMovement {
    /** What a sprinting player walks in a tick */
    private static final double MAX_SPEED = 0.4;
    /** How long a player may have been without a connection and still get to where it is on its own screen */
    private static final int MAX_TICKS = 100;
    /** The server takes the position of the client if it is this close to its own */
    private static final double TOLERANCE = 0.01;

    private static int lastVersion = 0;

    private final ModdedEntity entity;
    /**
     * Changes each time the server places a rider. Movements that were made before the client knew about it do not count.
     * On the client only for its own player.
     */
    private final Map<UUID, Integer> versions = new HashMap<>();
    /** When riders have made their last step, in ticks of the real time as a slow server does not slow down its players */
    private final Map<UUID, Double> lastSteps = new HashMap<>();
    private int ticksUntilRequest = 0;

    RiderMovement(ModdedEntity entity) {
        this.entity = entity;
    }

    public static void register() {
        Packet.register(MovePacket::new, PacketDirection.ClientToServer);
        Packet.register(PlacePacket::new, PacketDirection.ServerToClient);
    }

    /** The client moves this rider on its own, positions from the server are older */
    boolean isPredicted(UUID rider) {
        return versions.containsKey(rider);
    }

    void forget(UUID rider) {
        versions.remove(rider);
        lastSteps.remove(rider);
    }

    /**
     * Once per tick for the own player
     * @param input where the player wants to go, relative to the direction it looks to
     */
    Vec3d clientTick(Entity rider, Vec3d offset, Vec3d input) {
        Integer version = versions.get(rider.getUUID());
        if (version == null) {
            if (ticksUntilRequest-- <= 0) {
                ticksUntilRequest = 20;
                new MovePacket(entity.getSelf(), -1, offset, Vec3d.ZERO).sendToServer();
            }
            return offset;
        }
        if (input.length() < 0.01) {
            return offset;
        }
        Vec3d movement = new Vec3d(input.x, 0, input.z).rotateYaw(entity.getSelf().getRotationYaw() - rider.getRotationYawHead());
        offset = entity.getRidable().movePassenger(rider, offset, movement);
        new MovePacket(entity.getSelf(), version, offset, movement).sendToServer();
        return offset;
    }

    /** Tells a player where it is */
    private void place(Player rider, Vec3d offset) {
        int version = ++lastVersion;
        versions.put(rider.getUUID(), version);
        new PlacePacket(entity.getSelf(), version, offset).sendToPlayer(rider);
    }

    private void moved(Player rider, int version, Vec3d target, Vec3d movement) {
        Vec3d offset = entity.getRiderOffset(rider.getUUID());
        if (offset == null || rider.getRiding() != entity.getSelf()) {
            // Has left in the meantime
            return;
        }
        Integer current = versions.get(rider.getUUID());
        if (current == null || version != current) {
            if (version == -1) {
                place(rider, offset);
            }
            return;
        }
        double now = System.nanoTime() / 50e6;
        // Packets do not arrive as regularly as they are sent, and no clock is exact
        double step = Math.max(lastSteps.getOrDefault(rider.getUUID(), 0D), now - MAX_TICKS) + 0.95;
        if (step > now + 5 || !isValid(target) || !isValid(movement) || movement.length() > MAX_SPEED * 1.5) {
            place(rider, offset);
            return;
        }
        lastSteps.put(rider.getUUID(), step);

        Vec3d result = entity.getRidable().movePassenger(rider, offset, movement);
        entity.setRiderOffset(rider.getUUID(), result);
        if (result.distanceTo(target) > TOLERANCE) {
            place(rider, result);
        }
        entity.getRidable().onPassengerMoved(rider, result, movement);
    }

    private static boolean isValid(Vec3d vec) {
        return vec != null && Double.isFinite(vec.x) && Double.isFinite(vec.y) && Double.isFinite(vec.z);
    }

    /** A step of the player of a client. Without a valid version it only asks where it is. */
    public static class MovePacket extends Packet {
        @TagField
        private CustomEntity target;
        @TagField
        private int version;
        @TagField
        private Vec3d offset;
        @TagField
        private Vec3d movement;

        public MovePacket() {}

        private MovePacket(CustomEntity target, int version, Vec3d offset, Vec3d movement) {
            this.target = target;
            this.version = version;
            this.offset = offset;
            this.movement = movement;
        }

        @Override
        protected void handle() {
            if (target != null) {
                target.internal.getRiderMovement().moved(getPlayer(), version, offset, movement);
            }
        }
    }

    /** Where the server has placed the player of a client */
    public static class PlacePacket extends Packet {
        @TagField
        private CustomEntity target;
        @TagField
        private int version;
        @TagField
        private Vec3d offset;

        public PlacePacket() {}

        private PlacePacket(CustomEntity target, int version, Vec3d offset) {
            this.target = target;
            this.version = version;
            this.offset = offset;
        }

        @Override
        protected void handle() {
            if (target != null) {
                target.internal.getRiderMovement().versions.put(getPlayer().getUUID(), version);
                target.internal.setRiderOffset(getPlayer().getUUID(), offset);
            }
        }
    }
}
