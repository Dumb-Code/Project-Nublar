package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The judge of a walk. It fails the test when a watched animal
 *
 * <ul>
 *   <li>is dead or gone,
 *   <li>has its body inside a solid block of the scene, or
 *   <li>takes a step that no animal takes: it was moved and did not walk. So it cannot come through
 *       a full block between two ticks.
 * </ul>
 *
 * It compares the bounding box of the animal with the list of solid boxes that the scene itself
 * gives, so it asks neither the world nor the code that it judges ({@code BodyFit}, {@code
 * BlockReads}, the node evaluator).
 *
 * <p>An animal that stands still passes: a test that needs a walk asks for {@link #walkedBlocks}. A
 * test that moves its animal itself makes a new verdict after that. A body may touch a box.
 */
final class WalkVerdict {
    /**
     * The longest step of an animal in one tick, in blocks: to the side, and down. The fastest run
     * takes 0.43 and a jump over a fence about 0.75 to the side; a fall of 6 blocks, the most that
     * a hunter goes down, takes 0.85. A step up may be as high as the step height of the animal.
     *
     * <p>A body that lies free before and behind a full block has moved by more than a block. That
     * does not hold for a thin wall: a body as narrow as a Velociraptor (0.67) could cross a fence
     * (0.25) in one step of 0.92 blocks, and the verdict would not see it.
     */
    private static final double MAX_STEP_BLOCKS = 1;

    /** A body may lie this deep in a box, in blocks: the rounding error of a collision. */
    private static final double TOUCH = 1.0E-3;

    private final GameTestHelper helper;
    private final List<AABB> solids;
    private final Map<Dinosaur, Track> tracks = new HashMap<>();
    private int ticksChecked;

    private WalkVerdict(GameTestHelper helper, List<AABB> solids) {
        this.helper = helper;
        this.solids = solids;
    }

    /**
     * Makes the verdict of a scene.
     *
     * @param solids the solid boxes of the scene, relative to the test: {@code new AABB(pos)} for a
     *     full block, and the real shape for a fence, a slab or a trapdoor
     * @throws IllegalArgumentException if there is no box, because such a verdict sees no wall
     */
    static WalkVerdict of(GameTestHelper helper, List<AABB> solids) {
        if (solids.isEmpty()) {
            throw new IllegalArgumentException("a walk verdict needs the solid boxes of its scene");
        }
        List<AABB> absolute = new ArrayList<>(solids.size());
        for (AABB solid : solids) {
            absolute.add(helper.absoluteAABB(solid));
        }
        return new WalkVerdict(helper, List.copyOf(absolute));
    }

    /** Checks the animal now and on every tick to the end of the test. */
    void watch(Dinosaur animal) {
        this.check(animal);
        this.helper.onEachTick(() -> this.tick(animal));
    }

    /**
     * One tick of a {@link #watch}: checks the animal, but lets the first tick after it was
     * discarded pass.
     */
    void tick(Dinosaur animal) {
        if (!this.mayBeTheEndOfTheTest(animal)) {
            this.check(animal);
        }
    }

    /**
     * Checks the animal now, and its step since the last check. A test that calls this itself calls
     * it once per tick.
     */
    void check(Dinosaur animal) {
        this.ticksChecked++;
        if (!animal.isAlive()) {
            this.helper.fail(Component.literal("the animal is dead or gone"), animal);
        }
        this.checkBody(animal);
        this.checkStep(animal);
        this.countBackwardStart(animal);
    }

    /**
     * Allows one step of any length, for a test that expects one, such as the snap of a stuck
     * animal. The first step over the limit uses it up. The body must be free after it too.
     */
    void allowOneLongStep(Dinosaur animal) {
        this.trackOf(animal).isLongStepAllowed = true;
    }

    /** Returns how many steps over the limit the animal took; each was allowed. */
    int longSteps(Dinosaur animal) {
        return this.trackOf(animal).longSteps;
    }

    /**
     * Returns how many blocks the animal walked since its first check, measured on the ground plane
     * from tick to tick. An allowed long step does not count.
     */
    double walkedBlocks(Dinosaur animal) {
        return this.trackOf(animal).walkedBlocks;
    }

    /**
     * Returns how many times the animal began to walk backward since its first check. An animal
     * goes backward at most once for the room of a turn, and never back and forth.
     */
    int backwardStarts(Dinosaur animal) {
        return this.trackOf(animal).backwardStarts;
    }

    /** Returns how many times an animal was checked. */
    int ticksChecked() {
        return this.ticksChecked;
    }

    /**
     * Whether the animal has just been discarded. The end of a test discards all its entities, and
     * a watch can still run in that tick. So a watch gives a discarded animal one tick, and fails
     * when the test goes on after it.
     */
    private boolean mayBeTheEndOfTheTest(Dinosaur animal) {
        if (animal.getRemovalReason() != Entity.RemovalReason.DISCARDED) {
            return false;
        }
        Track track = this.trackOf(animal);
        boolean isFirstTick = !track.isDiscarded;
        track.isDiscarded = true;
        return isFirstTick;
    }

    private void checkBody(Dinosaur animal) {
        AABB body = animal.getBoundingBox().deflate(TOUCH);
        for (AABB solid : this.solids) {
            if (body.intersects(solid)) {
                this.helper.fail(
                        Component.literal(
                                "the body of the animal is inside a solid block: body "
                                        + this.helper.relativeAABB(animal.getBoundingBox())
                                        + ", block "
                                        + this.helper.relativeAABB(solid)),
                        animal);
            }
        }
    }

    private void countBackwardStart(Dinosaur animal) {
        Track track = this.trackOf(animal);
        boolean isBackward = animal.getEntityData().get(Dinosaur.REVERSING);
        track.backwardStarts += isBackward && !track.wasBackward ? 1 : 0;
        track.wasBackward = isBackward;
    }

    private void checkStep(Dinosaur animal) {
        Track track = this.trackOf(animal);
        Vec3 before = track.place;
        Vec3 now = animal.position();
        track.place = now;

        double side = now.subtract(before).horizontalDistance();
        double up = now.y - before.y;
        double highest = Math.max(MAX_STEP_BLOCKS, animal.maxUpStep());
        if (side <= MAX_STEP_BLOCKS + TOUCH
                && up <= highest + TOUCH
                && -up <= MAX_STEP_BLOCKS + TOUCH) {
            track.walkedBlocks += side;
            return;
        }
        if (!track.isLongStepAllowed) {
            this.helper.fail(
                    Component.literal(
                            "the animal was moved, it did not walk: in one tick from "
                                    + this.helper.relativeVec(before)
                                    + " to "
                                    + this.helper.relativeVec(now)),
                    animal);
        }
        track.isLongStepAllowed = false;
        track.longSteps++;
    }

    private Track trackOf(Dinosaur animal) {
        return this.tracks.computeIfAbsent(animal, newcomer -> new Track(newcomer.position()));
    }

    /** What the verdict knows of one animal. */
    private static final class Track {
        private Vec3 place;
        private double walkedBlocks;
        private boolean isLongStepAllowed;
        private int longSteps;
        private boolean isDiscarded;
        private boolean wasBackward;
        private int backwardStarts;

        Track(Vec3 place) {
            this.place = place;
        }
    }
}
