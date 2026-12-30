package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The ground that another body has or will go over soon: the searches of an animal that makes room
 * for it lead round it ({@link Meetings}). It is a straight strip with round ends.
 *
 * @param from the one end of its middle line
 * @param to the other end
 * @param half how far beside that line the middle of the animal would still touch the body, in
 *     blocks
 * @param isPassing whether the body comes at the animal, so that it has gone by when the animal
 *     walks over that ground
 */
record TakenWay(Vec3 from, Vec3 to, double half, boolean isPassing) {
    /** A place this far above or below the line is on another floor, in blocks. */
    private static final double FLOOR_BLOCKS = 2;

    /** Returns whether an animal with the middle of its feet at a place would touch the body. */
    boolean holds(double x, double y, double z) {
        double wayX = this.to.x - this.from.x;
        double wayZ = this.to.z - this.from.z;
        double lengthSqr = wayX * wayX + wayZ * wayZ;
        double share =
                lengthSqr == 0
                        ? 0
                        : ((x - this.from.x) * wayX + (z - this.from.z) * wayZ) / lengthSqr;
        double along = Mth.clamp(share, 0, 1);
        return Math.abs(y - this.from.y) <= FLOOR_BLOCKS
                && Math.hypot(this.from.x + along * wayX - x, this.from.z + along * wayZ - z)
                        < this.half;
    }
}
