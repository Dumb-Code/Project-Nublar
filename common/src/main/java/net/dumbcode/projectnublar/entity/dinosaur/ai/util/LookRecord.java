package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.ai.WalkCount;
import org.jetbrains.annotations.Nullable;

/**
 * What the last look of a {@link CurveLook} did, and the most work of a look since the record is
 * on: for the Debug Stick and the tests.
 */
final class LookRecord {
    private final List<Refusal> refusals = new ArrayList<>();

    /** Hears each refusal as text; null for none. */
    private final @Nullable Consumer<String> listener;

    private int ticks;
    private int plays;
    private int intervals;
    private long boxesBefore;
    private long boxes;

    /** What {@link WalkCount} knows of this look: one that refuses what it found goes on. */
    private int countedTicks;

    private int countedIntervals;
    private long countedBoxes;
    private int worstTicks;
    private int worstIntervals;
    private long worstBoxes;

    LookRecord(@Nullable Consumer<String> listener) {
        this.listener = listener;
    }

    /** Notes a refusal. */
    void add(Refusal refusal) {
        this.refusals.add(refusal);
        if (this.listener != null) {
            this.listener.accept(refusal.toString());
        }
    }

    void countTick() {
        this.ticks++;
    }

    void countPlay(int ticks) {
        this.plays++;
        WalkCount.addPlayedTicks(ticks);
    }

    void countIntervals(int count) {
        this.intervals += count;
        WalkCount.addIntervals(count);
    }

    /** Begins the record of a look. */
    void start(long boxTests) {
        this.refusals.clear();
        this.ticks = 0;
        this.plays = 0;
        this.intervals = 0;
        this.boxesBefore = boxTests;
        this.countedTicks = 0;
        this.countedIntervals = 0;
        this.countedBoxes = 0;
    }

    /** Ends the record of a look, or of its part up to a way that the planner may refuse. */
    void finish(long boxTests) {
        this.boxes = boxTests - this.boxesBefore;
        this.worstTicks = Math.max(this.worstTicks, this.ticks);
        this.worstIntervals = Math.max(this.worstIntervals, this.intervals);
        this.worstBoxes = Math.max(this.worstBoxes, this.boxes);
        WalkCount.addLook(
                this.ticks - this.countedTicks,
                this.intervals - this.countedIntervals,
                this.boxes - this.countedBoxes);
        this.countedTicks = this.ticks;
        this.countedIntervals = this.intervals;
        this.countedBoxes = this.boxes;
    }

    /** Returns why the last look refused its candidates, in the order of the tests. */
    List<Refusal> refusals() {
        return List.copyOf(this.refusals);
    }

    /** Returns the ticks of the last look. */
    int ticks() {
        return this.ticks;
    }

    /** Returns the most ticks of a look. */
    int worstTicks() {
        return this.worstTicks;
    }

    /** Returns the most interval tests of a look. */
    int worstIntervals() {
        return this.worstIntervals;
    }

    /** Returns the numbers and the refusals as text. */
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        text.append("Look: ").append(this.ticks).append(" ticks, ");
        text.append(this.plays).append(" curves, ");
        text.append(this.intervals).append(" intervals, ");
        text.append(this.boxes).append(" boxes; worst ");
        text.append(this.worstTicks).append(" ticks, ");
        text.append(this.worstIntervals).append(" intervals, ");
        text.append(this.worstBoxes).append(" boxes");
        for (Refusal refusal : this.refusals) {
            text.append('\n').append(refusal);
        }
        return text.toString();
    }

    /**
     * Why a look refused a way.
     *
     * @param place the index of its place in the path
     * @param speed the speed of its curve, in blocks per tick
     * @param runUp the straight way before the curve, in blocks
     * @param margin the room of the test, in blocks
     * @param reason the reason
     * @param x where it was refused
     * @param z where it was refused
     */
    record Refusal(
            int place,
            double speed,
            double runUp,
            double margin,
            Reason reason,
            double x,
            double z) {
        /** The kind of a refusal. */
        enum Reason {
            /** The smallest circle does not lead there. */
            NO_CURVE,
            /** The body does not fit at a step of the curve. */
            NOT_FREE,
            /** The way does not go on behind the pass point, or its jump has no free flight. */
            NO_WAY_ON,
            /** A lab hatchling may not aim there. */
            NOT_AT_HOME
        }

        @Override
        public String toString() {
            return String.format(
                    Locale.ROOT,
                    "place %d at %.3f b/t behind %.2f, room %.1f: %s at %.2f, %.2f",
                    this.place,
                    this.speed,
                    this.runUp,
                    this.margin,
                    this.reason,
                    this.x,
                    this.z);
        }
    }
}
