package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.DinoGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroundSpeed;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdState;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.LeaderJourney;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the ground speed of each species (F2.1): each walks at the pace of its file, and no
 * walk of a slow species is so slow that the client shows no walk clip. All run on the track of 64
 * x 24 blocks.
 */
public final class SpeciesSpeedGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The least speed at which the client plays the walk clip, in blocks per tick. */
    private static final double WALK_CLIP_SPEED = 0.0183;

    /** The walk floor of 0.0279 blocks per tick, less 5 percent. */
    private static final double STEADY_FLOOR_SPEED = 0.0265;

    private static final double MODIFIER_TOLERANCE = 0.001;

    /** Two speeds this near are equal, in blocks per tick. */
    private static final double SPEED_TOLERANCE = 1.0E-5;

    /** The pace of a graze walk, of a leader that waits and of a fallback path. */
    private static final float SLOW_PACE = 0.6F;

    /** A leader on its way has the modifier 0.8, and one that waits has its floor, 0.6549. */
    private static final double SLOWED_BELOW = 0.75;

    private static final double MEASURED_BLOCKS = 20;

    private static final int HERD_X = 6;

    /**
     * 40 blocks at the journey pace (0.0448 blocks per tick) are 893 ticks, times 2, and 300 for
     * the call, the settling at the goal and the last steps into the herd area.
     */
    private static final int JOURNEY_TICKS = 2_100;

    /**
     * How far the two slots of the first row lie from the leader for adult Triceratops: 5.88 blocks
     * behind it, with the chest at the tail tip, and 2.225 beside its way, half of a lane gap of
     * 4.45.
     */
    private static final double SLOT_DISTANCE = 6.29;

    /** A follower stops up to half a block before or behind its slot. */
    private static final double SLOT_TOLERANCE = 1;

    private SpeciesSpeedGameTests() {
        throw new AssertionError("No SpeciesSpeedGameTests instances");
    }

    /** All seven walk side by side. */
    public static void eachAdultWalksAtItsOwnSpeed(GameTestHelper helper) {
        List<Walk> walks =
                List.of(
                        new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), 3, 0.11),
                        new Walk(helper, EntityInit.VELOCIRAPTOR.get(), 6, 0.11),
                        new Walk(helper, EntityInit.DILOPHOSAURUS.get(), 9, 0.115),
                        new Walk(helper, EntityInit.GALLIMIMUS.get(), 12, 0.14),
                        new Walk(helper, EntityInit.TRICERATOPS.get(), 15, 0.07),
                        new Walk(helper, EntityInit.BRACHIOSAURUS.get(), 19, 0.065),
                        new Walk(helper, EntityInit.PARASAUROLOPHUS.get(), 22, 0.09));
        helper.onEachTick(() -> walks.forEach(Walk::measure));
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walks.forEach(Walk::start))
                .thenWaitUntil(() -> walks.forEach(Walk::assertThere))
                .thenExecute(() -> walks.forEach(Walk::assertSpeed))
                .thenExecute(() -> walks.forEach(Walk::end))
                .thenSucceed();
    }

    /** One adult on a straight way, timed from its fourth block on. */
    private static final class Walk {
        private static final int START_X = 3;
        private static final double RUN_UP_BLOCKS = 4;

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos start;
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

        void start() {
            Path path = LandPathGameTests.findPath(this.helper, this.animal, this.start.east(28));
            this.helper.assertTrue(path.canReach(), this.animal + " finds no way");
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

    /**
     * Every span of steady walking of a grazing herd is fast enough for the walk clip, and each
     * animal wants its floor or more, or it wants to stand. The third animal starts 14 blocks from
     * the two others and the herd area reaches 6.4 blocks, so whoever leads, a follower has a way
     * to walk.
     */
    public static void aGrazingBrachiosaurusWalksAtItsFloorOrStands(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> herd =
                herdAt(
                        helper,
                        EntityInit.BRACHIOSAURUS.get(),
                        List.of(
                                new BlockPos(HERD_X, FLOOR_Y, 6),
                                new BlockPos(HERD_X, FLOOR_Y, 12),
                                new BlockPos(HERD_X + 14, FLOOR_Y, 9)));
        List<Stride> strides = List.of(new Stride(), new Stride(), new Stride());
        int[] judged = new int[1];
        helper.startSequence()
                .thenExecuteFor(
                        400,
                        () -> {
                            herd.forEach(SpeciesSpeedGameTests::keepFresh);
                            groupOf(helper, herd).pinGraze(true);
                            for (int i = 0; i < herd.size(); i++) {
                                double speed = strides.get(i).record(herd.get(i));
                                assertWantsFloorOrRest(helper, herd.get(i));
                                if (!Double.isNaN(speed)) {
                                    judged[0]++;
                                    helper.assertTrue(
                                            speed >= WALK_CLIP_SPEED,
                                            "a member glides at " + speed + " blocks per tick");
                                }
                            }
                        })
                .thenExecute(() -> helper.assertTrue(judged[0] > 0, "no member walked"))
                .thenExecute(() -> herd.forEach(Dinosaur::discard))
                .thenSucceed();
    }

    /**
     * The walk floor holds for the wanted speed. The speed of a tick may be under it, while the
     * animal starts or stops.
     */
    private static void assertWantsFloorOrRest(GameTestHelper helper, Dinosaur animal) {
        double wanted = wantedSpeed(animal);
        helper.assertTrue(
                wanted == 0 || wanted >= GroundSpeed.MIN_WALK_BLOCKS_PER_TICK - SPEED_TOLERANCE,
                "a member wants " + wanted + " blocks per tick");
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

    /**
     * The followers are held at their start, so the leader slows down for them as soon as their
     * slots are on its trail.
     */
    public static void aSlowWaitingLeaderMovesAtItsFloor(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> herd = herdOfThree(helper, EntityInit.BRACHIOSAURUS.get());
        List<Vec3> places = herd.stream().map(Dinosaur::position).toList();
        Dinosaur leader = GroupManager.leaderOf(groupOf(helper, herd), helper.getLevel());
        helper.assertTrue(leader != null, "the herd has no leader");
        Stride stride = new Stride();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Vec3 goal = Vec3.atBottomCenterOf(new BlockPos(56, FLOOR_Y, 12));
                            JourneyScenes.openGround(leader);
                            helper.assertTrue(
                                    LeaderJourney.beginRoam(leader, helper.absoluteVec(goal)),
                                    "the leader starts no journey");
                        })
                .thenWaitUntil(() -> {
                    for (int i = 0; i < herd.size(); i++) {
                        keepFresh(herd.get(i));
                        if (herd.get(i) != leader) {
                            herd.get(i).setPos(places.get(i));
                        }
                    }
                    if (leader.getMoveControl().getSpeedModifier() >= SLOWED_BELOW) {
                        stride.restart();
                    }
                    assertSteadyFloor(helper, stride.record(leader), "the waiting leader");
                })
                .thenExecute(() ->
                        helper.assertTrue(
                                groupOf(helper, herd).state() == HerdState.TRAVEL,
                                "the journey is over"))
                .thenExecute(() -> herd.forEach(Dinosaur::discard))
                .thenSucceed();
    }

    /** The walk target is the one that a granted fallback path of a grazing follower sets. */
    public static void aSlowFollowerOnAFallbackPathMovesAtItsFloor(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        List<Dinosaur> herd = herdOfThree(helper, EntityInit.BRACHIOSAURUS.get());
        DinoGroup group = groupOf(helper, herd);
        Dinosaur leader = GroupManager.leaderOf(group, helper.getLevel());
        Dinosaur follower = herd.getFirst() == leader ? herd.getLast() : herd.getFirst();
        BlockPos goal = BlockPos.containing(helper.relativeVec(follower.position())).east(16);
        Stride stride = new Stride();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            group.pinGraze(true);
                            sendAtSlowPace(helper, follower, goal);
                        })
                .thenWaitUntil(() -> {
                    herd.forEach(SpeciesSpeedGameTests::keepFresh);
                    if (!follower.getNavigation().isInProgress()) {
                        stride.restart();
                    }
                    assertSteadyFloor(helper, stride.record(follower), "the follower");
                })
                .thenExecute(() -> herd.forEach(Dinosaur::discard))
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

    /**
     * The checks of the Gallimimus journey, but at its end the slots in place of the herd area,
     * which reaches only 5.07 blocks for three: the two followers walk side by side in the first
     * row, whose slots are {@link #SLOT_DISTANCE} from the leader.
     *
     * <p>The most aggressive one leads, and the two others start near their slots behind it: their
     * trunks have room also while they face each other. A follower that starts beside the leader
     * takes a path to the trail and may bunch up with the other one there, which is a matter of
     * joining and not of keeping a formation.
     */
    public static void aHerdOfThreeTriceratopsKeepsItsFormationOnAJourneyOf40Blocks(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        BlockPos front = new BlockPos(HERD_X + 4, FLOOR_Y, 12);
        List<Dinosaur> herd =
                List.of(
                        HerdGameTests.hatch(helper, type, front, 50),
                        HerdGameTests.hatch(helper, type, front.offset(-6, 0, -3), 0),
                        HerdGameTests.hatch(helper, type, front.offset(-6, 0, 3), 0));
        joinHerd(helper, herd);
        BlockPos goal = front.east(40);
        int[][] close = new int[herd.size()][herd.size()];
        boolean[] travelled = new boolean[1];
        double[] farthest = new double[1];
        ChunkLoadWatch.guard(helper);
        HerdGameTests.runJourney(
                helper,
                herd,
                goal,
                JOURNEY_TICKS,
                "the herd is not together at the goal " + JOURNEY_TICKS + " ticks after its start",
                () -> herd.forEach(SpeciesSpeedGameTests::keepFresh),
                (group, sinceStart) -> {
                    HerdGameTests.checkSpacing(helper, herd, close);
                    if (group.state() == HerdState.TRAVEL) {
                        travelled[0] = true;
                        farthest[0] = farthestFromLeader(helper, group, herd);
                        return false;
                    }
                    if (!travelled[0]) {
                        return false;
                    }
                    helper.assertTrue(
                            HerdGameTests.centreNearGoal(helper, group, goal),
                            "the journey ended before the goal");
                    helper.assertTrue(
                            farthest[0] <= SLOT_DISTANCE + SLOT_TOLERANCE,
                            "a member ends the journey " + farthest[0] + " blocks from the leader");
                    herd.forEach(Dinosaur::discard);
                    return true;
                });
    }

    private static double farthestFromLeader(
            GameTestHelper helper, DinoGroup group, List<Dinosaur> herd) {
        Dinosaur leader = GroupManager.leaderOf(group, helper.getLevel());
        helper.assertTrue(leader != null, "the herd has no leader");
        double farthest = 0;
        for (Dinosaur animal : herd) {
            Vec3 way = animal.position().subtract(leader.position());
            farthest = Math.max(farthest, way.horizontalDistance());
        }
        return farthest;
    }

    // The set-up.

    /** Three awake adults in one line across the track, one herd from the start. */
    private static List<Dinosaur> herdOfThree(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        BlockPos middle = new BlockPos(HERD_X, FLOOR_Y, 12);
        return herdAt(helper, type, List.of(middle.north(6), middle, middle.south(6)));
    }

    private static List<Dinosaur> herdAt(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, List<BlockPos> places) {
        List<Dinosaur> herd = new ArrayList<>();
        for (BlockPos place : places) {
            herd.add(awake(helper, type, place, 1));
        }
        joinHerd(helper, herd);
        return herd;
    }

    private static void joinHerd(GameTestHelper helper, List<Dinosaur> herd) {
        ServerLevel level = helper.getLevel();
        for (Dinosaur animal : herd) {
            new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
        }
        groupOf(helper, herd);
    }

    private static DinoGroup groupOf(GameTestHelper helper, List<Dinosaur> herd) {
        DinoGroup group = HerdGameTests.herdOf(herd);
        helper.assertTrue(group != null, "the three are not one herd");
        return group;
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
