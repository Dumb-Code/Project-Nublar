package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.minecraft.world.phys.Vec3;

/**
 * How long an animal has waited at one place of its order for those in its way (F2.2, rule 8). In
 * game it stays in a queue as long as that gets on, and gives a way up at which nothing moves.
 *
 * <p>Plain logic, for the game thread only.
 */
final class QueueWait {
    /** The wait is over after so many ticks in which the queue did not move (a guess). */
    static final int STILL_TICKS = 200;

    /** All waits of one order at one place together last no longer: 60 seconds (a start value). */
    static final int MOST_TICKS = 1200;

    /** One in the way got on when it is so far from where it was, in blocks. */
    private static final double GOT_ON_BLOCKS = 1;

    /** An animal that is nearer than this to where it waited is at that place, in blocks. */
    private static final double SAME_PLACE_BLOCKS = 2;

    /** Where and in which order the animal waited last. */
    private Vec3 place = Vec3.ZERO;

    private int order;

    /** Who was in its way then, and where that one was when the queue moved last. */
    private int otherId;

    private Vec3 otherPlace = Vec3.ZERO;

    /** The ticks of all waits there, and those since the queue moved last. */
    private int ticks;

    private int stillTicks;

    private long countedTime = Long.MIN_VALUE;

    /**
     * Looks who is in the way in a tick of the wait. The queue moved when that is another one than
     * before, or when the same one got on by a block.
     *
     * @param order the number of the order of the animal
     * @param at where the animal is
     * @param otherId the entity id of the one in its way
     * @param otherAt where that one is
     * @return whether the same one got on
     */
    boolean look(int order, Vec3 at, int otherId, Vec3 otherAt) {
        boolean isHere = this.isHere(order, at);
        if (isHere && this.isStill(otherId, otherAt)) {
            return false;
        }
        boolean gotOn = isHere && otherId == this.otherId;
        if (!isHere) {
            this.order = order;
            this.place = at;
            this.ticks = 0;
        }
        this.otherId = otherId;
        this.otherPlace = otherAt;
        this.stillTicks = 0;
        return gotOn;
    }

    /** Counts a tick of the wait. More than one call in a tick counts once. */
    void count(long now) {
        if (this.countedTime != now) {
            this.countedTime = now;
            this.ticks++;
            this.stillTicks++;
        }
    }

    /**
     * Returns whether the animal has waited there for as long as it may, and changes nothing. The
     * parameters are those of {@link #look}.
     */
    boolean isOver(int order, Vec3 at, int otherId, Vec3 otherAt) {
        return this.isHere(order, at)
                && (this.ticks >= MOST_TICKS
                        || (this.stillTicks >= STILL_TICKS && this.isStill(otherId, otherAt)));
    }

    private boolean isHere(int order, Vec3 at) {
        return this.order == order && at.closerThan(this.place, SAME_PLACE_BLOCKS);
    }

    private boolean isStill(int otherId, Vec3 otherAt) {
        return this.otherId == otherId && otherAt.closerThan(this.otherPlace, GOT_ON_BLOCKS);
    }
}
