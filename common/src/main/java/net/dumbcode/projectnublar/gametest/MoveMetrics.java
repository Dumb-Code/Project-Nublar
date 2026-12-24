package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.minecraft.util.Mth;

/**
 * Measures how the animals of a scene walk, and writes one log line for the scene: the time to the
 * goal, the walked length against the straight line, the least gap between two bodies, the heading
 * changes and the stuck episodes. It reads places only, so the numbers mean the same for every
 * version of the herd code. It judges nothing: a test that needs a limit reads the number.
 *
 * <p>Call {@link #tick} once per game tick. The gap test compares each pair of animals, so its cost
 * grows with the square of their number: 66 pairs for 12 animals, 190 for 20, 1,225 for 50 and
 * 4,950 for 100. It is test code and lies outside the timed herd code.
 */
final class MoveMetrics {
    /** An animal that moves less than this in a tick, in blocks, stands: it has no heading. */
    private static final double STILL_BLOCKS = 0.01;

    /** A walk that turns this far from its last heading counts one change: the step of steering. */
    private static final float HEADING_CHANGE_DEGREES = 30;

    /** An animal that wants to walk and gets nowhere for this many ticks is stuck. */
    private static final int STUCK_TICKS = 40;

    /** An animal gets somewhere when it is this far, in blocks, from where its count began. */
    private static final double STUCK_BLOCKS = 0.5;

    /** The path share leaves out an animal that ends nearer than this, in blocks, to its start. */
    private static final double SHORTEST_LINE = 1;

    private static final int NOT_YET = -1;

    private final String scene;
    private final List<Track> tracks;
    private int ticks;
    private int ticksToGoal = NOT_YET;
    private double leastGap = Double.POSITIVE_INFINITY;
    private boolean logged;

    private MoveMetrics(String scene, List<Track> tracks) {
        this.scene = scene;
        this.tracks = tracks;
    }

    /** Starts to measure: the animals stand at their start places now. */
    static MoveMetrics start(String scene, List<Dinosaur> animals) {
        List<Track> tracks = new ArrayList<>(animals.size());
        for (Dinosaur animal : animals) {
            tracks.add(new Track(animal));
        }
        return new MoveMetrics(scene, List.copyOf(tracks));
    }

    /** Reads the animals of this tick. */
    void tick() {
        this.ticks++;
        for (Track track : this.tracks) {
            track.tick();
        }
        for (int i = 0; i < this.tracks.size(); i++) {
            for (int j = i + 1; j < this.tracks.size(); j++) {
                double gap = gap(this.tracks.get(i).animal, this.tracks.get(j).animal);
                this.leastGap = Math.min(this.leastGap, gap);
            }
        }
    }

    /** Stops the clock of the way to the goal; only the first call counts. */
    void reachedGoal() {
        if (this.ticksToGoal == NOT_YET) {
            this.ticksToGoal = this.ticks;
        }
    }

    /**
     * Returns the walked length of all animals together, divided by their straight lines from start
     * to now; 1 is a straight walk. NaN while no animal is a block or more from its start.
     */
    double pathShare() {
        double walked = 0;
        double straight = 0;
        for (Track track : this.tracks) {
            double line = track.blocksFromStart();
            if (line >= SHORTEST_LINE) {
                walked += track.walked;
                straight += line;
            }
        }
        return straight == 0 ? Double.NaN : walked / straight;
    }

    /**
     * Returns the least gap between two bodies so far, in blocks: the distance of their middles
     * less half the width of each. Below 0 they overlap; infinite with fewer than two animals.
     */
    double leastGap() {
        return this.leastGap;
    }

    /** Returns how many times an animal turned its walk by 30 degrees or more, for all together. */
    int headingChanges() {
        int changes = 0;
        for (Track track : this.tracks) {
            changes += track.headingChanges;
        }
        return changes;
    }

    /** Returns how many times an animal that wanted to walk got nowhere, for all together. */
    int stuckEpisodes() {
        int episodes = 0;
        for (Track track : this.tracks) {
            episodes += track.stuckEpisodes;
        }
        return episodes;
    }

    /** Returns the line of the scene. */
    String line() {
        String time =
                this.ticksToGoal == NOT_YET
                        ? "goal not reached in " + this.ticks + " ticks"
                        : "goal in " + this.ticksToGoal + " ticks";
        return String.format(
                Locale.ROOT,
                "Move metrics of %s: %d animals, %s, path / straight line %.2f,"
                        + " least gap %.2f blocks, %d heading changes, %d stuck episodes",
                this.scene,
                this.tracks.size(),
                time,
                this.pathShare(),
                this.leastGap,
                this.headingChanges(),
                this.stuckEpisodes());
    }

    /** Writes the line of the scene to the log; only the first call writes. */
    void log() {
        if (!this.logged) {
            this.logged = true;
            Constants.LOG.info("{}", this.line());
        }
    }

    private static double gap(Dinosaur a, Dinosaur b) {
        double middles = horizontal(a.getX() - b.getX(), a.getZ() - b.getZ());
        return middles - (a.getBbWidth() + b.getBbWidth()) / 2;
    }

    private static double horizontal(double x, double z) {
        return Math.sqrt(x * x + z * z);
    }

    /** One animal and what it has walked. */
    private static final class Track {
        private final Dinosaur animal;
        private final double startX;
        private final double startZ;
        private double lastX;
        private double lastZ;
        private double walked;
        private float heading = Float.NaN;
        private int headingChanges;

        /** Where and since how many ticks the animal gets nowhere. */
        private double heldX;

        private double heldZ;
        private int heldTicks;
        private int stuckEpisodes;

        Track(Dinosaur animal) {
            this.animal = animal;
            this.startX = animal.getX();
            this.startZ = animal.getZ();
            this.lastX = this.startX;
            this.lastZ = this.startZ;
            this.heldX = this.startX;
            this.heldZ = this.startZ;
        }

        void tick() {
            double x = this.animal.getX() - this.lastX;
            double z = this.animal.getZ() - this.lastZ;
            this.lastX = this.animal.getX();
            this.lastZ = this.animal.getZ();
            double moved = horizontal(x, z);
            this.walked += moved;
            if (moved >= STILL_BLOCKS) {
                this.turnTo((float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG));
            }
            this.countStuck();
        }

        private void turnTo(float direction) {
            if (Float.isNaN(this.heading)) {
                this.heading = direction;
            } else if (Mth.degreesDifferenceAbs(this.heading, direction)
                    >= HEADING_CHANGE_DEGREES) {
                this.heading = direction;
                this.headingChanges++;
            }
        }

        private void countStuck() {
            double away = horizontal(this.lastX - this.heldX, this.lastZ - this.heldZ);
            if (away >= STUCK_BLOCKS || !this.wantsToWalk()) {
                this.heldX = this.lastX;
                this.heldZ = this.lastZ;
                this.heldTicks = 0;
                return;
            }
            // One episode, however long it lasts.
            if (++this.heldTicks == STUCK_TICKS) {
                this.stuckEpisodes++;
            }
        }

        /** Whether a path, a wanted place or the herd steering moves the animal now. */
        private boolean wantsToWalk() {
            return this.animal.getNavigation().isInProgress()
                    || this.animal.getMoveControl().hasWanted()
                    || this.animal.getMoveControl() instanceof HerdMoveControl control
                            && control.isSteering();
        }

        private double blocksFromStart() {
            return horizontal(this.lastX - this.startX, this.lastZ - this.startZ);
        }
    }
}
