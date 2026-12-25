package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdSpacing;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * The graze spots of the followers in {@link HerdGameTests#smallLeaderMovesKeepGraze}. It finds out
 * by itself why a follower gives a spot up early, from where the animals are, and allows two
 * reasons: the follower gets no nearer to the spot, or a mate stands on it. The second is as good
 * as the first, but it names the cause. For any other reason the test fails at once, and so it does
 * when the herd area has moved away from the spot: that is what the small moves of the leader must
 * not do.
 */
final class SpotWatch {
    /**
     * A follower may change its spot only after holding it this long
     * (GrazeSchedule.STAY_MIN_TICKS).
     */
    private static final int SPOT_STAY_MIN_TICKS = 600;

    /** So many of the 19 followers may give a spot up earlier, each for one of the two reasons. */
    private static final int EARLY_SPOT_CHANGES = 2;

    /** A follower this near to its spot has reached it ({@code GrazeFollow.SPOT_TOLERANCE}). */
    private static final double AT_SPOT_BLOCKS = 1.5D;

    /**
     * The herd calls a follower stuck that has not come 0.5 blocks nearer to its spot in 40 ticks
     * ({@code ProgressMonitor}), and so does the scene. The rest is the way of two ticks: the scene
     * and the herd look at another moment of the tick.
     */
    private static final double NEARER_BLOCKS = 0.5D + 0.1D;

    private static final int STUCK_TICKS = 40;

    /** Two trunks side by side at the hard minimum are this far apart, middle to middle. */
    private static final double MATE_ON_SPOT_BLOCKS = 1.8D;

    private final List<Dinosaur> animals;

    /** The spot of each animal; null for one without a spot, and for the leader. */
    private final @Nullable HeldSpot[] held;

    private final List<String> early = new ArrayList<>();

    SpotWatch(List<Dinosaur> animals) {
        this.animals = animals;
        this.held = new HeldSpot[animals.size()];
    }

    /**
     * Looks at the spots of this tick.
     *
     * @param isCounting whether a spot given up now counts: the leader has begun its moves
     * @return the number of followers that hold a spot
     */
    int update(
            GameTestHelper helper,
            DinoGroup group,
            Dinosaur leader,
            long tick,
            boolean isCounting) {
        int holders = 0;
        for (int i = 0; i < this.animals.size(); i++) {
            Dinosaur animal = this.animals.get(i);
            if (animal == leader) {
                continue;
            }
            double x = group.spotX(animal.getUUID());
            double z = group.spotZ(animal.getUUID());
            HeldSpot spot = this.held[i];
            if (spot != null && !spot.isAt(x, z)) {
                if (isCounting && tick - spot.takenTick < SPOT_STAY_MIN_TICKS) {
                    this.countEarly(helper, group, animal, spot, tick);
                }
                spot = null;
            }
            if (spot == null && !Double.isNaN(x)) {
                spot = new HeldSpot(x, z, tick);
            }
            this.held[i] = spot;
            if (spot != null) {
                holders++;
                spot.follow(animal);
            }
        }
        return holders;
    }

    private void countEarly(
            GameTestHelper helper, DinoGroup group, Dinosaur animal, HeldSpot spot, long tick) {
        String where =
                String.format(
                        Locale.ROOT,
                        "%.1f blocks from its graze spot after %d ticks",
                        spot.blocksFrom(animal),
                        tick - spot.takenTick);
        double radius = HerdSpacing.herdRadius(group, animal);
        if (spot.blocksFrom(group.centreX(), group.centreZ()) > radius) {
            helper.fail(
                    Component.literal(
                            "a follower lost a spot that the herd area does not hold any more, "
                                    + where),
                    animal);
        }
        String reason = this.reasonFor(animal, spot);
        if (reason == null) {
            helper.fail(
                    Component.literal(
                            "a follower changed its graze spot while the leader made small moves, "
                                    + where
                                    + ", and nothing kept it from it"),
                    animal);
        }
        this.early.add(where + ": " + reason);
        if (this.early.size() > EARLY_SPOT_CHANGES) {
            helper.fail(
                    Component.literal(
                            "more than "
                                    + EARLY_SPOT_CHANGES
                                    + " followers gave their graze spot up early: "
                                    + String.join("; ", this.early)),
                    animal);
        }
    }

    /** What kept a follower from its spot, or null when nothing did or it had reached it. */
    private @Nullable String reasonFor(Dinosaur animal, HeldSpot spot) {
        if (spot.blocksFrom(animal) <= AT_SPOT_BLOCKS) {
            return null;
        }
        for (Dinosaur mate : this.animals) {
            if (mate != animal && spot.blocksFrom(mate) < MATE_ON_SPOT_BLOCKS) {
                return "a mate stood on it";
            }
        }
        double nearer = spot.nearerThanBefore(animal);
        return nearer < NEARER_BLOCKS
                ? String.format(
                        Locale.ROOT, "it came %.1f blocks nearer in %d ticks", nearer, STUCK_TICKS)
                : null;
    }

    /** Logs the spots given up early, for the end of the test. */
    void log() {
        Constants.LOG.info(
                "[herd tests] smallLeaderMovesKeepGraze: {} of {} followers gave their spot up"
                        + " early {}",
                this.early.size(),
                this.animals.size() - 1,
                this.early);
    }

    /** A graze spot that a follower holds, and how far it was from it in the last ticks. */
    private static final class HeldSpot {
        private final double x;
        private final double z;
        private final long takenTick;

        /** The distance in each of the last ticks: the one of tick t is at t % STUCK_TICKS. */
        private final double[] lately = new double[STUCK_TICKS];

        private int followedTicks;

        private HeldSpot(double x, double z, long tick) {
            this.x = x;
            this.z = z;
            this.takenTick = tick;
        }

        /**
         * Whether the herd still has this spot for the animal; it gives NaN for one that has none.
         */
        private boolean isAt(double spotX, double spotZ) {
            return this.x == spotX && this.z == spotZ;
        }

        private void follow(Dinosaur animal) {
            this.lately[this.followedTicks++ % STUCK_TICKS] = blocksFrom(animal);
        }

        /**
         * How much nearer the animal is than {@link #STUCK_TICKS} ago, in blocks; one that has held
         * the spot for a shorter time has not been stuck yet.
         */
        private double nearerThanBefore(Dinosaur animal) {
            return this.followedTicks < STUCK_TICKS
                    ? Double.POSITIVE_INFINITY
                    : this.lately[this.followedTicks % STUCK_TICKS] - blocksFrom(animal);
        }

        private double blocksFrom(Dinosaur animal) {
            return blocksFrom(animal.getX(), animal.getZ());
        }

        private double blocksFrom(double fromX, double fromZ) {
            return Math.hypot(fromX - this.x, fromZ - this.z);
        }
    }
}
