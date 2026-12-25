package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import org.jetbrains.annotations.Nullable;

/**
 * Logs each pair of a herd that stays closer than the hard minimum for longer than it may. It only
 * measures: no test fails by it.
 *
 * <p>It counts as {@link HerdGameTests#checkSpacing} does, so not while one of the two walks
 * through its mates on a fallback path, nor just after ({@link HerdMoveControl#ghostExempt}). A
 * player sees the two inside each other then too, so it adds these ticks up apart.
 */
final class ClosePairLog {
    private static final String PREFIX = "[herd pairs] ";

    private final String scene;
    private final List<Dinosaur> animals;
    private final int ticksAllowed;

    /** By the places of the two in the list, the lower one first; null while they are apart. */
    private final @Nullable Streak[][] streaks;

    /** Whether the two were too near in the last tick, on a fallback path or just after it. */
    private final boolean[][] wereOnPath;

    private int ticks;
    private int longStreaks;
    private int longStreaksAfterPath;
    private int longestTicks;
    private double deepestBlocks;
    private int pairTicksOnPath;

    /**
     * Makes a log that has counted nothing yet.
     *
     * @param scene the name of the scene in each line
     * @param ticksAllowed how long a pair may be too near; a longer time gets a line
     */
    ClosePairLog(String scene, List<Dinosaur> animals, int ticksAllowed) {
        this.scene = scene;
        this.animals = List.copyOf(animals);
        this.ticksAllowed = ticksAllowed;
        this.streaks = new Streak[animals.size()][animals.size()];
        this.wereOnPath = new boolean[animals.size()][animals.size()];
    }

    /** Looks at each pair once. Call it once per tick. */
    void tick(long tick) {
        this.ticks++;
        for (int i = 0; i < this.animals.size(); i++) {
            for (int j = i + 1; j < this.animals.size(); j++) {
                this.look(i, j, tick);
            }
        }
    }

    private void look(int i, int j, long tick) {
        Dinosaur a = this.animals.get(i);
        Dinosaur b = this.animals.get(j);
        double spare = HerdSpacing.spareGapOf(a, b);
        boolean isTooNear = spare < 0;
        boolean isOnPath = HerdGameTests.ghostExempt(a) || HerdGameTests.ghostExempt(b);
        if (!isTooNear || isOnPath) {
            this.end(i, j);
            this.wereOnPath[i][j] = isTooNear;
            this.pairTicksOnPath += isTooNear ? 1 : 0;
            return;
        }
        Streak streak = this.streaks[i][j];
        if (streak == null) {
            streak = new Streak(tick, spare, this.wereOnPath[i][j]);
            this.streaks[i][j] = streak;
        }
        streak.ticks++;
        streak.deepest = Math.min(streak.deepest, spare);
        this.wereOnPath[i][j] = false;
    }

    /** The two are apart again, or one of them is on a path: the count of this time is over. */
    private void end(int i, int j) {
        Streak streak = this.streaks[i][j];
        this.streaks[i][j] = null;
        if (streak == null || streak.ticks <= this.ticksAllowed) {
            return;
        }
        this.longStreaks++;
        this.longStreaksAfterPath += streak.isAfterPath ? 1 : 0;
        this.longestTicks = Math.max(this.longestTicks, streak.ticks);
        this.deepestBlocks = Math.min(this.deepestBlocks, streak.deepest);
        Constants.LOG.info(
                "{}{}: {} and {} were too near for {} ticks from tick {}, {} blocks at first and {}"
                        + " at most, {}",
                PREFIX,
                this.scene,
                this.animals.get(i).getId(),
                this.animals.get(j).getId(),
                streak.ticks,
                streak.firstTick,
                blocks(streak.first),
                blocks(streak.deepest),
                streak.isAfterPath ? "after a fallback path" : "after no fallback path");
    }

    /** Ends each count that still runs, and logs the sums. */
    void finish() {
        for (int i = 0; i < this.animals.size(); i++) {
            for (int j = i + 1; j < this.animals.size(); j++) {
                this.end(i, j);
            }
        }
        Constants.LOG.info(
                "{}{}: {} animals, {} ticks: {} times a pair was too near for over {} ticks ({}"
                        + " after a fallback path), {} ticks and {} blocks at most; {} pair ticks"
                        + " too near on such a path or just after it",
                PREFIX,
                this.scene,
                this.animals.size(),
                this.ticks,
                this.longStreaks,
                this.ticksAllowed,
                this.longStreaksAfterPath,
                this.longestTicks,
                blocks(this.deepestBlocks),
                this.pairTicksOnPath);
    }

    /** How far two are too near, in blocks, as a number above 0. */
    private static String blocks(double spare) {
        return String.format(Locale.ROOT, "%.2f", Math.abs(spare));
    }

    /** The ticks in a row for which one pair is too near. */
    private static final class Streak {
        private final long firstTick;
        private final double first;
        private final boolean isAfterPath;
        private int ticks;
        private double deepest;

        private Streak(long firstTick, double first, boolean isAfterPath) {
            this.firstTick = firstTick;
            this.first = first;
            this.isAfterPath = isAfterPath;
            this.deepest = first;
        }
    }
}
