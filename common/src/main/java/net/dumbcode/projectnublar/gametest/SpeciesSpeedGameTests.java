package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GaitMix;
import net.dumbcode.projectnublar.entity.dinosaur.GroundSpeed;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the ground speed of each species (F2.1, F2.2): each walks and strolls at the paces
 * of its file, and no walk of a slow species is so slow that the client shows no walk clip. All run
 * on the track of 64 x 24 blocks.
 */
public final class SpeciesSpeedGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The walk floor of 0.0279 blocks per tick, less 5 percent. */
    private static final double STEADY_FLOOR_SPEED = 0.0265;

    private static final double MODIFIER_TOLERANCE = 0.001;

    /** Two speeds this near are equal, in blocks per tick. */
    private static final double SPEED_TOLERANCE = 1.0E-5;

    /** The pace of a graze walk, of a leader that waits and of a fallback path. */
    private static final float SLOW_PACE = 0.6F;

    private static final int HERD_X = 6;

    /** The yaw of an animal that looks along the track. */
    private static final float EAST = -90F;

    private SpeciesSpeedGameTests() {
        throw new AssertionError("No SpeciesSpeedGameTests instances");
    }

    /** All seven walk side by side. */
    public static void eachAdultWalksAtItsOwnSpeed(GameTestHelper helper) {
        List<Walk> walks =
                List.of(
                        new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), 3, 0.11),
                        new Walk(helper, EntityInit.VELOCIRAPTOR.get(), 6, 0.11),
                        new Walk(helper, EntityInit.DILOPHOSAURUS.get(), 8, 0.115),
                        new Walk(helper, EntityInit.GALLIMIMUS.get(), 10, 0.14),
                        new Walk(helper, EntityInit.TRICERATOPS.get(), 16, 0.07),
                        new Walk(helper, EntityInit.BRACHIOSAURUS.get(), 20, 0.065),
                        new Walk(helper, EntityInit.PARASAUROLOPHUS.get(), 13, 0.09));
        helper.onEachTick(() -> walks.forEach(Walk::measure));
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> walks.forEach(walk -> walk.start(1)))
                .thenWaitUntil(() -> walks.forEach(Walk::assertThere))
                .thenExecute(() -> walks.forEach(Walk::assertSpeed))
                .thenExecute(() -> walks.forEach(Walk::end))
                .thenSucceed();
    }

    /**
     * All seven go side by side over 30 blocks, three times: at the speed modifier 1, at a stroll
     * and at a run. Each is a female of the clean genome of its species. The stroll is the middle
     * of the range from the amble to the run. A change of the movement must keep all three (W10).
     */
    public static void anAdultMovesAtItsStrollPace(GameTestHelper helper) {
        List<PaceLane> lanes = paces().stream().map(pace -> new PaceLane(helper, pace)).toList();
        helper.onEachTick(() -> lanes.forEach(PaceLane::measure));
        GameTestSequence sequence = helper.startSequence();
        walkAll(sequence, lanes, _ -> 1);
        walkAll(sequence, lanes, animal -> animal.paceModifier(Dinosaur.STROLL));
        walkAll(sequence, lanes, Dinosaur::runModifier);
        sequence.thenExecute(() -> lanes.forEach(PaceLane::log))
                .thenExecute(() -> lanes.forEach(PaceLane::assertPaces))
                .thenSucceed();
    }

    /** The drawn strolls that each species walks, and those that only count for the balance. */
    private static final int WALKED_DRAWS = 20;

    private static final int COUNTED_DRAWS = 4_000;

    /**
     * Each species strolls at the lower end of its range, in the middle, at the upper end and at 20
     * drawn wishes, side by side. The lower ends are those of the plan. The last three numbers of a
     * lane are the amble, the top pace and the walk before F2.2, in blocks per second.
     */
    public static void noStrollIsSlowerThanTodaysWalk(GameTestHelper helper) {
        List<StrollLane> lanes =
                List.of(
                        new StrollLane(
                                helper,
                                EntityInit.TYRANNOSAURUS_REX.get(),
                                3,
                                0.35,
                                2.25,
                                6.5,
                                2.2),
                        new StrollLane(
                                helper, EntityInit.VELOCIRAPTOR.get(), 6, 0.35, 1.15, 7.5, 2.2),
                        new StrollLane(
                                helper, EntityInit.DILOPHOSAURUS.get(), 8, 0.35, 1.96, 6.3, 2.3),
                        new StrollLane(
                                helper, EntityInit.GALLIMIMUS.get(), 10, 0.44, 1.15, 8.6, 2.8),
                        new StrollLane(
                                helper, EntityInit.TRICERATOPS.get(), 16, 0.41, 0.67, 4.0, 1.4),
                        new StrollLane(
                                helper, EntityInit.BRACHIOSAURUS.get(), 20, 0.42, 0.73, 2.9, 1.3),
                        new StrollLane(
                                helper, EntityInit.PARASAUROLOPHUS.get(), 13, 0.35, 2.0, 6.0, 1.8));
        helper.onEachTick(() -> lanes.forEach(StrollLane::measure));
        GameTestSequence sequence = helper.startSequence();
        strollAll(sequence, lanes, lane -> lane.start(lane.lowestWish));
        strollAll(sequence, lanes, lane -> lane.start(Dinosaur.STROLL));
        strollAll(sequence, lanes, lane -> lane.start(StrollLane.HIGHEST_WISH));
        for (int i = 0; i < WALKED_DRAWS; i++) {
            strollAll(sequence, lanes, StrollLane::startDrawn);
        }
        sequence.thenExecute(() -> lanes.forEach(StrollLane::assertDrawsAreBalanced)).thenSucceed();
    }

    /** One stroll of a new animal in each lane. */
    private static void strollAll(
            GameTestSequence sequence, List<StrollLane> lanes, Consumer<StrollLane> start) {
        sequence.thenExecute(() -> lanes.forEach(StrollLane::spawn))
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> lanes.forEach(start))
                .thenWaitUntil(() -> lanes.forEach(lane -> lane.walk.assertThere()))
                .thenExecute(() -> lanes.forEach(StrollLane::assertStroll));
    }

    /** The strolls of one species, one after the other. */
    private static final class StrollLane {
        /** The upper end of the range of each species. */
        private static final double HIGHEST_WISH = 0.65;

        /** The lower ends have two digits. */
        private static final double WISH_ROUNDING = 0.01;

        private static final double TICKS_PER_SECOND = 20;

        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private final int z;
        private final double lowestWish;
        private final double amble;
        private final double top;
        private final double oldWalk;
        private @Nullable Walk walk;
        private double wish;

        StrollLane(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int z,
                double lowestWish,
                double amble,
                double top,
                double oldWalk) {
            this.helper = helper;
            this.type = type;
            this.z = z;
            this.lowestWish = lowestWish;
            this.amble = amble;
            this.top = top;
            this.oldWalk = oldWalk;
        }

        void spawn() {
            this.walk = new Walk(this.helper, this.type, this.z, Double.NaN, Way.STROLL);
        }

        /** Strolls at a wish. */
        void start(double strollWish) {
            this.wish = strollWish;
            this.walk.start(this.walk.animal.paceModifier(strollWish));
        }

        /** Strolls as its brain does it: with a new draw. */
        void startDrawn() {
            float modifier = this.walk.animal.strollModifier();
            this.wish = this.wishOf(modifier);
            this.assertInRange(this.wish);
            this.walk.start(modifier);
        }

        void measure() {
            if (this.walk != null) {
                this.walk.measure();
            }
        }

        /** The wish that the approved formula, amble x (top / amble) ^ wish, has for a modifier. */
        private double wishOf(float modifier) {
            double attribute = this.walk.animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
            double speed = GroundSpeed.groundSpeed(modifier, attribute) * TICKS_PER_SECOND;
            return Math.log(speed / this.amble) / Math.log(this.top / this.amble);
        }

        private void assertInRange(double drawn) {
            this.helper.assertTrue(
                    drawn >= this.lowestWish - WISH_ROUNDING
                            && drawn <= HIGHEST_WISH + WISH_ROUNDING,
                    this.type + " drew the wish " + drawn);
        }

        /** Judges the walk that is over, and takes its animal away. */
        void assertStroll() {
            double speed = this.walk.speed * TICKS_PER_SECOND;
            double approved = this.amble * Math.pow(this.top / this.amble, this.wish);
            GrowthGameTests.assertNear(
                    this.helper,
                    speed,
                    approved,
                    0.05 * approved,
                    "the blocks per second of " + this.type + " at the wish " + this.wish);
            // The lower end is rounded.
            this.helper.assertTrue(
                    speed >= 0.99 * this.oldWalk,
                    this.type + " strolls at " + speed + ", slower than its walk " + this.oldWalk);
            this.walk.end();
        }

        /** As many draws lie below the middle as above it, within a fifth. */
        void assertDrawsAreBalanced() {
            this.spawn();
            int below = 0;
            for (int i = 0; i < COUNTED_DRAWS; i++) {
                double drawn = this.wishOf(this.walk.animal.strollModifier());
                this.assertInRange(drawn);
                below += drawn < Dinosaur.STROLL ? 1 : 0;
            }
            int above = COUNTED_DRAWS - below;
            this.helper.assertTrue(
                    Math.abs(below - above) <= 0.2 * Math.max(below, above),
                    this.type
                            + " drew "
                            + below
                            + " strolls below the middle, "
                            + above
                            + " above");
            this.walk.end();
        }
    }

    /** One walk of a new animal in each lane; it ends when the slowest speed is known. */
    private static void walkAll(
            GameTestSequence sequence, List<PaceLane> lanes, ToDoubleFunction<Dinosaur> modifier) {
        sequence.thenExecute(() -> lanes.forEach(PaceLane::spawn))
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> lanes.forEach(lane -> lane.start(modifier)))
                .thenWaitUntil(() -> lanes.forEach(lane -> lane.walk().assertThere()))
                .thenExecute(() -> lanes.forEach(lane -> lane.walk().end()));
    }

    /**
     * The three paces of an adult, in blocks per second: at the speed modifier 1, at a stroll and
     * at a run. They were measured on the old control before W10, but those of the Parasaurolophus
     * are the numbers of its file.
     *
     * @param z the row of its lane
     */
    private record Pace(
            EntityType<? extends Dinosaur> type, int z, double atOne, double stroll, double run) {}

    private static List<Pace> paces() {
        return List.of(
                new Pace(EntityInit.TYRANNOSAURUS_REX.get(), 3, 2.195, 3.823, 6.500),
                new Pace(EntityInit.VELOCIRAPTOR.get(), 6, 2.199, 2.936, 7.497),
                new Pace(EntityInit.DILOPHOSAURUS.get(), 8, 2.296, 3.511, 6.297),
                new Pace(EntityInit.GALLIMIMUS.get(), 10, 2.797, 3.141, 8.593),
                new Pace(EntityInit.TRICERATOPS.get(), 16, 1.400, 1.637, 4.000),
                new Pace(EntityInit.BRACHIOSAURUS.get(), 20, 1.299, 1.454, 2.898),
                new Pace(EntityInit.PARASAUROLOPHUS.get(), 13, 1.800, 3.464, 6.000));
    }

    /** The walks of one species, one after the other: at the modifier 1, a stroll and a run. */
    private static final class PaceLane {
        private static final double TICKS_PER_SECOND = 20;

        private final GameTestHelper helper;
        private final Pace pace;
        private final List<Walk> walks = new ArrayList<>();

        PaceLane(GameTestHelper helper, Pace pace) {
            this.helper = helper;
            this.pace = pace;
        }

        void spawn() {
            double stroll = this.pace.stroll() / TICKS_PER_SECOND;
            this.walks.add(new Walk(this.helper, this.pace.type(), this.pace.z(), stroll));
        }

        /** The walk of now. */
        Walk walk() {
            return this.walks.getLast();
        }

        void start(ToDoubleFunction<Dinosaur> modifier) {
            walk().start(modifier.applyAsDouble(walk().animal));
        }

        void measure() {
            if (!this.walks.isEmpty()) {
                walk().measure();
            }
        }

        void log() {
            Constants.LOG.info(
                    String.format(
                            Locale.ROOT,
                            "steady speed %s: modifier 1 = %.3f, stroll = %.3f, run = %.3f",
                            EntityType.getKey(this.pace.type()).getPath(),
                            this.walks.get(0).speed * TICKS_PER_SECOND,
                            this.walks.get(1).speed * TICKS_PER_SECOND,
                            this.walks.get(2).speed * TICKS_PER_SECOND));
        }

        void assertPaces() {
            this.assertPace(0, this.pace.atOne());
            this.assertPace(1, this.pace.stroll());
            this.assertPace(2, this.pace.run());
            // Only the Parasaurolophus walks on four legs and runs on two (D1238).
            this.helper.assertValueEqual(
                    this.walks.get(2).isOnTwoLegs,
                    this.pace.type() == EntityInit.PARASAUROLOPHUS.get(),
                    "a run on two legs that is no walk, of " + this.pace.type());
        }

        private void assertPace(int walk, double blocksPerSecond) {
            GrowthGameTests.assertNear(
                    this.helper,
                    this.walks.get(walk).speed * TICKS_PER_SECOND,
                    blocksPerSecond,
                    blocksPerSecond * 0.02,
                    "blocks per second of walk " + walk + " of " + this.pace.type());
        }
    }

    /**
     * A straight way for one walk.
     *
     * @param startBlocks the part on which the animal gets to its speed
     * @param measuredBlocks the part after it, on which its speed counts
     * @param blocks the whole way, with room to brake
     */
    private record Way(double startBlocks, double measuredBlocks, int blocks) {
        /**
         * For each pace. A Tyrannosaurus that speeds up and brakes as a calm one needs 7.3 blocks
         * to its run and 5.2 to stop. The way is below the follow range of 35 blocks, which is the
         * longest path that an animal plans.
         */
        static final Way LONG = new Way(8, 16, 30);

        /** For a stroll: a Tyrannosaurus needs 3.5 blocks to its fastest one and 2.5 to stop. */
        static final Way STROLL = new Way(4, 5, 13);
    }

    /** One adult on a straight way, timed by its place. */
    private static final class Walk {
        private static final int START_X = 3;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos start;
        private final Way way;

        /** The speed that {@link #assertSpeed} expects. */
        private final double blocksPerTick;

        private double fromX = Double.NaN;
        private long fromTick;
        private double speed = Double.NaN;

        /** Whether the clients showed it on two legs at the end of the measured way. */
        private boolean isOnTwoLegs;

        Walk(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int z,
                double blocksPerTick) {
            this(helper, type, z, blocksPerTick, Way.LONG);
        }

        Walk(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int z,
                double blocksPerTick,
                Way way) {
            this.helper = helper;
            this.start = new BlockPos(START_X, FLOOR_Y, z);
            this.animal = LandPathGameTests.walker(helper, type, this.start, 1);
            // Before its first tick a body takes a yaw with no turn.
            this.animal.setYRot(EAST);
            this.blocksPerTick = blocksPerTick;
            this.way = way;
        }

        void start(double speedModifier) {
            BlockPos goal = this.start.east(this.way.blocks);
            Path path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.helper.assertTrue(path.canReach(), this.animal + " finds no way");
            this.animal.getNavigation().setSpeedModifier(speedModifier);
        }

        void measure() {
            double x = LandPathGameTests.relative(this.helper, this.animal).x;
            if (Double.isNaN(this.fromX)) {
                if (x >= START_X + this.way.startBlocks) {
                    this.fromX = x;
                    this.fromTick = this.helper.getTick();
                }
            } else if (Double.isNaN(this.speed) && x >= this.fromX + this.way.measuredBlocks) {
                this.speed = (x - this.fromX) / (this.helper.getTick() - this.fromTick);
                int step = this.animal.getEntityData().get(Dinosaur.STEP_STATE);
                this.isOnTwoLegs = GaitMix.isOnTwoLegs(step);
            }
        }

        void assertThere() {
            this.helper.assertFalse(Double.isNaN(this.speed), this.animal + " still walks");
        }

        void assertSpeed() {
            GrowthGameTests.assertNear(
                    this.helper,
                    this.speed,
                    this.blocksPerTick,
                    this.blocksPerTick * 0.05,
                    "the blocks per tick of " + this.animal);
        }

        void end() {
            this.animal.discard();
        }
    }

    /** How far the prey of {@link #aHuntRunsAtTheRunOfToday} is ahead, in blocks. */
    private static final int HUNT_BLOCKS = 22;

    /** Enough ticks to get to the run, and then to measure it. */
    private static final int SPEED_UP_TICKS = 20;

    private static final int RUN_TICKS = 20;

    /** The part of its food with which an animal hunts. */
    private static final float HUNGRY_SHARE = 0.5F;

    /** A hungry hunter picks the cow itself, and runs at it as fast as before F2.2. */
    public static void aHuntRunsAtTheRunOfToday(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        GameTestSequence sequence = helper.startSequence();
        addHunt(helper, sequence, EntityInit.TYRANNOSAURUS_REX.get(), 0.325);
        addHunt(helper, sequence, EntityInit.VELOCIRAPTOR.get(), 0.375);
        addHunt(helper, sequence, EntityInit.DILOPHOSAURUS.get(), 0.315);
        sequence.thenSucceed();
    }

    private static void addHunt(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            double blocksPerTick) {
        BlockPos start = new BlockPos(6, FLOOR_Y, 12);
        Dinosaur[] hunter = new Dinosaur[1];
        Mob[] cow = new Mob[1];
        Vec3[] from = new Vec3[1];
        sequence.thenExecute(
                        () -> {
                            hunter[0] = awake(helper, type, start, 1);
                            hunter[0].setYRot(EAST);
                            BlockPos ahead = start.east(HUNT_BLOCKS);
                            cow[0] = PreyGameTests.spawnPrey(helper, EntityTypes.COW, ahead);
                        })
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> PreyGameTests.setHunger(hunter[0], HUNGRY_SHARE))
                .thenWaitUntil(() -> assertSprintsAt(helper, hunter[0], cow[0]))
                .thenExecuteAfter(SPEED_UP_TICKS, () -> from[0] = hunter[0].position())
                .thenExecuteFor(RUN_TICKS, () -> assertSprintsAt(helper, hunter[0], cow[0]))
                .thenExecute(() -> {
                    double way = hunter[0].position().subtract(from[0]).horizontalDistance();
                    GrowthGameTests.assertNear(
                            helper,
                            way / RUN_TICKS,
                            blocksPerTick,
                            blocksPerTick * 0.05,
                            "the blocks per tick of " + hunter[0]);
                    hunter[0].discard();
                    cow[0].discard();
                });
    }

    private static void assertSprintsAt(GameTestHelper helper, Dinosaur hunter, Mob prey) {
        PreyGameTests.assertHunts(helper, hunter, prey);
        helper.assertTrue(hunter.sprints(), hunter + " hunts, and does not sprint");
    }

    /** The speed that the animal wants, or wanted when it last had a goal, in blocks per tick. */
    private static double wantedSpeed(Dinosaur animal) {
        return GroundSpeed.groundSpeed(
                animal.getMoveControl().getSpeedModifier(),
                animal.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /** Both get the same walk target; only the slow one is lifted to its floor. */
    public static void aPathWalkOfASlowAnimalGetsItsFloor(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        BlockPos slowStart = new BlockPos(5, FLOOR_Y, 7);
        BlockPos fastStart = new BlockPos(5, FLOOR_Y, 16);
        Dinosaur hatchling = awake(helper, EntityInit.BRACHIOSAURUS.get(), slowStart, 0);
        Dinosaur adult = awake(helper, EntityInit.GALLIMIMUS.get(), fastStart, 1);
        BabyGameTests.stopStrolls(hatchling);
        BabyGameTests.stopStrolls(adult);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            sendAtSlowPace(helper, hatchling, slowStart.east(15));
                            sendAtSlowPace(helper, adult, fastStart.east(15));
                        })
                .thenIdle(20)
                .thenExecuteFor(
                        20,
                        () -> {
                            assertWalksAt(helper, hatchling, 0.8455);
                            assertWalksAt(helper, adult, SLOW_PACE);
                        })
                .thenExecute(hatchling::discard)
                .thenExecute(adult::discard)
                .thenSucceed();
    }

    /** Navigation stops a body with the speed 0, so that it turns on the spot at an edge. */
    public static void aStopOnAPathIsNotLiftedToTheFloor(GameTestHelper helper) {
        BlockPos place = new BlockPos(5, FLOOR_Y, 12);
        for (EntityType<? extends Dinosaur> type :
                List.of(EntityInit.VELOCIRAPTOR.get(), EntityInit.BRACHIOSAURUS.get())) {
            Dinosaur hatchling = GrowthGameTests.spawn(helper, type, place, 0);
            Vec3 goal = hatchling.position().add(3, 0, 0);
            hatchling.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 0);
            GrowthGameTests.assertNear(
                    helper,
                    hatchling.getMoveControl().getSpeedModifier(),
                    0,
                    0,
                    "the speed modifier of a stop of " + type);
            hatchling.discard();
        }
        helper.succeed();
    }

    private static void assertWalksAt(GameTestHelper helper, Dinosaur animal, double modifier) {
        helper.assertTrue(animal.getNavigation().isInProgress(), animal + " does not walk");
        GrowthGameTests.assertNear(
                helper,
                animal.getMoveControl().getSpeedModifier(),
                modifier,
                MODIFIER_TOLERANCE,
                "the speed modifier of " + animal);
    }

    /** The walk target is one of the slowest pace that the animals have. */
    public static void aSlowBrachiosaurusOnAWalkMovesAtItsFloor(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        BlockPos start = new BlockPos(HERD_X, FLOOR_Y, 12);
        Dinosaur animal = awake(helper, EntityInit.BRACHIOSAURUS.get(), start, 1);
        BabyGameTests.stopStrolls(animal);
        Stride stride = new Stride();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> sendAtSlowPace(helper, animal, start.east(16)))
                .thenWaitUntil(() -> {
                    keepFresh(animal);
                    if (!animal.getNavigation().isInProgress()) {
                        stride.restart();
                    }
                    assertSteadyFloor(helper, stride.record(animal), "the animal");
                })
                .thenExecute(animal::discard)
                .thenSucceed();
    }

    /** Waits for a span of steady walking at the floor or faster. */
    private static void assertSteadyFloor(GameTestHelper helper, double speed, String who) {
        helper.assertFalse(Double.isNaN(speed), who + " did not walk steadily yet");
        helper.assertTrue(
                speed >= STEADY_FLOOR_SPEED, who + " moves " + speed + " blocks per tick");
    }

    /**
     * An adult and a hatchling at the slowest pace of the herd code. Stuck is vanilla's own test,
     * and the herd's: less than half a block in 40 ticks.
     */
    public static void aBrachiosaurusOnALongWalkIsNeverCalledStuck(GameTestHelper helper) {
        List<Dinosaur> animals =
                List.of(
                        LandPathGameTests.walker(
                                helper,
                                EntityInit.BRACHIOSAURUS.get(),
                                new BlockPos(4, FLOOR_Y, 7),
                                1),
                        LandPathGameTests.walker(
                                helper,
                                EntityInit.BRACHIOSAURUS.get(),
                                new BlockPos(4, FLOOR_Y, 16),
                                0));
        double[] lastX = new double[animals.size()];
        var sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                LandPathGameTests.STAND_TICKS,
                                () -> {
                                    for (Dinosaur animal : animals) {
                                        Vec3 feet = helper.relativeVec(animal.position());
                                        BlockPos start = BlockPos.containing(feet);
                                        LandPathGameTests.findPath(helper, animal, start.east(25));
                                        animal.getNavigation().setSpeedModifier(0.45);
                                    }
                                })
                        // The first steps, until both walk at their full pace.
                        .thenIdle(20)
                        .thenExecute(() -> noteX(helper, animals, lastX));
        // 16 windows of 40 ticks at 0.0279 blocks per tick: 17.8 blocks.
        for (int window = 0; window < 16; window++) {
            sequence.thenExecuteFor(
                            39,
                            () -> {
                                for (Dinosaur animal : animals) {
                                    helper.assertFalse(
                                            animal.getNavigation().isStuck(), animal + " is stuck");
                                }
                            })
                    .thenExecuteAfter(1, () -> assertProgress(helper, animals, lastX));
        }
        sequence.thenExecute(() -> animals.forEach(Dinosaur::discard)).thenSucceed();
    }

    private static void noteX(GameTestHelper helper, List<Dinosaur> animals, double[] lastX) {
        for (int i = 0; i < lastX.length; i++) {
            lastX[i] = LandPathGameTests.relative(helper, animals.get(i)).x;
        }
    }

    private static void assertProgress(
            GameTestHelper helper, List<Dinosaur> animals, double[] lastX) {
        double[] before = lastX.clone();
        noteX(helper, animals, lastX);
        for (int i = 0; i < lastX.length; i++) {
            double progress = lastX[i] - before[i];
            helper.assertTrue(
                    progress >= 0.5, animals.get(i) + " got on only " + progress + " in 40 ticks");
        }
    }

    private static Dinosaur awake(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            double fraction) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, pos, fraction);
        animal.setNoAi(false);
        return animal;
    }

    /** A tired animal lies down, which is no part of these tests. */
    private static void keepFresh(Dinosaur animal) {
        DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
    }

    private static void sendAtSlowPace(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        BrainUtil.setMemory(
                animal,
                MemoryModuleType.WALK_TARGET,
                new WalkTarget(helper.absolutePos(goal), SLOW_PACE, 2));
    }

    /**
     * The steps of one animal since it last stood, started or stopped. A Brachiosaurus starts over
     * 30 ticks and stops over 20, and it is slower than its floor in that time. It judges spans of
     * {@link #SPAN_TICKS} that have {@link #EDGE_TICKS} of walking before and after them, so the
     * body has the speed of its step in the whole span.
     */
    private static final class Stride {
        private static final int SPAN_TICKS = 20;
        private static final int EDGE_TICKS = 10;
        private static final int KEPT_TICKS = SPAN_TICKS + 2 * EDGE_TICKS;

        /** A slower animal stands: {@code GroundSpeed.WALKING_SPEED}, in blocks per tick. */
        private static final double STANDS_BELOW = 0.01;

        private final double[] steps = new double[KEPT_TICKS];
        private @Nullable Vec3 last;
        private int walkedTicks;

        void restart() {
            this.walkedTicks = 0;
        }

        /** Returns the mean speed in the newest span, or NaN when there is none to judge. */
        double record(Dinosaur animal) {
            Vec3 now = animal.position();
            double step = this.last == null ? 0 : now.subtract(this.last).horizontalDistance();
            this.last = now;
            if (step < STANDS_BELOW || isStartingOrStopping(animal)) {
                this.walkedTicks = 0;
                return Double.NaN;
            }
            this.steps[this.walkedTicks % KEPT_TICKS] = step;
            this.walkedTicks++;
            if (this.walkedTicks < KEPT_TICKS) {
                return Double.NaN;
            }
            double sum = 0;
            for (int i = EDGE_TICKS; i < EDGE_TICKS + SPAN_TICKS; i++) {
                sum += this.steps[(this.walkedTicks + i) % KEPT_TICKS];
            }
            return sum / SPAN_TICKS;
        }

        /** Whether the speed of this tick is still under the one that the animal wants or had. */
        private static boolean isStartingOrStopping(Dinosaur animal) {
            double attribute = animal.getAttributeValue(Attributes.MOVEMENT_SPEED);
            double speed = GroundSpeed.groundSpeed(animal.getSpeed() / attribute, attribute);
            double wanted = wantedSpeed(animal);
            return wanted == 0 || speed < wanted - SPEED_TOLERANCE;
        }
    }
}
