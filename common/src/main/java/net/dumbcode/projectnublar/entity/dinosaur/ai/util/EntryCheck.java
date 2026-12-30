package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

import net.dumbcode.projectnublar.entity.dinosaur.ai.util.CurveStep.Pose;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Tells whether an animal can leave a place again before it goes there (F2.2). Out of a dead end it
 * backs by the way that it came ({@link BackOut}), but not up over an edge that is higher than its
 * step, and not back over a jump. So a path down over such an edge is looked at, and one that ends
 * between walls behind a jump: behind the last edge or jump the animal needs one place with room to
 * turn round. The place where the path ends comes first, and in the open that is all.
 *
 * <p>It plays the curves of {@link BackOut} at the places of the path. The work of one tick is that
 * of any other look, and meanwhile the animal waits. One per animal, for the game thread only.
 */
final class EntryCheck {
    /** A turn round reads so many radii of the blocks round its start (a guess). */
    private static final double TURN_RADII = 2.5;

    private final BackOut.Body body;
    private final Places places;
    private final BackOut.Look look;

    /** The path that it looks at, or looked at last; null for none. */
    private @Nullable Path path;

    private boolean isLooking;

    private int landing;

    /** The place that is looked at. */
    private int place;

    private boolean isClosed;

    /**
     * Makes the check of an animal.
     *
     * @param body the animal
     * @param places where it stands on its path
     */
    EntryCheck(BackOut.Body body, Places places) {
        this.body = body;
        this.places = places;
        this.look = BackOut.Look.round(body);
    }

    /** The walk, as this check sees it. */
    interface Places {
        /**
         * Returns the pose in which the animal comes to a place of a path. From then on the test of
         * a step knows the height of its feet there.
         */
        Pose comesTo(Path path, int index);
    }

    /**
     * Begins with a path.
     *
     * @param landing the first place below the last edge, or that of the last jump
     */
    void begin(Path path, int landing) {
        this.path = path;
        this.landing = landing;
        this.place = path.getNodeCount() - 1;
        this.isLooking = true;
        this.isClosed = false;
        this.look.beginAt(this.places.comesTo(path, this.place));
    }

    /** Forgets the path. */
    void stop() {
        this.path = null;
        this.isLooking = false;
        this.isClosed = false;
    }

    /** Returns whether it has no answer yet. */
    boolean isLooking() {
        return this.isLooking;
    }

    /** Returns whether the animal could not get out again. */
    boolean isClosed() {
        return this.isClosed;
    }

    /** Returns the step that leads in, for a way that is closed. */
    OrderProgress.Closure closure(Pose pose) {
        BlockPos from = this.landing > 1 ? this.path.getNodePos(this.landing - 2) : null;
        BlockPos edge = this.path.getNodePos(this.landing - 1);
        AABB tested = new AABB(edge);
        for (int i = this.landing; i < this.path.getNodeCount(); i++) {
            tested = tested.minmax(new AABB(this.path.getNodePos(i)));
        }
        return new OrderProgress.Closure(
                from,
                OrderProgress.headingOf(pose.yaw()),
                edge,
                this.path.getNodePos(this.landing),
                tested.inflate(TURN_RADII * this.body.limits().radius()));
    }

    /** Goes on with the look for one tick. */
    void tick() {
        int tests = 0;
        while (this.isLooking && tests < WalkPlanner.TESTS_PER_TICK) {
            tests += this.look.goOnThere(WalkPlanner.TESTS_PER_TICK - tests);
            if (this.look.hasFound()) {
                this.isLooking = false;
            } else if (this.look.isThrough()) {
                this.place--;
                if (this.place < this.landing) {
                    this.isClosed = true;
                    this.isLooking = false;
                } else {
                    this.look.beginAt(this.places.comesTo(this.path, this.place));
                }
            }
        }
    }
}
