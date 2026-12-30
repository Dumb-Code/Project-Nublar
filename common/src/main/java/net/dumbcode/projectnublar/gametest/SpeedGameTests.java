package net.dumbcode.projectnublar.gametest;

import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.GroundSpeed;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of how an animal gathers speed, brakes and slows down before a bend (F2.2, D525, audit
 * 873). Each number is the real change of place of the animal from tick to tick, so nothing here
 * asks the code that it judges. The animals have no behaviours: a test sends them.
 *
 * <p>Run a test with {@code /test run projectnublar:<name>}, where the name is the method name in
 * lower case. Each one has an environment of its own, because {@link ChunkLoadWatch} asks for it.
 */
public final class SpeedGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** An animal that moves less in a tick stands, in blocks. */
    private static final double STILL = 0.0005;

    /** The first column of a run to higher x. */
    private static final int START_X = 3;

    /** The column of the prey of an animal that sprints ahead, near the end of the track. */
    private static final int PREY_X = 62;

    /** The yaw of an animal that looks to higher x. */
    private static final float AHEAD = -90F;

    /** The point that a sent animal walks to stays so far ahead of it, in blocks. */
    private static final double AHEAD_BLOCKS = 10;

    /** Ticks in which each species is at its walk: the slowest start is 30 ticks. */
    private static final int STEADY_TICKS = 60;

    /** Ticks in which each species has come to rest: the longest stop is 20 ticks. */
    private static final int REST_TICKS = 40;

    /**
     * Vanilla sets a motion below this to 0 at the start of a tick ({@code LivingEntity.aiStep}).
     * So at the start and at the end of a slow walk the speed jumps by up to so much, whatever the
     * step asks for. The step of a Brachiosaurus is only 0.0022 up and 0.0033 down.
     */
    private static final double SMALLEST_MOTION = 0.003;

    /** From here on the speed counts as the wanted one, and below the other share as none. */
    private static final double AT_SPEED = 0.9;

    private static final double AT_REST = 0.1;

    /** Three seconds of a brisk walk: 27 blocks. */
    private static final int BRISK_TICKS = 60;

    private SpeedGameTests() {
        throw new AssertionError("No SpeedGameTests instances");
    }

    /**
     * The adults of the seven species on one lane each, side by side across the track.
     *
     * @param type the species
     * @param lane the row of its lane
     * @param walk its walk, in blocks per tick
     * @param startTicks the ticks from rest to its walk (D525)
     * @param stopTicks the ticks from its walk to rest: two thirds of that
     */
    private record Adult(
            EntityType<? extends Dinosaur> type,
            int lane,
            double walk,
            int startTicks,
            int stopTicks) {}

    private static List<Adult> adults() {
        return List.of(
                new Adult(EntityInit.TYRANNOSAURUS_REX.get(), 3, 0.11, 15, 11),
                new Adult(EntityInit.VELOCIRAPTOR.get(), 6, 0.11, 4, 3),
                new Adult(EntityInit.DILOPHOSAURUS.get(), 8, 0.115, 6, 5),
                new Adult(EntityInit.GALLIMIMUS.get(), 10, 0.14, 4, 3),
                new Adult(EntityInit.TRICERATOPS.get(), 16, 0.07, 16, 11),
                new Adult(EntityInit.BRACHIOSAURUS.get(), 20, 0.065, 29, 22),
                new Adult(EntityInit.PARASAUROLOPHUS.get(), 13, 0.09, 13, 9));
    }

    // Starts and stops on an open field.

    /** At the stroll: 1.46 and 3.14 blocks per second, after about 32 and about 5 ticks. */
    public static void
            aBrachiosaurusReachesItsWalkSpeedAfterAboutThirtyTicksAndAGallimimusAfterAboutFour(
                    GameTestHelper helper) {
        Walk brachiosaurus = new Walk(helper, EntityInit.BRACHIOSAURUS.get(), 7);
        Walk gallimimus = new Walk(helper, EntityInit.GALLIMIMUS.get(), 16);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            brachiosaurus.stroll();
                            gallimimus.stroll();
                        })
                .thenIdle(STEADY_TICKS)
                .thenExecute(() -> {
                    assertBetween(helper, brachiosaurus.ticksToSpeed(0.073), 24, 36, "its start");
                    assertBetween(helper, gallimimus.ticksToSpeed(0.157), 3, 6, "its start");
                })
                .thenSucceed();
    }

    /**
     * Two Gallimimus walk, one on soul sand and one on honey. Vanilla slows a walker there to 58
     * percent of its walk, and the own step of a dinosaur is slowed alike.
     */
    public static void soulSandAndHoneySlowTheOwnStepAsInVanilla(GameTestHelper helper) {
        List<Walk> walks = new ArrayList<>();
        for (Block block : List.of(Blocks.SOUL_SAND, Blocks.HONEY_BLOCK)) {
            int row = walks.isEmpty() ? 7 : 16;
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(1, FLOOR_Y - 1, row - 1),
                            new BlockPos(22, FLOOR_Y - 1, row + 1))) {
                helper.setBlock(pos, block);
            }
            walks.add(new Walk(helper, EntityInit.GALLIMIMUS.get(), row));
        }
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> walks.forEach(walk -> walk.sendAhead(1)))
                .thenIdle(STEADY_TICKS)
                .thenExecute(() -> {
                    for (Walk walk : walks) {
                        GrowthGameTests.assertNear(
                                helper,
                                walk.lastStep(),
                                0.0813,
                                0.003,
                                "its step in row " + walk.start.getZ());
                    }
                })
                .thenSucceed();
    }

    /** Within 25 percent of two thirds: the start and the stop are measured in the same way. */
    public static void eachSpeciesBrakesToRestInTwoThirdsOfItsStartTime(GameTestHelper helper) {
        List<Adult> adults = adults();
        List<Walk> walks = new ArrayList<>();
        adults.forEach(adult -> walks.add(new Walk(helper, adult.type(), adult.lane())));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> walks.forEach(walk -> walk.sendAhead(1)))
                .thenIdle(STEADY_TICKS)
                .thenExecute(() -> walks.forEach(Walk::letGo))
                .thenIdle(REST_TICKS)
                .thenExecute(() -> {
                    for (int i = 0; i < adults.size(); i++) {
                        double walk = adults.get(i).walk();
                        int start = walks.get(i).ticksToSpeed(walk);
                        int stop = walks.get(i).ticksToRest(walk);
                        double share = (double) stop / start;
                        helper.assertTrue(
                                share >= 0.5 && share <= 0.84,
                                adults.get(i).type()
                                        + " starts in "
                                        + start
                                        + " ticks and stops in "
                                        + stop);
                    }
                })
                .thenSucceed();
    }

    /**
     * Each species walks 12 blocks to its goal. On the last 3 it loses in no tick more than its
     * step of the walk. With friction alone a body loses 45 percent of its speed in the first tick.
     */
    public static void whenItsGoalIsReachedNoSpeciesStopsInOneTick(GameTestHelper helper) {
        walkToGoals(
                helper,
                (adult, walk) -> {
                    double most = 1.1 * adult.walk() / adult.stopTicks() + SMALLEST_MOTION;
                    double goal = walk.goalMiddle().x;
                    double fall = walk.greatestFall(place -> place.x > goal - 3);
                    helper.assertTrue(
                            fall > 0 && fall <= most,
                            adult.type() + " loses " + fall + " in one tick");
                    double restsAt = walk.place().x;
                    helper.assertTrue(
                            Math.abs(restsAt - goal) < 0.35,
                            adult.type() + " rests at x " + restsAt + ", its goal is at " + goal);
                });
    }

    /**
     * As the test before, for the start: in no tick an animal gains more than its step, with a
     * quarter for the turn onto its lane.
     */
    public static void noSpeciesStartsInOneTick(GameTestHelper helper) {
        walkToGoals(
                helper,
                (adult, walk) -> {
                    double most = 1.25 * adult.walk() / adult.startTicks() + SMALLEST_MOTION;
                    helper.assertTrue(
                            walk.greatestRise() <= most,
                            adult.type() + " gains " + walk.greatestRise() + " in one tick");
                });
    }

    /** What a test asks of the walk of one adult after it rests at its goal. */
    @FunctionalInterface
    private interface GoalCheck {
        void check(Adult adult, Walk walk);
    }

    private static void walkToGoals(GameTestHelper helper, GoalCheck check) {
        List<Adult> adults = adults();
        List<Walk> walks = new ArrayList<>();
        adults.forEach(adult -> walks.add(new Walk(helper, adult.type(), adult.lane())));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> walks.forEach(walk -> walk.sendTo(walk.start.east(12), 1)))
                .thenWaitUntil(() -> walks.forEach(Walk::assertRestsAtGoal))
                .thenExecute(() -> {
                    for (int i = 0; i < adults.size(); i++) {
                        double top = walks.get(i).greatestStep(place -> true);
                        helper.assertTrue(
                                top >= AT_SPEED * adults.get(i).walk(),
                                adults.get(i).type() + " never walked: " + top);
                        check.check(adults.get(i), walks.get(i));
                    }
                })
                .thenSucceed();
    }

    // Bends and goals at a run.

    /** The free rows of the lane along x and the free columns of the lane along z. */
    private static final int LANE_FIRST_Z = 2;

    private static final int LANE_LAST_Z = 6;
    private static final int LANE_FIRST_X = 15;
    private static final int LANE_LAST_X = 19;
    private static final int LANE_END_Z = 21;
    private static final int WALL_BLOCKS = 4;

    /** So near its box may come to a wall, in blocks: a body that slides along it has none. */
    private static final double TOUCH = 0.01;

    /**
     * The lane is 5 blocks wide and turns by 90 degrees. At its run of 0.325 blocks per tick the
     * circle of the animal is 5.4 blocks, and circles of up to 11 blocks fit there. So it swings
     * out and runs round the corner on one curve, with no brake.
     */
    public static void aTyrannosaurusRunsRoundTheCornerOfALaneAndNeverTouchesTheWall(
            GameTestHelper helper) {
        List<AABB> walls = placeLane(helper, LANE_FIRST_X, LANE_LAST_X, LANE_LAST_Z);
        Walk run =
                new Walk(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(START_X, FLOOR_Y, LANE_LAST_Z - 1));
        WalkVerdict verdict = WalkVerdict.of(helper, walls);
        verdict.watch(run.animal);
        helper.onEachTick(() -> assertTouchesNoWall(helper, run.animal, walls));
        ChunkLoadWatch.guard(helper);
        BlockPos goal = new BlockPos(LANE_FIRST_X, FLOOR_Y, 18);
        // The middle of the body on the inner corner of the lane.
        Vec3 corner = new Vec3(LANE_FIRST_X + 1, FLOOR_Y, LANE_LAST_Z);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> run.sprintTo(goal))
                .thenWaitUntil(run::assertRestsAtGoal)
                .thenExecute(() -> {
                    double top = run.animal.runBlocksPerTick();
                    double before = run.greatestStep(place -> place.x < corner.x - 2);
                    double atCorner = run.leastStep(place -> place.distanceTo(corner) < 2);
                    double after = run.greatestStep(place -> place.z > corner.z + 2);
                    String speeds = before + ", " + atCorner + " and " + after;
                    helper.assertTrue(
                            before >= AT_SPEED * top
                                    && atCorner >= AT_SPEED * top
                                    && after >= AT_SPEED * top,
                            "it does not run before, at and after the corner: " + speeds);
                    helper.assertTrue(
                            verdict.walkedBlocks(run.animal) > 24, "it did not walk the lane");
                })
                .thenSucceed();
    }

    /** The free columns of the narrow lane along z, and the last free row of that along x. */
    private static final int NARROW_FIRST_X = 32;

    private static final int NARROW_LAST_X = 35;
    private static final int NARROW_LAST_Z = 5;

    /**
     * The lane is 4 blocks wide. No circle of the run fits round its corner, for that is 8.3 blocks
     * when the animal does not sprint after prey. The smallest one, 5 blocks, fits from up to 2.35
     * blocks off the outer wall. The animal starts 2.5 blocks off it and far before the corner. So
     * it swings out, brakes, cuts through the turn and runs again.
     */
    public static void
            aRunningTyrannosaurusSlowsBeforeACornerNeverTouchesTheWallAndIsAtItsRunAgainAfterIt(
                    GameTestHelper helper) {
        List<AABB> walls = placeLane(helper, NARROW_FIRST_X, NARROW_LAST_X, NARROW_LAST_Z);
        Walk run =
                new Walk(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(START_X, FLOOR_Y, NARROW_LAST_Z - 1));
        WalkVerdict verdict = WalkVerdict.of(helper, walls);
        verdict.watch(run.animal);
        helper.onEachTick(() -> assertTouchesNoWall(helper, run.animal, walls));
        ChunkLoadWatch.guard(helper);
        BlockPos goal = new BlockPos(NARROW_LAST_X - 1, FLOOR_Y, 18);
        Vec3 corner = new Vec3(NARROW_FIRST_X, FLOOR_Y, NARROW_LAST_Z + 1);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> run.sendTo(goal, run.animal.runModifier()))
                .thenWaitUntil(run::assertRestsAtGoal)
                .thenExecute(() -> {
                    double top = run.animal.runBlocksPerTick();
                    double before = run.greatestStep(place -> place.x < corner.x - 5);
                    double atCorner = run.leastStep(place -> place.distanceTo(corner) < 3);
                    double after = run.greatestStep(place -> place.z > corner.z + 3);
                    String speeds = before + ", " + atCorner + " and " + after;
                    helper.assertTrue(
                            before >= AT_SPEED * top && after >= AT_SPEED * top,
                            "it does not run before and after the corner: " + speeds);
                    helper.assertTrue(
                            atCorner < AT_SPEED * top && atCorner > STILL,
                            "it does not go round slower: " + speeds);
                })
                .thenSucceed();
    }

    /** The rows and the columns at which the path through the lane that turns back begins. */
    private static final BlockPos BACK_START = new BlockPos(4, FLOOR_Y, 2);

    private static final BlockPos BACK_FIRST_CORNER = BACK_START.south(12);
    private static final BlockPos BACK_SECOND_CORNER = BACK_FIRST_CORNER.east(12);
    private static final BlockPos BACK_GOAL = BACK_SECOND_CORNER.north(10);

    /**
     * The lane is 2 blocks wide and turns back by two square corners. For the second one the animal
     * swings wide only when it is round the first: a line beside the path that begins before the
     * first corner leads into the wall behind it.
     */
    public static void aRunningGallimimusTurnsBackThroughANarrowLane(GameTestHelper helper) {
        int firstX = BACK_START.getX() - 1;
        int lastX = BACK_GOAL.getX() + 2;
        int lastZ = BACK_FIRST_CORNER.getZ() + 2;
        List<AABB> walls =
                List.of(
                        placeWall(helper, firstX, 1, firstX, lastZ),
                        placeWall(helper, firstX, lastZ, lastX, lastZ),
                        placeWall(helper, lastX, 1, lastX, lastZ),
                        placeWall(helper, firstX + 3, 1, lastX - 3, lastZ - 3));
        Walk run = new Walk(helper, EntityInit.GALLIMIMUS.get(), BACK_START);
        run.animal.setYRot(0);
        run.restart();
        helper.onEachTick(() -> assertTouchesNoWall(helper, run.animal, walls));
        List<BlockPos> corners =
                List.of(BACK_START, BACK_FIRST_CORNER, BACK_SECOND_CORNER, BACK_GOAL);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> run.sendAlong(corners, run.animal.runModifier()))
                .thenWaitUntil(run::assertRestsAtGoal)
                .thenExecute(() -> {
                    double least = run.leastStep(place -> place.z > BACK_FIRST_CORNER.getZ() - 6);
                    helper.assertTrue(least > STILL, "it stops in the lane");
                })
                .thenSucceed();
    }

    /**
     * Two walls of 4 blocks on each side of a lane that goes to higher x and then to higher z.
     *
     * @param firstX the first free column of the lane along z
     * @param lastX its last free column
     * @param lastZ the last free row of the lane along x
     * @return the boxes of the walls, relative to the test
     */
    private static List<AABB> placeLane(GameTestHelper helper, int firstX, int lastX, int lastZ) {
        List<AABB> walls = new ArrayList<>();
        int outerX = lastX + 1;
        int outerZ = LANE_FIRST_Z - 1;
        int innerX = firstX - 1;
        int innerZ = lastZ + 1;
        walls.add(placeWall(helper, 1, outerZ, outerX, outerZ));
        walls.add(placeWall(helper, outerX, outerZ, outerX, LANE_END_Z));
        walls.add(placeWall(helper, 1, innerZ, innerX, innerZ));
        walls.add(placeWall(helper, innerX, innerZ, innerX, LANE_END_Z));
        return walls;
    }

    private static AABB placeWall(
            GameTestHelper helper, int firstX, int firstZ, int lastX, int lastZ) {
        int top = FLOOR_Y + WALL_BLOCKS - 1;
        BlockPos.betweenClosed(firstX, FLOOR_Y, firstZ, lastX, top, lastZ)
                .forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        return new AABB(firstX, FLOOR_Y, firstZ, lastX + 1, top + 1, lastZ + 1);
    }

    private static void assertTouchesNoWall(
            GameTestHelper helper, Dinosaur animal, List<AABB> walls) {
        AABB body = helper.relativeAABB(animal.getBoundingBox()).inflate(TOUCH, 0, TOUCH);
        for (AABB wall : walls) {
            helper.assertFalse(
                    body.intersects(wall), "its box " + body + " touches the wall " + wall);
        }
    }

    // A hunter at the corner of a pen.

    /** The row of the first side of the pen, and the column of the second. */
    private static final int PEN_Z = 1;

    private static final int PEN_X = 20;

    /** What fills the pen but for a lane along its fence and an open place at its corner. */
    private static final int FILL_Z = PEN_Z + 4;

    private static final int FILL_LAST_X = PEN_X - 6;
    private static final int OPEN_LAST_Z = PEN_Z + 7;
    private static final int FILL_NEAR_CORNER_X = PEN_X - 4;

    /**
     * A pen of oak fence. The hunter runs along the fence on the two cells beside it, round the
     * corner and on. Stone fills the rest of the pen, or a straight way would lead through it and
     * leave the corner out. Before the corner 5 blocks are open to the inside, so this is no tight
     * ground.
     */
    public static void aHunterTurnsAtAPenCornerAndDoesNotTouchTheFence(GameTestHelper helper) {
        BlockPos.betweenClosed(1, FLOOR_Y, PEN_Z, PEN_X, FLOOR_Y, PEN_Z)
                .forEach(pos -> helper.setBlock(pos, Blocks.OAK_FENCE));
        BlockPos.betweenClosed(PEN_X, FLOOR_Y, PEN_Z, PEN_X, FLOOR_Y, LANE_END_Z)
                .forEach(pos -> helper.setBlock(pos, Blocks.OAK_FENCE));
        // A fence is a quarter of a block thick and one and a half high.
        double top = FLOOR_Y + 1.5;
        huntRoundTheCorner(
                helper,
                List.of(
                        new AABB(1, FLOOR_Y, PEN_Z + 0.375, PEN_X + 0.625, top, PEN_Z + 0.625),
                        new AABB(
                                PEN_X + 0.375,
                                FLOOR_Y,
                                PEN_Z + 0.375,
                                PEN_X + 0.625,
                                top,
                                LANE_END_Z + 1)));
    }

    /**
     * As the test before, with a wall of stone. The body has only 0.22 blocks to it, and with no
     * look ahead at a wall the hunter slides along it for two seconds.
     */
    public static void aHunterTurnsAtACornerOfStoneAndDoesNotTouchTheWall(GameTestHelper helper) {
        huntRoundTheCorner(
                helper,
                List.of(
                        placeWall(helper, 1, PEN_Z, PEN_X, PEN_Z),
                        placeWall(helper, PEN_X, PEN_Z, PEN_X, LANE_END_Z)));
    }

    /**
     * A Tyrannosaurus hunts a cow that ran round the corner. The way along the fence is given, as
     * the way behind prey that runs along it: a new plan would cut the corner through the pen.
     */
    private static void huntRoundTheCorner(GameTestHelper helper, List<AABB> outside) {
        List<AABB> fences = new ArrayList<>(outside);
        fences.add(placeWall(helper, 1, FILL_Z, FILL_LAST_X, LANE_END_Z));
        fences.add(
                placeWall(
                        helper, FILL_LAST_X + 1, OPEN_LAST_Z + 1, FILL_NEAR_CORNER_X, LANE_END_Z));
        Walk hunter =
                new Walk(
                        helper,
                        EntityInit.TYRANNOSAURUS_REX.get(),
                        new BlockPos(START_X, FLOOR_Y, PEN_Z + 2));
        Cow prey = helper.spawn(EntityTypes.COW, new BlockPos(PEN_X - 1, FLOOR_Y, LANE_END_Z));
        prey.setNoAi(true);
        WalkVerdict verdict = WalkVerdict.of(helper, fences);
        verdict.watch(hunter.animal);
        helper.onEachTick(() -> assertTouchesNoWall(helper, hunter.animal, fences));
        ChunkLoadWatch.guard(helper);
        // The two cells beside the fence: a path place is the first cell of a body 2 cells wide.
        BlockPos start = new BlockPos(START_X, FLOOR_Y, PEN_Z + 1);
        BlockPos corner = new BlockPos(PEN_X - 2, FLOOR_Y, PEN_Z + 1);
        BlockPos end = new BlockPos(PEN_X - 2, FLOOR_Y, 15);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            WalkScenes.letSprintAfter(hunter.animal, prey);
                            hunter.sendAlong(
                                    List.of(start, corner, end), hunter.animal.runModifier());
                        })
                .thenWaitUntil(hunter::assertRestsAtGoal)
                .thenExecute(() -> {
                    double before = hunter.greatestStep(place -> place.x < corner.getX() - 2);
                    double after = hunter.greatestStep(place -> place.z > corner.getZ() + 4);
                    helper.assertTrue(
                            before >= 0.29 && after >= 0.29,
                            "it does not run before and after the corner: "
                                    + before
                                    + " and "
                                    + after);
                    helper.assertTrue(
                            verdict.walkedBlocks(hunter.animal) > 24, "it did not run the way");
                })
                .thenSucceed();
    }

    /**
     * The goal lies 7 blocks ahead and 7 to the side of a body that runs, so its smallest circle of
     * 4 blocks has room. It brakes, turns once and comes to the goal.
     */
    public static void aRunningTriceratopsReachesAGoalInOneCurveAndDoesNotCircleIt(
            GameTestHelper helper) {
        Walk run = new Walk(helper, EntityInit.TRICERATOPS.get(), 8);
        ChunkLoadWatch.guard(helper);
        Vec3[] from = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            WalkScenes.letSprintAfterPrey(
                                    helper, run.animal, new BlockPos(PREY_X, FLOOR_Y, 8));
                            run.sendAhead(run.animal.runModifier());
                        })
                .thenIdle(45)
                .thenExecute(() -> {
                    helper.assertTrue(run.lastStep() > 0.18, "it does not run: " + run.lastStep());
                    run.letGo();
                    from[0] = run.place();
                    run.sprintTo(BlockPos.containing(from[0]).offset(7, 0, 7));
                    run.restart();
                })
                .thenWaitUntil(run::assertRestsAtGoal)
                .thenExecute(() -> {
                    double line = run.place().subtract(from[0]).horizontalDistance();
                    helper.assertTrue(
                            run.walkedBlocks() < 1.3 * line,
                            "it walks " + run.walkedBlocks() + " blocks for " + line);
                    helper.assertTrue(
                            run.turnedDegrees() < 180, "it turns by " + run.turnedDegrees());
                    double miss = run.place().subtract(run.goalMiddle()).horizontalDistance();
                    helper.assertTrue(miss < 0.6, "it rests " + miss + " blocks from its goal");
                })
                .thenSucceed();
    }

    // Stamina.

    /**
     * It wants its run all the time, as in a catch-up. At 40 percent of its stamina it runs, and
     * below a third it goes at its stroll: 0.157 blocks per tick.
     */
    public static void aTiredGallimimusFallsBackToAWalk(GameTestHelper helper) {
        Walk run = new Walk(helper, EntityInit.GALLIMIMUS.get(), 12);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            setStamina(run.animal, 0.4F);
                            run.sendAhead(run.animal.runModifier());
                        })
                .thenIdle(30)
                .thenExecute(() -> {
                    helper.assertTrue(
                            run.lastStep() > 0.4, "it does not run yet: " + run.lastStep());
                    setStamina(run.animal, 0.3F);
                })
                .thenIdle(20)
                .thenExecuteFor(
                        20,
                        () ->
                                helper.assertTrue(
                                        run.lastStep() > 0.1 && run.lastStep() <= 0.16,
                                        "it is tired and moves " + run.lastStep()))
                .thenExecute(() -> setStamina(run.animal, 1F))
                .thenIdle(20)
                .thenExecute(() ->
                        helper.assertTrue(
                                run.lastStep() > 0.4,
                                "it is fresh again and moves " + run.lastStep()))
                .thenSucceed();
    }

    /**
     * With no prey it goes at the speed of its run and loses the stamina of a walk: 1.5 points per
     * second, taken once a second. A sprint costs 4.
     */
    public static void aBriskWalkDrainsAsAWalk(GameTestHelper helper) {
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), 12);
        ChunkLoadWatch.guard(helper);
        float[] before = new float[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            setStamina(walk.animal, 1F);
                            walk.sendAhead(walk.animal.runModifier());
                        })
                .thenIdle(30)
                .thenExecute(() -> before[0] = DinoNeedsUtils.getCurrentStamina(walk.animal))
                .thenExecuteFor(
                        BRISK_TICKS,
                        () ->
                                helper.assertTrue(
                                        walk.lastStep() > 0.4,
                                        "it does not go at its run: " + walk.lastStep()))
                .thenExecute(() -> {
                    float lost = before[0] - DinoNeedsUtils.getCurrentStamina(walk.animal);
                    helper.assertTrue(
                            lost > 2.9 && lost < 6.1, "3 seconds of a walk cost it " + lost);
                })
                .thenSucceed();
    }

    /** The ticks for which the prey walks away, and its way in each of them, in blocks. */
    private static final int PREY_TICKS = 240;

    private static final double PREY_STEP = 0.14;

    /**
     * A cow walks away in front of a Tyrannosaurus for 12 seconds, always near enough for a bite,
     * but no bite lands. The hunter has no path in all this time: it only keeps up with its prey.
     * That is a sprint, however slow the cow is: it costs the hunter twice the drain of its
     * species, 4 points of stamina per second. When the cow stands, the hunter rolls out, and that
     * is no move of its own.
     */
    public static void aHunterBesidePreyThatItCannotBiteDownTires(GameTestHelper helper) {
        Walk hunter = new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), 12);
        Cow prey = helper.spawn(EntityTypes.COW, new BlockPos(START_X + 3, FLOOR_Y, 12));
        prey.setNoAi(true);
        // It stands as it came to its prey: with its body, and not only its head, in that way.
        hunter.animal.setYBodyRot(AHEAD);
        hunter.animal.setYHeadRot(AHEAD);
        ChunkLoadWatch.guard(helper);
        DinoMoveControl control = hunter.animal.ownMoveControl();
        float[] full = new float[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            setStamina(hunter.animal, 1F);
                            full[0] = DinoNeedsUtils.getCurrentStamina(hunter.animal);
                            BrainUtil.setTargetOfEntity(hunter.animal, prey);
                        })
                .thenExecuteFor(
                        PREY_TICKS,
                        () -> {
                            prey.setPos(prey.position().add(PREY_STEP, 0, 0));
                            helper.assertFalse(
                                    hunter.animal.getNavigation().isInProgress(),
                                    "the hunter has a path");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            hunter.walkedBlocks() > 28,
                            "it kept up for only " + hunter.walkedBlocks() + " blocks");
                    float lost = full[0] - DinoNeedsUtils.getCurrentStamina(hunter.animal);
                    // The drain of a walk takes 18.
                    helper.assertTrue(lost >= 40, "12 seconds cost it only " + lost + " stamina");
                })
                .thenIdle(3)
                // It brakes as in a sprint: from the pace of the cow it stands after 7 ticks.
                .thenExecuteFor(
                        3,
                        () -> {
                            helper.assertTrue(
                                    hunter.lastStep() > 0.02, "it does not roll out any more");
                            helper.assertFalse(
                                    control.isSelfPropelled(), "its roll-out costs stamina");
                        })
                .thenSucceed();
    }

    /** The way of a player who walks, in blocks per tick. */
    private static final double PLAYER_STEP = 0.216;

    /**
     * A Tyrannosaurus stands before a cow. Then the cow walks off at the pace of a player. The
     * hunter has no path, and it follows the cow along its own heading: the cow stays in the reach
     * of a bite that has begun.
     */
    public static void aHunterRunsAfterThePreyBesideItInTheWayThatItsBodyFaces(
            GameTestHelper helper) {
        Walk hunter = new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), 12);
        Cow prey = preyThatItLooksAt(helper, hunter, 0);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            setStamina(hunter.animal, 1F);
                            BrainUtil.setTargetOfEntity(hunter.animal, prey);
                        })
                .thenWaitUntil(() -> assertFaces(helper, hunter.animal, prey, 5))
                .thenExecuteFor(
                        40,
                        () -> {
                            prey.setPos(prey.position().add(PLAYER_STEP, 0, 0));
                            assertFaces(helper, hunter.animal, prey, 20);
                            helper.assertTrue(
                                    hunter.animal.isWithinBiteReach(prey, 1),
                                    "a bite misses the cow now");
                        })
                .thenSucceed();
    }

    /**
     * A cow stands 12 blocks off, 135 degrees beside the way that a Tyrannosaurus faces. It runs
     * after it on one curve. From its first step its body turns to the cow by the short side, and
     * swings to no other way first.
     */
    public static void aHunterStartsItsChaseFromTheWayThatItsBodyFaces(GameTestHelper helper) {
        BlockPos start = new BlockPos(START_X + 7, FLOOR_Y, 12);
        Walk hunter = new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), start);
        Cow prey = preyThatItLooksAt(helper, hunter, 135);
        // A body of two blocks comes to the corner of the blocks: there the cow stands.
        prey.setPos(prey.position().add(17.5, 0, 0.5));
        double[] least = {180};
        double[] swing = new double[1];
        double[] blocksBefore = new double[1];
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            setStamina(hunter.animal, 1F);
                            hunter.sendAlong(
                                    // As in a chase: to the block of the cow.
                                    List.of(start, start.east(12)), hunter.animal.runModifier());
                            BrainUtil.setTargetOfEntity(hunter.animal, prey);
                            blocksBefore[0] = hunter.animal.distanceTo(prey);
                        })
                .thenWaitUntil(() -> {
                    double beside = degreesBeside(hunter.animal, prey);
                    least[0] = Math.min(least[0], beside);
                    swing[0] = Math.max(swing[0], beside - least[0]);
                    assertFaces(helper, hunter.animal, prey, 10);
                })
                .thenExecuteFor(40, () -> assertFaces(helper, hunter.animal, prey, 10))
                .thenExecute(() -> {
                    helper.assertTrue(swing[0] < 2, "its body swings away by " + swing[0]);
                    double nearer = blocksBefore[0] - hunter.animal.distanceTo(prey);
                    helper.assertTrue(nearer > 2, "it came nearer by " + nearer + " blocks");
                })
                .thenSucceed();
    }

    /**
     * A cow with no AI 2 blocks before the way of the test. The hunter looks at it all the time.
     */
    private static Cow preyThatItLooksAt(GameTestHelper helper, Walk hunter, float offItsWay) {
        // Before its first tick a body takes a yaw with no turn.
        hunter.animal.setYRot(AHEAD + offItsWay);
        hunter.animal.setYBodyRot(AHEAD + offItsWay);
        hunter.animal.setYHeadRot(AHEAD + offItsWay);
        Cow prey = helper.spawn(EntityTypes.COW, new BlockPos(START_X + 2, FLOOR_Y, 12));
        prey.setNoAi(true);
        helper.onEachTick(() -> hunter.animal.getLookControl().setLookAt(prey));
        return prey;
    }

    private static void assertFaces(
            GameTestHelper helper, Dinosaur hunter, Cow prey, double mostDegrees) {
        float beside = degreesBeside(hunter, prey);
        helper.assertTrue(
                beside <= mostDegrees, "its body faces " + beside + " degrees beside the cow");
    }

    private static float degreesBeside(Dinosaur hunter, Cow prey) {
        Vec3 way = prey.position().subtract(hunter.position());
        float yaw = (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90F;
        return Mth.degreesDifferenceAbs(hunter.yBodyRot, yaw);
    }

    /**
     * Slowness V leaves a quarter of its speed, so its slowest walk needs a modifier over 1. A
     * tired animal walks too: 0.028 blocks per tick. Before, it crept with still legs.
     */
    public static void aSlowedTiredGallimimusStillWalks(GameTestHelper helper) {
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), 12);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            walk.animal.addEffect(
                                    new MobEffectInstance(MobEffects.SLOWNESS, 400, 4));
                            setStamina(walk.animal, 0.3F);
                            walk.sendAhead(1);
                        })
                .thenIdle(40)
                .thenExecuteFor(
                        40,
                        () ->
                                helper.assertTrue(
                                        GroundSpeed.isWalk(walk.lastStep() * 1.05, 0),
                                        "it moves only " + walk.lastStep()))
                .thenSucceed();
    }

    private static void setStamina(Dinosaur animal, float share) {
        DinoNeedsUtils.setCurrentStamina(animal, share * DinoNeedsUtils.getMaxStamina(animal));
    }

    private static void assertBetween(
            GameTestHelper helper, int ticks, int least, int most, String what) {
        helper.assertTrue(
                ticks >= least && ticks <= most,
                what + " takes " + ticks + " ticks, not " + least + " to " + most);
    }

    // One animal.

    /** A test of a place in the arena. */
    @FunctionalInterface
    private interface Where {
        boolean test(Vec3 place);
    }

    /** One adult with no behaviours, and how far it moved in each tick. */
    private static final class Walk {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final BlockPos start;

        /** The place after each tick, and the step to it. */
        private final List<Vec3> places = new ArrayList<>();

        private final DoubleList steps = new DoubleArrayList();
        private double turned;
        private float lastYaw;

        /** The speed modifier with which the test sends it ahead; 0 for not at all. */
        private double modifier;

        /** The tick, as an index of {@link #steps}, from which on nothing sends the animal. */
        private int freeFrom;

        private Path path;

        Walk(GameTestHelper helper, EntityType<? extends Dinosaur> type, int lane) {
            this(helper, type, new BlockPos(START_X, FLOOR_Y, lane));
        }

        Walk(GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos start) {
            this.helper = helper;
            this.start = start;
            this.animal = LandPathGameTests.walker(helper, type, start, 1);
            // Before its first tick a body takes a yaw with no turn.
            this.animal.setYRot(AHEAD);
            this.restart();
            helper.onEachTick(this::tick);
        }

        /** Forgets all steps up to now. */
        void restart() {
            this.places.clear();
            this.steps.clear();
            this.places.add(this.place());
            this.turned = 0;
            this.lastYaw = this.animal.getYRot();
        }

        private void tick() {
            Vec3 now = this.place();
            this.steps.add(now.subtract(this.places.getLast()).horizontalDistance());
            this.places.add(now);
            this.turned += Mth.degreesDifferenceAbs(this.lastYaw, this.animal.getYRot());
            this.lastYaw = this.animal.getYRot();
            if (this.modifier > 0) {
                Vec3 at = this.animal.position();
                this.animal
                        .getMoveControl()
                        .setWantedPosition(at.x + AHEAD_BLOCKS, at.y, at.z, this.modifier);
            }
        }

        /** Lets it walk straight ahead from now on, at a pace, to no goal. */
        void sendAhead(double pace) {
            this.modifier = pace;
        }

        /** Its goal is gone. */
        void letGo() {
            this.modifier = 0;
            this.freeFrom = this.steps.size();
        }

        /** Lets it walk straight ahead from now on at its stroll. */
        void stroll() {
            this.sendAhead(this.animal.paceModifier(Dinosaur.STROLL));
        }

        /** Sends it to a goal at its run, after prey there. */
        void sprintTo(BlockPos goal) {
            WalkScenes.letSprintAfterPrey(this.helper, this.animal, goal);
            this.sendTo(goal, this.animal.runModifier());
        }

        void sendTo(BlockPos goal, double pace) {
            this.path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.helper.assertTrue(this.path.canReach(), this.animal + " finds no way");
            this.animal.getNavigation().setSpeedModifier(pace);
        }

        /** Sends it on a given path: straight from each place to the next one. */
        void sendAlong(List<BlockPos> places, double pace) {
            List<Node> nodes = new ArrayList<>();
            BlockPos at = places.getFirst();
            this.addNode(nodes, at);
            for (BlockPos next : places) {
                while (!at.equals(next)) {
                    at =
                            at.offset(
                                    Integer.signum(next.getX() - at.getX()),
                                    0,
                                    Integer.signum(next.getZ() - at.getZ()));
                    this.addNode(nodes, at);
                }
            }
            this.path = new Path(nodes, this.helper.absolutePos(at), true);
            this.animal.getNavigation().moveTo(this.path, pace);
        }

        private void addNode(List<Node> nodes, BlockPos place) {
            BlockPos pos = this.helper.absolutePos(place);
            Node node = new Node(pos.getX(), pos.getY(), pos.getZ());
            node.type = PathType.WALKABLE;
            nodes.add(node);
        }

        void assertRestsAtGoal() {
            this.helper.assertTrue(this.path.isDone(), this.animal + " is still on its way");
            this.helper.assertTrue(this.lastStep() < STILL, this.animal + " still moves");
        }

        /** Its place in the arena. */
        Vec3 place() {
            return LandPathGameTests.relative(this.helper, this.animal);
        }

        /** The place to which the path leads the middle of its body, in the arena. */
        Vec3 goalMiddle() {
            Vec3 end = this.path.getEntityPosAtNode(this.animal, this.path.getNodeCount() - 1);
            return this.helper.relativeVec(end);
        }

        double lastStep() {
            return this.steps.isEmpty() ? 0 : this.steps.getDouble(this.steps.size() - 1);
        }

        /** The ticks from the first one in which it moves to the first one at its speed. */
        int ticksToSpeed(double speed) {
            int first = 0;
            while (first < this.steps.size() && this.steps.getDouble(first) < STILL) {
                first++;
            }
            int last = first;
            while (last < this.steps.size() && this.steps.getDouble(last) < AT_SPEED * speed) {
                last++;
            }
            this.helper.assertTrue(
                    last < this.steps.size(), this.animal + " never comes to " + speed);
            return last - first + 1;
        }

        /** The ticks from the first one in which it gets slower to the first one at rest. */
        int ticksToRest(double speed) {
            double steady = this.steps.getDouble(this.freeFrom - 1);
            this.helper.assertTrue(
                    Math.abs(steady - speed) < 0.05 * speed,
                    this.animal + " walks at " + steady + ", not at " + speed);
            int first = this.freeFrom;
            while (first < this.steps.size() && this.steps.getDouble(first) > 0.995 * steady) {
                first++;
            }
            int last = first;
            while (last < this.steps.size() && this.steps.getDouble(last) > AT_REST * speed) {
                last++;
            }
            this.helper.assertTrue(last < this.steps.size(), this.animal + " never rests");
            return last - first + 1;
        }

        /** The most speed that it lost from one tick to the next. */
        double greatestFall(Where where) {
            double greatest = 0;
            for (int i = 1; i < this.steps.size(); i++) {
                if (where.test(this.places.get(i))) {
                    double fall = this.steps.getDouble(i - 1) - this.steps.getDouble(i);
                    greatest = Math.max(greatest, fall);
                }
            }
            return greatest;
        }

        /** The most speed that it gained from one tick to the next. */
        double greatestRise() {
            double greatest = 0;
            for (int i = 1; i < this.steps.size(); i++) {
                greatest =
                        Math.max(greatest, this.steps.getDouble(i) - this.steps.getDouble(i - 1));
            }
            return greatest;
        }

        double greatestStep(Where where) {
            double greatest = 0;
            for (int i = 0; i < this.steps.size(); i++) {
                if (where.test(this.places.get(i + 1))) {
                    greatest = Math.max(greatest, this.steps.getDouble(i));
                }
            }
            return greatest;
        }

        /** Infinite when it never was there. */
        double leastStep(Where where) {
            double least = Double.POSITIVE_INFINITY;
            for (int i = 0; i < this.steps.size(); i++) {
                if (where.test(this.places.get(i + 1))) {
                    least = Math.min(least, this.steps.getDouble(i));
                }
            }
            return least;
        }

        double walkedBlocks() {
            double walked = 0;
            for (int i = 0; i < this.steps.size(); i++) {
                walked += this.steps.getDouble(i);
            }
            return walked;
        }

        double turnedDegrees() {
            return this.turned;
        }
    }
}
