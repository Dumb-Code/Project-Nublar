package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * The state of one order of an animal: its tries, its progress and its closed ways (F2.2, rules 2
 * and 7). An order is the walk to one goal. It lasts through refused searches, detours, new paths
 * and move operations, and it ends in {@link Answer#ARRIVED} or {@link Answer#NO_WAY}.
 *
 * <p>The tries come back only for progress, so an order cannot last for ever. Progress is a full
 * block nearer to the goal than at the last award, made by the animal's own walking.
 *
 * <p>One per animal. For the game thread only.
 */
public final class OrderProgress {

    /** The tries of an order: a new path, a step aside, a snap to a free spot (design, rule 7). */
    private static final int TRIES = 3;

    /** So long after its last progress an order is overdue, in ticks (task W9, a guess). */
    private static final int OVERDUE_TICKS = 100;

    /** Progress is so much nearer to the goal, by so much own way, in blocks (design, rule 7). */
    private static final double AWARD_BLOCKS = 1;

    /** Ten steps of a tenth of a block make a block, whatever their sum rounds to. */
    private static final double ROUNDING = 1.0E-6;

    /** The headings by which a first step is closed. */
    private static final int HEADINGS = 8;

    private final List<Closure> closures = new ArrayList<>();

    /** The corners at which the animal backed out in this order. */
    private final List<BlockPos> backOuts = new ArrayList<>();

    private Answer answer = Answer.NONE;
    private @Nullable Object owner;
    private @Nullable Object kind;
    private @Nullable BlockPos goal;

    /** Whether the walk was broken off. The same goal takes the order up again. */
    private boolean isBrokenOff;

    /** Counts the orders, so that a reader sees a new one. */
    private int order;

    private int triesLeft;

    /** The way left at the last award, in blocks; infinite before the first look at it. */
    private double awardedWay;

    /** The way that the animal walked since the last award, in blocks. */
    private double walkedBlocks;

    /** Game time from which the order is overdue. A tick that does not count moves it on. */
    private long overdueTime;

    /** The last tick that did not count, and the last one of a pause. */
    private long heldTime;

    private long pausedTime;

    /** The last tick in which this order was asked about. */
    private long lastTime;

    /** The granted ticks that are left. Only a tick in which the animal moves uses one. */
    private int grantedTicks;

    private boolean isTimeGranted;
    private boolean isBackOutUsed;

    /** The present heading of the body, one of 8. */
    private int heading;

    /** Makes the state of an animal with no order. */
    public OrderProgress() {}

    /** What an order says to the behaviour that gave it. */
    public enum Answer {
        /** There is no order. */
        NONE,
        /** The animal is on its way. */
        WALKING,
        /** The clock stands: a refused search, a wait for another animal, an act on purpose. */
        WAITING,
        /** The animal is there. */
        ARRIVED,
        /** Every try is used up. */
        NO_WAY
    }

    /**
     * A way that failed: from a path cell through a corner to the next cell.
     *
     * <p>A closure closes the way from its cell, and also the first step of a path that begins at
     * the corner, for a body with the same heading. A body that failed at a corner stands there, so
     * its next search begins there and knows nothing of the cell that it came from.
     *
     * @param from the cell before the corner; null for a first step, which only the heading names
     * @param heading the heading of the body when it failed, by {@link #headingOf}; -1 when the
     *     first step stays open
     * @param corner the cell of the corner
     * @param to the cell after it; null for the last step, to the goal
     * @param tested the space that the failed tries read
     */
    public record Closure(
            @Nullable BlockPos from,
            int heading,
            BlockPos corner,
            @Nullable BlockPos to,
            AABB tested) {

        /** Checks that the corner and the tested space are there. */
        public Closure {
            Objects.requireNonNull(corner, "corner");
            Objects.requireNonNull(tested, "tested");
        }

        private boolean closes(
                @Nullable BlockPos from, int heading, BlockPos corner, @Nullable BlockPos to) {
            boolean isSameStart = from == null ? this.heading == heading : from.equals(this.from);
            return isSameStart && this.corner.equals(corner) && Objects.equals(this.to, to);
        }
    }

    // The order.

    /**
     * Begins an order, or goes on with the present one. The same goal within 1 block of the last
     * one on each axis goes on with its progress, its closed ways and its tries, also when the walk
     * was broken off meanwhile. Any other goal starts new, and so does each goal after an arrival
     * or a refusal.
     *
     * @param owner the walk target
     * @param kind the kind of goal for the failure record, or null
     * @param goal the true goal
     * @param now the game time
     */
    public void begin(Object owner, @Nullable Object kind, BlockPos goal, long now) {
        boolean goesOn =
                (this.isRunning() || this.isBrokenOff)
                        && this.goal != null
                        && this.goal.distChessboard(goal) <= 1;
        this.owner = Objects.requireNonNull(owner, "owner");
        this.kind = kind;
        this.goal = goal.immutable();
        if (!goesOn) {
            this.startNew(now);
        } else if (this.isBrokenOff) {
            // The time between the two walks does not count.
            this.overdueTime += Math.max(0, now - this.lastTime);
        }
        if (!this.isRunning()) {
            this.answer = Answer.WALKING;
        }
        this.isBrokenOff = false;
        this.lastTime = now;
    }

    private void startNew(long now) {
        this.order++;
        this.answer = Answer.WALKING;
        this.closures.clear();
        this.backOuts.clear();
        this.grantedTicks = 0;
        this.heldTime = Long.MIN_VALUE;
        this.pausedTime = Long.MIN_VALUE;
        this.award(Double.POSITIVE_INFINITY, now);
    }

    /**
     * Ends the walk. {@link Answer#ARRIVED} and {@link Answer#NO_WAY} end the order and open its
     * closed ways. {@link Answer#NONE} breaks the walk off: a new walk to the same goal takes the
     * order up again.
     *
     * @param answer the answer that stands from now on
     * @throws IllegalArgumentException for {@link Answer#WALKING} and {@link Answer#WAITING}
     */
    public void end(Answer answer) {
        if (answer == Answer.WALKING || answer == Answer.WAITING) {
            throw new IllegalArgumentException("An order does not end with " + answer);
        }
        if (answer == Answer.NONE) {
            this.isBrokenOff |= this.isRunning();
        } else {
            this.isBrokenOff = false;
            this.closures.clear();
            this.backOuts.clear();
        }
        this.answer = answer;
    }

    /** Returns what the order says now. */
    public Answer answer() {
        return this.answer;
    }

    /** Returns the walk target of the last order; null before the first one. */
    public @Nullable Object owner() {
        return this.owner;
    }

    /** Returns the kind of goal of the last order. The failure record reads it at NO_WAY only. */
    public @Nullable Object kind() {
        return this.kind;
    }

    /** Returns the number of the order. It changes when a new one starts, not when one goes on. */
    int order() {
        return this.order;
    }

    private boolean isRunning() {
        return this.answer == Answer.WALKING || this.answer == Answer.WAITING;
    }

    // Progress and tries.

    /**
     * Tells the order how far its animal is, once per tick. It awards progress, and gives the tries
     * back, after a full block nearer than at the last award that the animal walked itself. The way
     * that it walked backward counts as none.
     *
     * @param blocks the way left to the goal, in blocks
     * @param controlledBlocks the signed way that the body made by its own power in the last tick
     * @param now the game time
     */
    public void noteWayLeft(double blocks, double controlledBlocks, long now) {
        if (!this.isRunning()) {
            return;
        }
        this.lastTime = now;
        if (now != this.pausedTime) {
            this.answer = Answer.WALKING;
        }
        if (controlledBlocks != 0 && this.grantedTicks > 0) {
            this.grantedTicks--;
            this.hold(now);
        }

        if (this.awardedWay == Double.POSITIVE_INFINITY) {
            this.awardedWay = blocks;
            return;
        }
        this.walkedBlocks += Math.max(0, controlledBlocks);
        if (blocks <= this.awardedWay - AWARD_BLOCKS + ROUNDING
                && this.walkedBlocks >= AWARD_BLOCKS - ROUNDING) {
            this.award(blocks, now);
        }
    }

    private void award(double wayLeft, long now) {
        this.awardedWay = wayLeft;
        this.walkedBlocks = 0;
        this.triesLeft = TRIES;
        this.overdueTime = now + OVERDUE_TICKS;
        this.isTimeGranted = false;
        this.isBackOutUsed = false;
    }

    /**
     * Uses a try, and gives it its own time.
     *
     * @param now the game time
     * @return false when no try was left
     */
    public boolean useTry(long now) {
        this.lastTime = now;
        if (this.triesLeft == 0) {
            return false;
        }
        this.triesLeft--;
        this.overdueTime = now + OVERDUE_TICKS;
        return true;
    }

    /** Returns the tries that are left, 3 to 0. */
    public int triesLeft() {
        return this.triesLeft;
    }

    /**
     * Returns whether the order had no progress for {@value #OVERDUE_TICKS} ticks that count.
     *
     * @param now the game time
     */
    public boolean isOverdue(long now) {
        return this.isRunning() && now >= this.overdueTime;
    }

    /**
     * Lets the clock stand for this tick. Call it in each tick of a refused search, of an admitted
     * wait for another animal or of an act on purpose. More than one call in a tick counts once.
     *
     * @param now the game time
     */
    public void pause(long now) {
        if (!this.isRunning()) {
            return;
        }
        this.lastTime = now;
        this.pausedTime = now;
        this.answer = Answer.WAITING;
        this.hold(now);
    }

    private void hold(long now) {
        if (this.heldTime != now) {
            this.heldTime = now;
            this.overdueTime++;
        }
    }

    /**
     * Gives a checked turn or a way back its worked-out time, once per award. Only the ticks in
     * which the animal moves by its own power use it: one that stands has no more time than before.
     *
     * @param ticks the worked-out ticks
     * @param now the game time
     * @return false when this award had its time already: then the turn uses a try
     */
    public boolean grantTime(int ticks, long now) {
        this.lastTime = now;
        if (this.isTimeGranted) {
            return false;
        }
        this.isTimeGranted = true;
        this.grantedTicks = Math.max(this.grantedTicks, ticks);
        return true;
    }

    /**
     * Asks to back out of a turn that has no way forward: once per award, and never twice in one
     * order for the same corner. The way back and its exit forward are one operation, so an award
     * inside it permits no second one for that turn.
     *
     * @param corner the corner of the turn
     * @return whether the animal may back out
     */
    public boolean beginBackOut(BlockPos corner) {
        if (this.isBackOutUsed || this.backOuts.contains(corner)) {
            return false;
        }
        this.isBackOutUsed = true;
        this.backOuts.add(corner.immutable());
        return true;
    }

    // The closed ways.

    /**
     * Returns the number of the heading of a body, 0 to 7: 0 looks to +z, and it grows clockwise.
     *
     * @param yaw the yaw of the body, in radians
     */
    public static int headingOf(double yaw) {
        return Math.floorMod(Math.round(yaw * HEADINGS / (2 * Math.PI)), HEADINGS);
    }

    /**
     * Tells the order how the body faces now. {@link #allows} asks by it for the first step.
     *
     * @param heading the heading, by {@link #headingOf}
     */
    void noteHeading(int heading) {
        this.heading = heading;
    }

    /**
     * Closes a way for this order. It stays closed until a block changes in its tested space or the
     * order ends, however many others are closed.
     *
     * @param closure the way
     */
    public void close(Closure closure) {
        if (!this.closures.contains(closure)) {
            this.closures.add(closure);
        }
    }

    /**
     * Returns whether a way is closed.
     *
     * @param from the cell before the corner; null for the first step of a path
     * @param heading the heading of the body, by {@link #headingOf}; it counts for a first step
     * @param corner the cell of the corner
     * @param to the cell after it; null for the last step, to the goal
     */
    public boolean isClosed(
            @Nullable BlockPos from, int heading, BlockPos corner, @Nullable BlockPos to) {
        for (Closure closure : this.closures) {
            if (closure.closes(from, heading, corner, to)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether a way through a corner is closed, from any side.
     *
     * @param corner the cell of the corner
     */
    public boolean hasClosureAt(BlockPos corner) {
        for (Closure closure : this.closures) {
            if (closure.corner.equals(corner)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether the rest of a path holds no closed way. The two places before the index count
     * too: they are the approach by which the rest was found. So does the first step, from the
     * heading of {@link #noteHeading}, and the last one to the goal.
     *
     * @param path the path
     * @param fromIndex the index of the next place of the path
     */
    public boolean allows(Path path, int fromIndex) {
        if (this.closures.isEmpty()) {
            return true;
        }
        int first = Math.max(fromIndex - 1, 0);
        for (int i = first; i < path.getNodeCount(); i++) {
            BlockPos corner = path.getNodePos(i);
            BlockPos to = i + 1 < path.getNodeCount() ? path.getNodePos(i + 1) : null;
            if ((i == first && this.isClosed(null, this.heading, corner, to))
                    || (i > 0 && this.isClosed(path.getNodePos(i - 1), this.heading, corner, to))) {
                return false;
            }
        }
        return true;
    }

    /**
     * Opens each closed way whose tested space holds a changed block. It gives no tries back.
     *
     * @param pos the changed block
     */
    public void noteChange(BlockPos pos) {
        this.closures.removeIf(closure -> closure.tested.intersects(pos));
    }
}
