package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * One thing besides the blocks that is in the way of a body now ({@link Surroundings}).
 *
 * @param entity another creature, a part of a vehicle or a boat; null in a test with none
 * @param boxes where it is: for a dinosaur its movement box, then the front and the rear box of its
 *     trunk
 * @param bounds the box round all of them
 * @param kind what it is for a body that walks forward
 * @param onward where it goes; a solid one counts where it is now
 * @param depth how deep the body lies in it now, in blocks, below 0 beside it: it goes no deeper
 */
record Obstacle(
        @Nullable Entity entity,
        List<AABB> boxes,
        AABB bounds,
        Kind kind,
        Onward onward,
        double depth) {
    /** Two boxes that lie one on the other do not overlap. In blocks. */
    private static final double TOUCH = 1.0E-5;

    /** One that heads at most so far past another one comes at it (a guess). */
    static final double COMES_AT_COS = Math.cos(Math.toRadians(45));

    /** What something is for a body that walks forward. Backward it waits for each creature. */
    enum Kind {
        /** The game stops the body there, and lets it stand on top. */
        SOLID,
        /** The body goes round it. */
        ROUND,
        /** The body walks into it, and the two push each other apart as in vanilla. */
        PUSHED
    }

    Obstacle(@Nullable Entity entity, List<AABB> boxes, Kind kind, Onward onward, double depth) {
        this(entity, boxes, boundsOf(boxes), kind, onward, depth);
    }

    private static AABB boundsOf(List<AABB> boxes) {
        AABB all = boxes.getFirst();
        for (int i = 1; i < boxes.size(); i++) {
            all = all.minmax(boxes.get(i));
        }
        return all;
    }

    boolean isSolid() {
        return this.kind == Kind.SOLID;
    }

    /** Returns whether it is an animal or a player: one that can go away at any time. */
    boolean isCreature() {
        return this.entity instanceof LivingEntity;
    }

    /** Returns how deep a box lies in it after some ticks, in blocks; below 0 the gap beside it. */
    double depthOf(AABB box, double ticks) {
        double x = this.onward.x(ticks);
        double z = this.onward.z(ticks);
        double deepest = Double.NEGATIVE_INFINITY;
        for (AABB part : this.boxes) {
            deepest = Math.max(deepest, depth(box, part, x, z));
        }
        return deepest;
    }

    /** Returns whether a box lies deeper in it than so many blocks after some ticks. */
    boolean isDeeper(AABB box, double ticks, double than) {
        // No part lies deeper than the box round all: most of a crowd is out with one test.
        return depth(box, this.bounds, this.onward.x(ticks), this.onward.z(ticks)) > than
                && this.depthOf(box, ticks) > than;
    }

    /**
     * Returns the ground on which it stands, and over which it goes in the next ticks.
     *
     * @param ahead the way that the animal that makes room needs to turn aside with its whole
     *     trunk, in blocks
     * @param aside half the width of that animal, and some room more, in blocks
     * @param self where that animal is: when it is in the ground already, that goes on so far
     *     behind it that the shortest way out leads to the side, and not back
     */
    TakenWay wayFor(double ticks, double ahead, double aside, Vec3 self) {
        Vec3 front = this.boxes.get(this.boxes.size() > 1 ? 1 : 0).getBottomCenter();
        Vec3 rear = this.boxes.getLast().getBottomCenter();
        double half = 0;
        for (AABB box : this.boxes) {
            half = Math.max(half, box.getXsize() / 2);
        }
        double feet = this.boxes.getFirst().minY;
        Vec3 way = new Vec3(this.onward.x(ticks), 0, this.onward.z(ticks));
        Vec3 heading = way.normalize();
        Vec3 to = front.add(way).add(heading.scale(ahead));
        double width = half + aside;
        double behindSelf = to.subtract(self).dot(heading);
        if (Math.abs(behindSelf) < 2 * width) {
            to = to.add(heading.scale(2 * width - behindSelf));
        }
        Vec3 toSelf = self.subtract(front).horizontal();
        boolean isPassing = toSelf.dot(heading) > COMES_AT_COS * toSelf.length();
        return new TakenWay(
                new Vec3(rear.x, feet, rear.z), new Vec3(to.x, feet, to.z), width, isPassing);
    }

    /** Returns whether it stands. */
    boolean isStanding() {
        return this.onward.isStanding();
    }

    /** Returns how deep a box lies in one of its boxes, in blocks; 0 or less for one outside. */
    static double depth(AABB box, AABB part) {
        return depth(box, part, 0, 0);
    }

    /**
     * How far a box must go to the side to be out of another one that has moved by x and z. One
     * that is above or below lies in no way.
     */
    private static double depth(AABB box, AABB part, double x, double z) {
        if (part.maxY <= box.minY + TOUCH || part.minY >= box.maxY - TOUCH) {
            return Double.NEGATIVE_INFINITY;
        }
        double inX = Math.min(part.maxX + x - box.minX, box.maxX - part.minX - x);
        double inZ = Math.min(part.maxZ + z - box.minZ, box.maxZ - part.minZ - z);
        return Math.min(inX, inZ);
    }
}
