package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;

/**
 * What a travel test does after its pass. Before F2.2 it passed only when each member was within
 * {@link #OLD_AREA_BLOCKS} of the centre. The herd area of the game is 6 times as large (rule 10),
 * so the pass comes sooner now, and the test would not see any more what the herd does right after
 * a journey. So the scene goes on until all are inside the old area, at most to the time limit of
 * the test, and logs when that was and which pairs stayed too near. None of it fails the test.
 */
final class AfterArrival {
    /**
     * The herd area of the travel tests before F2.2 (9.99 blocks for 20 Gallimimus, at area scale
     * 1). They only log now when all members are inside it.
     */
    private static final double OLD_AREA_BLOCKS = 10D;

    private final String scene;
    private final List<Dinosaur> animals;
    private final int limitTicks;
    private final ClosePairLog pairs;
    private long togetherTick = -1L;

    AfterArrival(String scene, List<Dinosaur> animals, int limitTicks) {
        this.scene = scene;
        this.animals = animals;
        this.limitTicks = limitTicks;
        this.pairs =
                new ClosePairLog(
                        scene + ", after the pass", animals, HerdGameTests.CLOSE_TICKS_LIMIT);
    }

    /** Whether the test has passed, so the scene only logs now. */
    boolean hasBegun() {
        return this.togetherTick >= 0L;
    }

    /** Looks at one tick, the first one at the pass. Returns whether the scene is over. */
    boolean isOver(DinoGroup group, long sinceStart) {
        if (!hasBegun()) {
            this.togetherTick = sinceStart;
        }
        this.pairs.tick(sinceStart);
        double farthest = HerdGameTests.farthestFromCentre(group, this.animals);
        boolean isInOldArea = farthest <= OLD_AREA_BLOCKS;
        if (!isInOldArea && sinceStart < this.limitTicks) {
            return false;
        }
        Constants.LOG.info(
                "[herd tests] {}: passed {} ticks after the start; {} ticks after it the farthest"
                        + " member is {} blocks from the centre, the old limit of {} blocks is {}",
                this.scene,
                this.togetherTick,
                sinceStart,
                String.format(Locale.ROOT, "%.2f", farthest),
                OLD_AREA_BLOCKS,
                isInOldArea ? "met" : "not met");
        this.pairs.finish();
        return true;
    }
}
