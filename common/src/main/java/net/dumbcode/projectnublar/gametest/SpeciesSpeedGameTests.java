package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.ToDoubleFunction;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroundSpeed;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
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

    private SpeciesSpeedGameTests() {
        throw new AssertionError("No SpeciesSpeedGameTests instances");
    }

    /** All six walk side by side. */
    public static void eachAdultWalksAtItsOwnSpeed(GameTestHelper helper) {
        List<Walk> walks =
                List.of(
                        new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), 3, 0.11),
                        new Walk(helper, EntityInit.VELOCIRAPTOR.get(), 6, 0.11),
                        new Walk(helper, EntityInit.DILOPHOSAURUS.get(), 9, 0.115),
                        new Walk(helper, EntityInit.GALLIMIMUS.get(), 12, 0.14),
                        new Walk(helper, EntityInit.TRICERATOPS.get(), 15, 0.07),
                        new Walk(helper, EntityInit.BRACHIOSAURUS.get(), 19, 0.065));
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
     * All six go side by side over 30 blocks, three times: at the speed modifier 1, at a stroll and
     * at a run. Each is a female of the clean genome of its species. The stroll is the middle of
     * the range from the amble to the run, in blocks per second. The other two paces only go to the
     * log: a change of the movement must keep them (F2.2, W10).
     */
    public static void anAdultMovesAtItsStrollPace(GameTestHelper helper) {
        List<PaceLane> lanes =
                List.of(
                        new PaceLane(helper, EntityInit.TYRANNOSAURUS_REX.get(), 3, 3.82),
                        new PaceLane(helper, EntityInit.VELOCIRAPTOR.get(), 6, 2.94),
                        new PaceLane(helper, EntityInit.DILOPHOSAURUS.get(), 9, 3.51),
                        new PaceLane(helper, EntityInit.GALLIMIMUS.get(), 12, 3.14),
                        new PaceLane(helper, EntityInit.TRICERATOPS.get(), 15, 1.64),
                        new PaceLane(helper, EntityInit.BRACHIOSAURUS.get(), 19, 1.46));
        helper.onEachTick(() -> lanes.forEach(PaceLane::measure));
        GameTestSequence sequence = helper.startSequence();
        walkAll(sequence, lanes, _ -> 1);
        walkAll(sequence, lanes, animal -> animal.paceModifier(Dinosaur.STROLL));
        walkAll(sequence, lanes, Dinosaur::runModifier);
        sequence.thenExecute(() -> lanes.forEach(PaceLane::log))
                .thenExecute(() -> lanes.forEach(PaceLane::assertStroll))
                .thenSucceed();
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

    /** The walks of one species, one after the other: at the modifier 1, a stroll and a run. */
    private static final class PaceLane {
        private static final double TICKS_PER_SECOND = 20;

        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private final int z;
        private final double strollPerTick;
        private final List<Walk> walks = new ArrayList<>();

        PaceLane(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int z,
                double strollPerSecond) {
            this.helper = helper;
            this.type = type;
            this.z = z;
            this.strollPerTick = strollPerSecond / TICKS_PER_SECOND;
        }

        void spawn() {
            this.walks.add(new Walk(this.helper, this.type, this.z, this.strollPerTick));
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
                            EntityType.getKey(this.type).getPath(),
                            this.walks.get(0).speed * TICKS_PER_SECOND,
                            this.walks.get(1).speed * TICKS_PER_SECOND,
                            this.walks.get(2).speed * TICKS_PER_SECOND));
        }

        void assertStroll() {
            this.walks.get(1).assertSpeed();
        }
    }

    /**
     * One adult on a straight way of 30 blocks, timed by its place from the 8th block to the 24th.
     * A Tyrannosaurus that speeds up and brakes as a calm one needs 7.3 blocks to its run and 5.2
     * to stop.
     */
    private static final class Walk {
        private static final int START_X = 3;
        private static final double RUN_UP_BLOCKS = 8;
        private static final double MEASURED_BLOCKS = 16;

        /** Below the follow range of 35 blocks, which is the longest path that an animal plans. */
        private static final int WAY_BLOCKS = 30;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos start;

        /** The speed that {@link #assertSpeed} expects. */
        private final double blocksPerTick;

        private double fromX = Double.NaN;
        private long fromTick;
        private double speed = Double.NaN;

        Walk(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                int z,
                double blocksPerTick) {
            this.helper = helper;
            this.start = new BlockPos(START_X, FLOOR_Y, z);
            this.animal = LandPathGameTests.walker(helper, type, this.start, 1);
            this.blocksPerTick = blocksPerTick;
        }

        void start(double speedModifier) {
            BlockPos goal = this.start.east(WAY_BLOCKS);
            Path path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.helper.assertTrue(path.canReach(), this.animal + " finds no way");
            this.animal.getNavigation().setSpeedModifier(speedModifier);
        }

        void measure() {
            double x = LandPathGameTests.relative(this.helper, this.animal).x;
            if (Double.isNaN(this.fromX)) {
                if (x >= START_X + RUN_UP_BLOCKS) {
                    this.fromX = x;
                    this.fromTick = this.helper.getTick();
                }
            } else if (Double.isNaN(this.speed) && x >= this.fromX + MEASURED_BLOCKS) {
                this.speed = (x - this.fromX) / (this.helper.getTick() - this.fromTick);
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

        /** A slower animal stands: {@code HerdBodies.WALKING_SPEED}, in blocks per tick. */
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
