package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Finds out whether blocks hold an animal, in a herd or alone. Every second tick it adds 2 to the
 * count of a window, and 2 to a second count while the animal tries to get somewhere. After {@value
 * #WINDOW_TICKS} counted ticks with no progress the animal is stuck when it tried for at least a
 * third of them.
 *
 * <p>{@link ProgressMonitor} is another detector with another job: it makes a follower that steers
 * ask for a herd path. This one starts the {@link StuckLadder} of each animal.
 *
 * <p>It reads no world and no animal. One per animal, the server thread only.
 */
final class StuckDetector {
    /** An animal that moves so far gets on, whatever it does. In blocks. */
    static final double PROGRESS_BLOCKS = 2;

    /**
     * The counted ticks after which an animal with no progress is judged, at the least ({@link
     * #windowTicks}).
     */
    static final int WINDOW_TICKS = 60;

    /** The ticks between two looks at the animal; each look counts for all of them. */
    static final int LOOK_TICKS = 2;

    /** An animal that tried for less than one part in so many of the window is not stuck. */
    private static final int TRYING_PART = 3;

    /**
     * An animal that covers this share of the way of its pace gets on, also when that is less than
     * {@link #PROGRESS_BLOCKS} (start value). A Triceratops that grazes comes 1.67 blocks far in
     * the window.
     */
    private static final double PACE_SHARE = 0.5;

    /** What an animal does while the detector looks at it. */
    enum Doing {
        /** It wants to get somewhere. */
        TRIES,
        /** It wants nothing that needs a walk. */
        RESTS,
        /** It stands on purpose, takes a turn on the spot, or waits behind a mate. */
        WAITS,
        /** It swims: the rules of the climb-out own a swimmer that gets no further. */
        SWIMS
    }

    /** What a look at the animal found. */
    enum Report {
        /** The window goes on. */
        NOTHING,
        /** The animal got on, and a new window begins. */
        PROGRESS,
        /** A window ended with no progress, and the animal hardly tried. */
        CALM,
        /** A window ended with no progress, and the animal tried: blocks hold it. */
        STUCK
    }

    private boolean isLookTick;
    private int windowTicks;
    private int tryingTicks;

    /** Where the window began, or null before the first look. */
    private @Nullable Vec3 start;

    /** Goes on by one tick. Returns whether the animal is looked at in it: call {@link #look}. */
    boolean isDue() {
        this.isLookTick = !this.isLookTick;
        return this.isLookTick;
    }

    /**
     * Returns the way after which an animal has got on: {@link #PROGRESS_BLOCKS}, but at most half
     * of what its pace gives in {@link #WINDOW_TICKS}. That holds for a slow animal with a longer
     * window too ({@link #windowTicks}), so it rather counts as getting on than as stuck. No pace
     * counts as less than the slowest walk, so an animal that brakes for a tick has not got on.
     *
     * @param pace the ground speed that the animal wants for its walk, in blocks per tick
     */
    static double progressBlocks(double pace) {
        double walk = Math.max(pace, GroundSpeed.MIN_WALK_BLOCKS_PER_TICK);
        return Math.min(PROGRESS_BLOCKS, walk * WINDOW_TICKS * PACE_SHARE);
    }

    /**
     * Returns the counted ticks of the window of an animal: {@link #WINDOW_TICKS}, and more for one
     * that walks as slowly as a Triceratops or a Brachiosaurus ({@link
     * ProgressMonitor#windowTicks}). Such a one needs half of the ticks to get to its pace.
     *
     * @param attribute the {@code MOVEMENT_SPEED} of the animal
     */
    static int windowTicks(double attribute) {
        return Math.max(WINDOW_TICKS, ProgressMonitor.windowTicks(attribute));
    }

    /**
     * Looks at the animal, once per {@value #LOOK_TICKS} ticks. An animal that waits or swims adds
     * to no count, and keeps the counts that it has.
     *
     * @param place where the animal is
     * @param pace the ground speed that it wants for its walk, in blocks per tick
     * @param windowLength the counted ticks of its window ({@link #windowTicks})
     * @param doing what it does
     */
    Report look(Vec3 place, double pace, int windowLength, Doing doing) {
        if (this.start == null) {
            this.restart(place);
        }
        if (this.hasGotOn(place, pace)) {
            this.restart(place);
            return Report.PROGRESS;
        }
        if (doing == Doing.WAITS || doing == Doing.SWIMS) {
            return Report.NOTHING;
        }

        this.windowTicks += LOOK_TICKS;
        if (doing == Doing.TRIES) {
            this.tryingTicks += LOOK_TICKS;
        }
        if (this.windowTicks < windowLength) {
            return Report.NOTHING;
        }
        boolean isStuck = this.tryingTicks * TRYING_PART >= this.windowTicks;
        this.restart(place);
        return isStuck ? Report.STUCK : Report.CALM;
    }

    /**
     * Whether the animal has got on since its window began, by {@link #progressBlocks}.
     *
     * @param place where the animal is
     * @param pace the ground speed that it wants for its walk, in blocks per tick
     */
    boolean hasGotOn(Vec3 place, double pace) {
        double progress = progressBlocks(pace);
        return this.start != null && place.distanceToSqr(this.start) >= progress * progress;
    }

    /** Begins a new window at a place. */
    void restart(Vec3 place) {
        this.start = place;
        this.windowTicks = 0;
        this.tryingTicks = 0;
    }
}
