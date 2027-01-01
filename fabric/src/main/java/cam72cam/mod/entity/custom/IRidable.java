package cam72cam.mod.entity.custom;

import cam72cam.mod.entity.Entity;
import cam72cam.mod.math.Vec3d;

public interface IRidable {
    IRidable NOP = new IRidable() {
        @Override
        public boolean canFitPassenger(Entity passenger) {
            return false;
        }

        @Override
        public boolean shouldRiderSit(Entity passenger) {
            return false;
        }

        @Override
        public Vec3d getMountOffset(Entity passenger, Vec3d offset) {
            return Vec3d.ZERO;
        }

        @Override
        public Vec3d onPassengerUpdate(Entity passenger, Vec3d offset) {
            return Vec3d.ZERO;
        }

        @Override
        public Vec3d onDismountPassenger(Entity passenger, Vec3d offset) {
            return Vec3d.ZERO;
        }
    };

    static IRidable get(Object o) {
        if (o instanceof IRidable) {
            return (IRidable) o;
        }
        return NOP;
    }

    /** Called before riding is allowed */
    boolean canFitPassenger(Entity passenger);

    /** Allows player animation to be set to sitting (WARNING: not supported on all versions) */
    boolean shouldRiderSit(Entity passenger);

    /** Rider position offset from center of entity */
    Vec3d getMountOffset(Entity passenger, Vec3d offset);

    /** Called per passenger per tick on the server */
    Vec3d onPassengerUpdate(Entity passenger, Vec3d offset);

    /**
     * Where the rider really is, relative to the center of the entity. Both sides work it out on their own, so that
     * riders follow the entity that is displayed there, not the one on the server.
     *
     * @param offset as returned by the other methods
     */
    default Vec3d getPassengerPosition(Entity passenger, Vec3d offset) {
        return offset;
    }

    /**
     * Walks around in the entity. Both sides have to come to the same result: The client moves its own player at once,
     * the server checks the way afterwards.
     *
     * @param movement relative to the entity
     */
    default Vec3d movePassenger(Entity passenger, Vec3d offset, Vec3d movement) {
        return offset;
    }

    /** Called on the server when a player has walked, or tries to do that against an obstacle. May move it to another entity. */
    default void onPassengerMoved(Entity passenger, Vec3d offset, Vec3d movement) {
    }

    /** Calculate offset from center of entity during dismount */
    Vec3d onDismountPassenger(Entity passenger, Vec3d offset);
}
