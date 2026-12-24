package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.TurnIntent;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the turns of an animal (F2.2): in tight ground it steps through a turn where it
 * stands, in a lane with no room for the turn it backs out, and at a run it swings wide. Run a test
 * with {@code /test run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animals have no behaviours: each goes only where the test sends it. A test reads their
 * places, their yaw and what the clients get, and asks no class that it judges.
 */
public final class TurnGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;

    private static final float WEST = 90;
    private static final float EAST = -90;
    private static final float NORTH = 180;

    /** The walls of a lane go from here to higher x. The trunk of no animal is lower than one. */
    private static final int LANE_X = 2;

    private static final int WALL_BLOCKS = 3;

    /**
     * Where an animal stands in a lane that ends at {@link #LANE_X}: the trunk of an adult
     * Triceratops, which reaches 2.01 blocks round its middle, is clear of the end.
     */
    private static final double LANE_START_X = 5.2;

    /** An animal that turns on the spot stays within this many blocks. */
    private static final double SPOT_BLOCKS = 0.3;

    /** The least ground speed of a walk, 0.0279, less the rounding error. In blocks per tick. */
    private static final double WALK_FLOOR = 0.0278;

    /** A slower turn may go with still legs, in degrees per tick (the plan's rule). */
    private static final double STILL_TURN_DEGREES = 1;

    private TurnGameTests() {
        throw new AssertionError("No TurnGameTests instances");
    }

    // Tight ground.

    /**
     * Two dead ends with an adult in each that looks at the end. The turn needs 2.01 blocks on each
     * side: a lane 5 wide has 2.5, and one 3 wide has 1.5. The second animal walks backward until
     * its trunk is out of the lane.
     */
    public static void anAdultTriceratopsTurnsRoundInADeadEndFiveWideAndBacksOutOfOneThreeWide(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        int lastX = 8;
        Lane wide = new Lane(helper, 3, 7, lastX);
        Lane narrow = new Lane(helper, 13, 15, lastX);
        Turner first = wide.animal(EntityInit.TRICERATOPS.get(), 1);
        Turner second = narrow.animal(EntityInit.TRICERATOPS.get(), 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            first.walkTo(new BlockPos(18, FLOOR_Y, 5));
                            second.walkTo(new BlockPos(18, FLOOR_Y, 14));
                        })
                .thenWaitUntil(() -> {
                    first.assertCameTo(17);
                    second.assertCameTo(17);
                })
                .thenExecute(() -> {
                    first.assertTurnedOnTheSpot();
                    second.assertBackedToTurn(lastX + 1 + 1.0, 14);
                })
                .thenSucceed();
    }

    /**
     * In play a walk ends after some seconds, and the next one begins a little later: an animal
     * needs three walks for this lane. In the pauses it stands, and once it gets a point ahead of
     * it. Neither ends its way out, so it never turns round between the walls: its trunk, two boxes
     * that swing with its body, lies in no wall. In a pause it does not begin to back by itself.
     *
     * <p>A reverse has 60 ticks and its end one more, so the third one runs from tick 123 to 183.
     * The first walk ends at 170: the animal stands for the last 27 of the 40 ticks of the pause,
     * and the point ahead comes in them, at 185 to 195. The next walk begins at 210, before the
     * wait of 100 ticks between two reverses is over.
     */
    public static void aTriceratopsThatPausesInALaneThreeWideBacksOutBeforeItTurns(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        int lastX = 10;
        Lane narrow = new Lane(helper, 13, 15, lastX);
        Turner turner = narrow.animal(EntityInit.TRICERATOPS.get(), 1);
        helper.onEachTick(() -> narrow.assertHoldsNoTrunk(turner.animal));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS, () -> turner.walkWithPausesTo(new BlockPos(18, FLOOR_Y, 14)))
                .thenWaitUntil(() -> turner.assertCameTo(17))
                .thenExecute(() -> turner.assertBackedToTurn(lastX + 1 + 1.0, 16))
                .thenSucceed();
    }

    /**
     * The meal at the closed end of a lane ends with a step back from the food, and that is no
     * reason to wait with the way out: the animal backs on to the mouth of the lane and turns
     * there. It has its own brain here; the test gives it only the place to go to.
     */
    public static void aTriceratopsThatAteAtTheEndOfALaneThreeWideBacksOutBeforeItTurns(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        int lastX = 10;
        Lane narrow = new Lane(helper, 13, 15, lastX);
        BlockPos feeder = new BlockPos(LANE_X + 1, FLOOR_Y, 14);
        Meal.placeFeeder(helper, feeder, Items.WHEAT);
        BlockPos start = new BlockPos(9, FLOOR_Y, 14);
        Meal meal = new Meal(helper, EntityInit.TRICERATOPS.get(), start, Direction.WEST);
        ReverseWatch[] watch = new ReverseWatch[1];
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        meal.walkToFeeder(sequence);
        sequence.thenWaitUntil(meal::assertFed)
                .thenExecute(() -> {
                    watch[0] = new ReverseWatch(meal.animal());
                    helper.onEachTick(() -> {
                        watch[0].tick();
                        sendOut(helper, meal, new BlockPos(18, FLOOR_Y, 14));
                        // At the food its trunk may touch the end of the lane.
                        if (Mth.degreesDifferenceAbs(meal.animal().yBodyRot, WEST) > 20) {
                            narrow.assertHoldsNoTrunk(meal.animal());
                        }
                    });
                })
                .thenWaitUntil(
                        () -> helper.assertFalse(meal.isEating(), "it does not end its meal"))
                .thenExecute(() ->
                        helper.assertTrue(
                                meal.animal().getEntityData().get(Dinosaur.REVERSING),
                                "it does not step back from its food"))
                .thenWaitUntil(() -> {
                    double x = LandPathGameTests.relative(helper, meal.animal()).x;
                    helper.assertTrue(x > 16, "it came only to x " + x);
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            watch[0].starts >= 2, "it began to back only " + watch[0].starts);
                    meal.end();
                })
                .thenSucceed();
    }

    /** Gives an animal with a brain a walk to a place, as soon as it has none and does not eat. */
    private static void sendOut(GameTestHelper helper, Meal meal, BlockPos goal) {
        Dinosaur animal = meal.animal();
        if (animal.isAlive()
                && !meal.isEating()
                && !BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET)) {
            BrainUtil.setMemory(
                    animal,
                    MemoryModuleType.WALK_TARGET,
                    new WalkTarget(helper.absolutePos(goal), 1F, 0));
        }
    }

    /** Half the animal needs half the room: 1 block on each side in the lane 3 wide. */
    public static void aHalfSizeOneTurnsInTheOneThreeWide(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Lane narrow = new Lane(helper, 13, 15, 8);
        Turner young = narrow.animal(EntityInit.TRICERATOPS.get(), 0.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            GrowthGameTests.assertNear(
                                    helper,
                                    BodyMass.sizeRatio(young.animal),
                                    0.5,
                                    0.06,
                                    "its size");
                            young.walkTo(new BlockPos(18, FLOOR_Y, 14));
                        })
                .thenWaitUntil(() -> young.assertCameTo(17))
                .thenExecute(young::assertTurnedOnTheSpot)
                .thenSucceed();
    }

    /**
     * Two lanes 5 wide with the same animal at the same place in each, and in one of them a fence
     * post where its chest goes through in the turn. It looks a little to the side of the post, so
     * the shorter way round is on that side.
     */
    public static void aSinglePostInsideTheTurnMakesTheAdultBackOut(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        int lastX = 13;
        Lane withPost = new Lane(helper, 3, 7, lastX);
        Lane free = new Lane(helper, 13, 17, lastX);
        BlockPos post = new BlockPos(5, FLOOR_Y, 7);
        helper.setBlock(post, Blocks.OAK_FENCE);
        withPost.addSolid(new AABB(5.375, FLOOR_Y, 7.375, 5.625, FLOOR_Y + 1.5, 7.625));
        Turner first = withPost.animal(EntityInit.TRICERATOPS.get(), 1);
        Turner second = free.animal(EntityInit.TRICERATOPS.get(), 1);
        first.place(new Vec3(LANE_START_X, FLOOR_Y, 5.9), WEST - 10);
        second.place(new Vec3(LANE_START_X, FLOOR_Y, 15.9), WEST - 10);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            first.goStraightTo(20, 5.9);
                            second.goStraightTo(20, 15.9);
                        })
                .thenWaitUntil(() -> {
                    first.assertCameTo(16);
                    second.assertCameTo(16);
                })
                .thenExecute(() -> {
                    first.assertBackedToTurn(LANE_START_X + 1, lastX - 2);
                    second.assertTurnedOnTheSpot();
                })
                .thenSucceed();
    }

    /** A closed pen 9 blocks wide; its trunk needs 6.15 for the turn. */
    public static void aBrachiosaurusThatTurnsRoundInAPenStepsThroughTheTurn(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        int lastX = 20;
        Lane pen = new Lane(helper, 8, 16, lastX);
        pen.fill(lastX, lastX, 8, 16);
        Turner animal = pen.animal(EntityInit.BRACHIOSAURUS.get(), 1);
        animal.place(new Vec3(8, FLOOR_Y, 12.5), WEST);
        animal.watchLegs();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> animal.walkTo(new BlockPos(15, FLOOR_Y, 12)))
                .thenWaitUntil(() -> animal.assertCameTo(14))
                .thenExecute(() -> {
                    animal.assertTurnedOnTheSpot();
                    helper.assertTrue(
                            animal.steppedDegrees > 90,
                            "its legs stepped through only " + animal.steppedDegrees + " degrees");
                })
                .thenSucceed();
    }

    /**
     * A wall right behind an adult in a lane 3 wide: it can neither back nor turn round freely. It
     * tries to back at most twice, and then walks slowly through the turn. With a new try in each
     * tick it went back and forward 62 times.
     */
    public static void aTriceratopsWithAWallRightBehindItTurnsWithNoShuffle(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Lane narrow = new Lane(helper, 13, 15, 8);
        narrow.fill(7, 7, 13, 15);
        Turner turner = narrow.animal(EntityInit.TRICERATOPS.get(), 1);
        // Its box is 1.67 blocks wide.
        turner.place(new Vec3(7 - 0.84, FLOOR_Y, 14.5), WEST);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> turner.goStraightTo(20, 14.5))
                // Up to two tries to back, and 54 ticks for its half turn.
                .thenExecuteAfter(
                        70,
                        () -> {
                            turner.assertFaces(EAST, "with a wall behind it");
                            helper.assertTrue(
                                    turner.reverseStarts <= 2,
                                    "it began to back " + turner.reverseStarts + " times");
                        })
                .thenSucceed();
    }

    /**
     * The look of a standing animal turns its body and not its yaw. The turn on the spot after it
     * goes on from there: the body never swings back to its old direction first.
     */
    public static void aTurnOnTheSpotBeginsFromTheWayThatTheBodyFaces(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        Lane wide = new Lane(helper, 3, 7, 13);
        Turner turner = wide.animal(EntityInit.TRICERATOPS.get(), 1);
        ChunkLoadWatch.guard(helper);
        float[] left = {180};
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> turner.lookTo(LANE_START_X, -5))
                .thenExecuteAfter(
                        120,
                        () -> {
                            left[0] = Mth.degreesDifferenceAbs(turner.animal.yBodyRot, EAST);
                            helper.assertTrue(
                                    left[0] < 130, "its look turned its body only to " + left[0]);
                            turner.goStraightTo(20, 5.5);
                        })
                .thenExecuteFor(
                        40,
                        () -> {
                            float now = Mth.degreesDifferenceAbs(turner.animal.yBodyRot, EAST);
                            helper.assertTrue(
                                    now <= left[0] + 1,
                                    "its body swings back, from " + left[0] + " to " + now);
                            left[0] = now;
                        })
                .thenExecute(() -> turner.assertFaces(EAST, "after its look"))
                .thenSucceed();
    }

    /**
     * An adult has 3 blocks beside it in a pen 9 wide, and 9 in the middle of the free arena. Side
     * room is measured to 5.5 blocks, so a threshold above that would read tight everywhere.
     */
    public static void anAdultBrachiosaurusReadsTightGroundInAPenAndNotInTheOpen(
            GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        double middle = LandPathGameTests.MIDDLE_ROW + 0.5;
        Vec3 start = new Vec3(middle, FLOOR_Y, middle);
        Turner[] turner = new Turner[1];
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (boolean isPen : new boolean[] {true, false}) {
            sequence.thenExecute(
                            () -> {
                                fillLaneSides(helper, 9, isPen ? Blocks.STONE : Blocks.AIR);
                                turner[0] = new Turner(helper, EntityInit.BRACHIOSAURUS.get(), 1);
                                turner[0].place(start, WEST);
                            })
                    .thenExecuteAfter(
                            STAND_TICKS,
                            () -> {
                                HerdMoveControl control =
                                        (HerdMoveControl) turner[0].animal.getMoveControl();
                                helper.assertValueEqual(
                                        control.tightGround(),
                                        isPen,
                                        "tight ground " + (isPen ? "in the pen" : "in the open"));
                                turner[0].animal.discard();
                            });
        }
        sequence.thenSucceed();
    }

    // The legs.

    /**
     * Each species turns round in a lane just wide enough for it, turns to its side in the open,
     * and turns its body after its look while it stands. A turn of more than 1 degree in a tick
     * needs the turn intent, by which the clients move the legs, or a walk.
     */
    public static void noSpeciesTurnsWithStillLegs(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        addStillLegsCheck(helper, sequence, EntityInit.VELOCIRAPTOR.get(), 3, 60);
        addStillLegsCheck(helper, sequence, EntityInit.GALLIMIMUS.get(), 3, 60);
        addStillLegsCheck(helper, sequence, EntityInit.DILOPHOSAURUS.get(), 5, 75);
        addStillLegsCheck(helper, sequence, EntityInit.TYRANNOSAURUS_REX.get(), 5, 90);
        addStillLegsCheck(helper, sequence, EntityInit.TRICERATOPS.get(), 5, 90);
        addStillLegsCheck(helper, sequence, EntityInit.BRACHIOSAURUS.get(), 7, 90);
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * Adds the checks of one species.
     *
     * @param laneBlocks how wide its lane is
     * @param turnTicks the time of each turn. The longest animal needs 79 ticks for a half turn on
     *     the spot, and its body lags some more. A small one would be past its point by then, and
     *     on its way back
     */
    private static void addStillLegsCheck(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            int laneBlocks,
            int turnTicks) {
        // A heavy animal needs up to 30 ticks to stand after a walk.
        int restTicks = 40;
        double middle = LandPathGameTests.MIDDLE_ROW + 0.5;
        Vec3 start = new Vec3(middle, FLOOR_Y, middle);
        Turner[] turner = new Turner[1];
        sequence.thenExecute(
                        () -> {
                            fillLaneSides(helper, laneBlocks, Blocks.STONE);
                            turner[0] = new Turner(helper, type, 1);
                            turner[0].place(start, WEST);
                            turner[0].watchLegs();
                        })
                .thenExecuteAfter(STAND_TICKS, () -> turner[0].goStraightTo(middle + 6, middle))
                .thenExecuteAfter(
                        turnTicks,
                        () -> {
                            turner[0].assertFaces(EAST, "in its lane");
                            turner[0].assertStepped(90, "in its lane");
                            fillLaneSides(helper, laneBlocks, Blocks.AIR);
                            turner[0].stand();
                        })
                .thenExecuteAfter(
                        restTicks,
                        () -> {
                            turner[0].moveTo(start);
                            turner[0].goStraightTo(middle, middle - 10);
                        })
                .thenExecuteAfter(
                        turnTicks,
                        () -> {
                            turner[0].assertFaces(NORTH, "in the open");
                            turner[0].assertStepped(1, "in the open");
                            turner[0].stand();
                        })
                .thenExecuteAfter(
                        restTicks,
                        () -> {
                            turner[0].moveTo(start);
                            turner[0].lookTo(middle + 8, middle);
                        })
                .thenExecuteAfter(
                        turnTicks,
                        () -> {
                            turner[0].assertStepped(20, "after its look");
                            turner[0].animal.discard();
                        });
    }

    /** Sets or clears two walls along x, with a lane between them in the middle of the arena. */
    private static void fillLaneSides(GameTestHelper helper, int laneBlocks, Block block) {
        int side = laneBlocks / 2 + 1;
        for (int x = 5; x <= 19; x++) {
            for (int up = 0; up < WALL_BLOCKS; up++) {
                int y = FLOOR_Y + up;
                helper.setBlock(new BlockPos(x, y, LandPathGameTests.MIDDLE_ROW - side), block);
                helper.setBlock(new BlockPos(x, y, LandPathGameTests.MIDDLE_ROW + side), block);
            }
        }
    }

    /**
     * A herd member walks at a wall until the guard of its herd holds it there. Then its next point
     * is at its side. The guard takes its speed and not its turn, and the turn has steps.
     */
    public static void anAnimalHeldAtAWallStillTurnsToItsNextPoint(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        for (int up = 0; up < WALL_BLOCKS; up++) {
            LandPathGameTests.fillLine(
                    helper,
                    LandPathGameTests.BANK_X,
                    FLOOR_Y + up,
                    Blocks.STONE.defaultBlockState());
        }
        double row = LandPathGameTests.MIDDLE_ROW + 0.5;
        Turner turner = new Turner(helper, EntityInit.TRICERATOPS.get(), 1);
        turner.place(new Vec3(8, FLOOR_Y, row), EAST);
        Dinosaur mate =
                LandPathGameTests.walker(
                        helper, EntityInit.TRICERATOPS.get(), LandPathGameTests.START.south(7), 1);
        ServerLevel level = helper.getLevel();
        for (Dinosaur member : List.of(turner.animal, mate)) {
            new JoinGroup<Dinosaur>().tryStart(level, member, level.getGameTime());
        }
        HerdMoveControl control = (HerdMoveControl) turner.animal.getMoveControl();
        turner.watchLegs();
        int[] stepsAtTheWall = {0};
        helper.onEachTick(() -> {
            boolean isHeld = control.wallBlockedTicks() > 0;
            boolean steps = turner.animal.getTurnIntent() != TurnIntent.NONE;
            stepsAtTheWall[0] += isHeld && steps ? 1 : 0;
        });
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            helper.assertTrue(
                                    GroupManager.groupOf(turner.animal) != null, "it has no herd");
                            turner.goStraightTo(20, row);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                control.wallBlockedTicks() >= 10, "the guard does not hold it"))
                .thenExecute(() -> turner.goStraightTo(turner.relative().x, 3))
                .thenExecuteAfter(
                        45,
                        () -> {
                            turner.assertFaces(NORTH, "at the wall");
                            helper.assertTrue(
                                    stepsAtTheWall[0] > 0,
                                    "it took no step of its turn while the guard held it");
                        })
                .thenWaitUntil(
                        () -> helper.assertTrue(turner.relative().z < 6, "it is still on its way"))
                .thenSucceed();
    }

    // The turning circle.

    /**
     * The real way of the animal through the middle part of the quarter circle, against the angle
     * that it turned there. The runs are 6.5 and 7.5 blocks per second.
     */
    public static void
            atFullRunOnAQuarterCircleATyrannosaurusHasARadiusOfFourToSixBlocksAndARaptorOfOneAndAHalfToThree(
                    GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        addQuarterCircle(helper, sequence, EntityInit.TYRANNOSAURUS_REX.get(), 6.5 / 20, 4, 6);
        addQuarterCircle(helper, sequence, EntityInit.VELOCIRAPTOR.get(), 7.5 / 20, 1.5, 3);
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    private static void addQuarterCircle(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            double runSpeed,
            double leastRadius,
            double mostRadius) {
        Turner[] turner = new Turner[1];
        sequence.thenExecute(
                        () -> {
                            turner[0] = new Turner(helper, type, 1);
                            turner[0].place(new Vec3(3.5, FLOOR_Y, 4.5), EAST);
                            turner[0].makeFresh();
                        })
                .thenIdle(STAND_TICKS)
                .thenExecute(() -> turner[0].runStraightTo(20, 4.5))
                .thenWaitUntil(() -> turner[0].assertCameTo(11))
                .thenExecute(() -> {
                    helper.assertTrue(
                            turner[0].speed > 0.95 * runSpeed,
                            type + " runs at only " + turner[0].speed + " blocks per tick");
                    turner[0].circleTo(0);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                turner[0].circleDegrees() > 85,
                                type + " turned only " + turner[0].circleDegrees() + " degrees"))
                .thenExecute(() -> {
                    double radius = turner[0].circleRadius();
                    helper.assertTrue(
                            radius >= leastRadius && radius <= mostRadius,
                            type + " runs a circle with a radius of " + radius);
                    helper.assertTrue(
                            turner[0].slowestOnCircle > 0.9 * runSpeed,
                            type + " slowed down to " + turner[0].slowestOnCircle);
                    turner[0].animal.discard();
                });
    }

    /**
     * An animal that walks gets a point far behind it. It walks a curve there: in no tick does it
     * turn far, or stand. The width is that of a half circle at its walk, with some room for the
     * start and the end of the turn. Then it gets points right beside and behind it, nearer than
     * its circle. It comes to each, and walks round none of them. The Brachiosaurus has a wide
     * curve of its own in its species file, which it keeps when it hurries after its herd, and the
     * two small ones have a tight one.
     */
    public static void atWalkingPaceNoSpeciesSpinsOnTheSpot(GameTestHelper helper) {
        HerdGameTests.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        addCurveCheck(helper, sequence, EntityInit.VELOCIRAPTOR.get(), 1, 10.1, 0.9);
        addCurveCheck(helper, sequence, EntityInit.GALLIMIMUS.get(), 1, 7.5, 1.6);
        addCurveCheck(helper, sequence, EntityInit.DILOPHOSAURUS.get(), 1, 4.5, 2.8);
        addCurveCheck(helper, sequence, EntityInit.TRICERATOPS.get(), 1, 4.5, 1.6);
        addCurveCheck(helper, sequence, EntityInit.TYRANNOSAURUS_REX.get(), 1, 3, 3.9);
        addCurveCheck(helper, sequence, EntityInit.BRACHIOSAURUS.get(), 1, 2.5, 4.8);
        // The pace at which a follower catches up with its herd.
        addCurveCheck(helper, sequence, EntityInit.BRACHIOSAURUS.get(), 1.2, 2.5, 4.8);
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    private static void addCurveCheck(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            double modifier,
            double mostDegrees,
            double leastWidth) {
        // A heavy animal needs up to 30 ticks to stand after a walk.
        int restTicks = 40;
        double row = LandPathGameTests.MIDDLE_ROW + 0.5;
        Vec3 start = new Vec3(14, FLOOR_Y, row);
        Turner[] turner = new Turner[1];
        sequence.thenExecute(
                        () -> {
                            turner[0] = new Turner(helper, type, 1);
                            turner[0].place(start, WEST);
                        })
                .thenExecuteAfter(STAND_TICKS, () -> turner[0].goTo(2, row, modifier))
                .thenWaitUntil(() ->
                        helper.assertTrue(turner[0].relative().x < 10, type + " does not walk"))
                .thenExecute(() -> {
                    turner[0].beginTurn();
                    turner[0].goTo(20, row, modifier);
                })
                .thenWaitUntil(() -> turner[0].assertCameTo(16))
                .thenExecute(() -> {
                    turner[0].assertWalkedCurve(mostDegrees, leastWidth);
                    turner[0].stand();
                });
        for (Vec3 near : List.of(new Vec3(0.8, 0, 0), new Vec3(0.6, 0, -1), new Vec3(0, 0, -2.5))) {
            sequence.thenExecuteAfter(
                            restTicks,
                            () -> {
                                turner[0].moveTo(new Vec3(12, FLOOR_Y, row));
                                turner[0].beginTurn();
                                turner[0].goBeside(near);
                            })
                    .thenWaitUntil(() -> turner[0].assertAtPointWithNoCircle(near))
                    .thenExecute(() -> turner[0].stand());
        }
        sequence.thenExecute(() -> turner[0].animal.discard());
    }

    // The scene.

    /**
     * A dead end along x between two walls, from {@link #LANE_X} to a last column, with a wall at
     * its end. It judges the walk of each animal in it.
     */
    private static final class Lane {
        private final GameTestHelper helper;
        private final int firstRow;
        private final int lastRow;
        private final List<AABB> solids = new ArrayList<>();

        Lane(GameTestHelper helper, int firstRow, int lastRow, int lastX) {
            this.helper = helper;
            this.firstRow = firstRow;
            this.lastRow = lastRow;
            this.fill(LANE_X, LANE_X, firstRow, lastRow);
            this.fill(LANE_X, lastX, firstRow - 1, firstRow - 1);
            this.fill(LANE_X, lastX, lastRow + 1, lastRow + 1);
        }

        /** Sets a wall on the columns and the rows, the last ones too. */
        void fill(int firstX, int lastX, int firstZ, int lastZ) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(firstX, FLOOR_Y, firstZ),
                            new BlockPos(lastX, FLOOR_Y + WALL_BLOCKS - 1, lastZ))) {
                this.helper.setBlock(pos, Blocks.STONE);
            }
            this.addSolid(
                    new AABB(firstX, FLOOR_Y, firstZ, lastX + 1, FLOOR_Y + WALL_BLOCKS, lastZ + 1));
        }

        void addSolid(AABB solid) {
            this.solids.add(solid);
        }

        /**
         * Whether the trunk of an adult Triceratops is free of the walls, by the numbers of its
         * species file. It may touch a corner of the lane while it turns outside.
         */
        void assertHoldsNoTrunk(Dinosaur animal) {
            double touch = 0.15;
            Vec3 feet = this.helper.relativeVec(animal.position());
            Vec3 ahead = Vec3.directionFromRotation(0, animal.yBodyRot);
            for (double blocks : new double[] {1.17, -0.51}) {
                Vec3 middle = feet.add(ahead.scale(blocks));
                AABB trunk =
                        new AABB(
                                        middle.x - 0.835,
                                        feet.y + 0.9,
                                        middle.z - 0.835,
                                        middle.x + 0.835,
                                        feet.y + 2.81,
                                        middle.z + 0.835)
                                .deflate(touch);
                for (AABB solid : this.solids) {
                    this.helper.assertFalse(
                            trunk.intersects(solid),
                            "its trunk is in a wall at " + feet + ", body yaw " + animal.yBodyRot);
                }
            }
        }

        /** An animal in the middle of the lane that looks at its end. */
        Turner animal(EntityType<? extends Dinosaur> type, double fraction) {
            Turner turner = new Turner(this.helper, type, fraction);
            double middle = (this.firstRow + this.lastRow + 1) / 2.0;
            turner.place(new Vec3(LANE_START_X, FLOOR_Y, middle), WEST);
            turner.verdict = WalkVerdict.of(this.helper, this.solids);
            return turner;
        }
    }

    /**
     * One animal with no behaviours that a test sends to a point, and what it did in each tick. It
     * is "turned" from the tick in which it looks at most 60 degrees beside the east.
     */
    private static final class Turner {
        private static final double TURNED_DEGREES = 60;

        /** The point on a circle lies this far beside the heading, in degrees, and so far away. */
        private static final double CIRCLE_LEAD_DEGREES = 18;

        private static final double CIRCLE_LEAD_BLOCKS = 4;

        /** The part of a quarter circle in which the animal turns at a steady rate. */
        private static final double CIRCLE_FROM_DEGREES = 25;

        private static final double CIRCLE_TO_DEGREES = 65;

        final Dinosaur animal;
        private final GameTestHelper helper;
        private @Nullable WalkVerdict verdict;
        private boolean isLegWatched;

        /** What it does in each tick. */
        private Runnable errand = () -> {};

        private Vec3 start = Vec3.ZERO;
        private Vec3 lastPlace = Vec3.ZERO;
        private float lastYaw;
        private float lastBodyYaw;

        /** The way and the turn of this tick; the turn of the yaw or of the body, the larger. */
        private double speed;

        private double turn;
        private double fastestTurn;

        /** How far its body, which a player sees, turned with a turn intent and with no walk. */
        private double steppedDegrees;

        /** Where it was when it had turned to the east, and how far from its start until then. */
        private @Nullable Vec3 turnedAt;

        private double farthestBeforeTurn;

        /** How far its body was from its yaw when the yaw had turned to the east, in degrees. */
        private double bodyLag;

        private int reverseTicks;
        private int reverseStarts;
        private boolean wasReversing;

        /** Since {@link #beginTurn}: the way of its yaw, its fastest turn and its slowest step. */
        private Vec3 turnStart = Vec3.ZERO;

        private double turnedDegrees;
        private double fastestDrawnTurn;
        private double slowestInTurn;
        private double turnWidth;
        private Vec3 nearPoint = Vec3.ZERO;

        private float circleYaw;
        private double circleWay;
        private double circleTurn;
        private double slowestOnCircle = Double.POSITIVE_INFINITY;

        Turner(GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction) {
            this.helper = helper;
            this.animal = LandPathGameTests.walker(helper, type, LandPathGameTests.START, fraction);
            helper.onEachTick(this::tick);
        }

        // What the test tells it.

        /**
         * Puts the animal at a place, relative to the test, and turns all of it. Before its first
         * tick only: after it a dinosaur eases each change of its yaw.
         */
        void place(Vec3 at, float yaw) {
            Vec3 place = this.helper.absoluteVec(at);
            this.animal.snapTo(place.x, place.y, place.z, yaw, 0F);
            this.animal.setYBodyRot(yaw);
            this.animal.setYHeadRot(yaw);
            this.start = place;
            this.lastPlace = place;
            this.lastYaw = yaw;
            this.lastBodyYaw = yaw;
        }

        /** Moves the animal, which keeps its yaw, and starts to count its steps again. */
        void moveTo(Vec3 at) {
            Vec3 place = this.helper.absoluteVec(at);
            this.animal.snapTo(place);
            this.lastPlace = place;
            this.steppedDegrees = 0;
        }

        /** Begins to measure a turn that starts now. */
        void beginTurn() {
            this.turnStart = this.animal.position();
            this.turnedDegrees = 0;
            this.fastestDrawnTurn = 0;
            this.slowestInTurn = Double.POSITIVE_INFINITY;
            this.turnWidth = 0;
        }

        /** Walks to a point beside it: x to its left and z ahead, in blocks. */
        void goBeside(Vec3 way) {
            Vec3 ahead = Vec3.directionFromRotation(0, this.animal.getYRot());
            Vec3 left = new Vec3(ahead.z, 0, -ahead.x);
            this.nearPoint = this.animal.position().add(left.scale(way.x)).add(ahead.scale(way.z));
            Vec3 goal = this.nearPoint;
            this.errand =
                    () -> this.animal.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 1);
        }

        /** Fails the test in the first tick in which the animal turns with still legs. */
        void watchLegs() {
            this.isLegWatched = true;
        }

        /** A rested animal may run. */
        void makeFresh() {
            DinoNeedsUtils.setCurrentStamina(
                    this.animal, DinoNeedsUtils.getMaxStamina(this.animal));
        }

        void stand() {
            this.errand = () -> {};
        }

        /** Walks by paths, and asks for a new one when the last one ended before the goal. */
        void walkTo(BlockPos goal) {
            BlockPos place = this.helper.absolutePos(goal);
            this.errand =
                    () -> {
                        if (this.animal.getNavigation().isDone()
                                && this.animal.onGround()
                                && this.animal.getX() < place.getX()) {
                            Path path = this.animal.getNavigation().createPath(place, 0);
                            this.animal.getNavigation().moveTo(path, 1);
                        }
                    };
        }

        /**
         * Walks by paths as the brain has it: a walk of 170 ticks, and 40 until the next one. In
         * the middle of each pause it gets a point 3 blocks ahead of it for 10 ticks.
         */
        void walkWithPausesTo(BlockPos goal) {
            int walkTicks = 170;
            int pauseTicks = 40;
            this.walkTo(goal);
            Runnable walk = this.errand;
            int[] tick = {0};
            int[] startsBefore = {0};
            this.errand =
                    () -> {
                        int now = tick[0] % (walkTicks + pauseTicks);
                        tick[0]++;
                        if (now < walkTicks) {
                            walk.run();
                            return;
                        }
                        if (now == walkTicks) {
                            this.animal.getNavigation().stop();
                            startsBefore[0] = this.reverseStarts;
                        }
                        this.helper.assertValueEqual(
                                this.reverseStarts, startsBefore[0], "its reverses in a pause");
                        if (now >= walkTicks + 15 && now < walkTicks + 25) {
                            Vec3 point =
                                    this.animal
                                            .position()
                                            .add(
                                                    Vec3.directionFromRotation(
                                                                    0, this.animal.getYRot())
                                                            .scale(3));
                            this.animal
                                    .getMoveControl()
                                    .setWantedPosition(point.x, point.y, point.z, 1);
                        }
                    };
        }

        void goStraightTo(double x, double z) {
            this.goTo(x, z, 1);
        }

        void runStraightTo(double x, double z) {
            this.goTo(x, z, this.animal.runModifier());
        }

        private void goTo(double x, double z, double modifier) {
            Vec3 goal = this.helper.absoluteVec(new Vec3(x, FLOOR_Y, z));
            this.errand =
                    () ->
                            this.animal
                                    .getMoveControl()
                                    .setWantedPosition(goal.x, goal.y, goal.z, modifier);
        }

        void lookTo(double x, double z) {
            Vec3 goal =
                    this.helper.absoluteVec(new Vec3(x, FLOOR_Y + this.animal.getEyeHeight(), z));
            this.errand = () -> this.animal.getLookControl().setLookAt(goal.x, goal.y, goal.z);
        }

        /** Runs on a circle to a yaw, with its point always a little to that side. */
        void circleTo(float yaw) {
            this.circleYaw = this.animal.getYRot();
            double side = Math.signum(Mth.wrapDegrees(yaw - this.circleYaw));
            this.errand =
                    () -> {
                        float to = (float) (this.animal.getYRot() + side * CIRCLE_LEAD_DEGREES);
                        Vec3 goal =
                                this.animal
                                        .position()
                                        .add(
                                                Vec3.directionFromRotation(0, to)
                                                        .scale(CIRCLE_LEAD_BLOCKS));
                        this.animal
                                .getMoveControl()
                                .setWantedPosition(
                                        goal.x, goal.y, goal.z, this.animal.runModifier());
                    };
        }

        // What it did.

        private void tick() {
            if (!this.animal.isAlive()) {
                return;
            }
            if (this.verdict != null) {
                this.verdict.tick(this.animal);
            }
            Vec3 place = this.animal.position();
            float yaw = this.animal.getYRot();
            this.speed = place.subtract(this.lastPlace).horizontalDistance();
            double yawTurn = Mth.degreesDifferenceAbs(this.lastYaw, yaw);
            double bodyTurn = Mth.degreesDifferenceAbs(this.lastBodyYaw, this.animal.yBodyRot);
            this.turn = Math.max(yawTurn, bodyTurn);
            this.fastestTurn = Math.max(this.fastestTurn, yawTurn);
            if (this.animal.getTurnIntent() != TurnIntent.NONE && this.speed < WALK_FLOOR) {
                this.steppedDegrees += bodyTurn;
            }
            boolean isReversing = this.animal.getEntityData().get(Dinosaur.REVERSING);
            this.reverseStarts += isReversing && !this.wasReversing ? 1 : 0;
            this.wasReversing = isReversing;
            if (this.isLegWatched) {
                this.assertNoStillLegs();
            }
            this.measureTurn(place, yaw, yawTurn);
            this.followTurn(place, yaw);
            this.measureCircle(yaw, yawTurn);
            this.lastPlace = place;
            this.lastYaw = yaw;
            this.lastBodyYaw = this.animal.yBodyRot;
            this.errand.run();
        }

        private void measureTurn(Vec3 place, float yaw, double yawTurn) {
            this.turnedDegrees += yawTurn;
            this.fastestDrawnTurn = Math.max(this.fastestDrawnTurn, this.turn);
            this.turnWidth = Math.max(this.turnWidth, Math.abs(place.z - this.turnStart.z));
            if (Mth.degreesDifferenceAbs(yaw, EAST) > TURNED_DEGREES) {
                this.slowestInTurn = Math.min(this.slowestInTurn, this.speed);
            }
        }

        private void followTurn(Vec3 place, float yaw) {
            if (this.turnedAt != null) {
                return;
            }
            this.farthestBeforeTurn =
                    Math.max(
                            this.farthestBeforeTurn,
                            place.subtract(this.start).horizontalDistance());
            if (this.animal.getEntityData().get(Dinosaur.REVERSING)) {
                this.reverseTicks++;
            }
            if (Mth.degreesDifferenceAbs(yaw, EAST) <= TURNED_DEGREES) {
                this.turnedAt = place;
                this.bodyLag = Mth.degreesDifferenceAbs(yaw, this.animal.yBodyRot);
            }
        }

        private void measureCircle(float yaw, double yawTurn) {
            double turned = Mth.degreesDifferenceAbs(this.circleYaw, yaw);
            if (turned >= CIRCLE_FROM_DEGREES && turned <= CIRCLE_TO_DEGREES) {
                this.circleWay += this.speed;
                this.circleTurn += yawTurn;
                this.slowestOnCircle = Math.min(this.slowestOnCircle, this.speed);
            }
        }

        double circleDegrees() {
            return Mth.degreesDifferenceAbs(this.circleYaw, this.animal.getYRot());
        }

        double circleRadius() {
            return this.circleWay / Math.toRadians(this.circleTurn);
        }

        Vec3 relative() {
            return LandPathGameTests.relative(this.helper, this.animal);
        }

        // Checks.

        void assertCameTo(double x) {
            double now = this.relative().x;
            this.helper.assertTrue(now >= x, this.name() + " came only to x " + now);
        }

        void assertFaces(float yaw, String where) {
            float now = this.animal.getYRot();
            float body = this.animal.yBodyRot;
            this.helper.assertTrue(
                    Mth.degreesDifferenceAbs(now, yaw) < 20
                            && Mth.degreesDifferenceAbs(body, yaw) < 20,
                    this.name() + " has yaw " + now + " and body yaw " + body + " " + where);
        }

        /**
         * Whether it walked its turn on a curve.
         *
         * @param mostDegrees the most that its yaw or its drawn body may turn in one tick
         * @param leastWidth how far its curve goes to the side at least, in blocks
         */
        void assertWalkedCurve(double mostDegrees, double leastWidth) {
            this.assertBodyTurned();
            this.helper.assertTrue(
                    this.fastestDrawnTurn <= mostDegrees,
                    this.name() + " turned " + this.fastestDrawnTurn + " degrees in a tick");
            this.helper.assertTrue(
                    this.slowestInTurn >= WALK_FLOOR,
                    this.name() + " slowed down to " + this.slowestInTurn + " in its turn");
            this.helper.assertTrue(
                    this.turnWidth >= leastWidth,
                    this.name() + " walked a curve only " + this.turnWidth + " wide");
        }

        /** Whether it is at its near point, and turned less than once and a half on the way. */
        void assertAtPointWithNoCircle(Vec3 way) {
            this.helper.assertTrue(
                    this.turnedDegrees <= 540,
                    this.name() + " walks round and round a point at " + way);
            double blocks = this.nearPoint.subtract(this.animal.position()).horizontalDistance();
            this.helper.assertTrue(
                    blocks < 0.5, this.name() + " is " + blocks + " from its point at " + way);
        }

        /** Whether the legs stepped for a real part of the turn, so that the test saw one. */
        void assertStepped(double leastDegrees, String where) {
            this.helper.assertTrue(
                    this.steppedDegrees >= leastDegrees,
                    this.name() + " stepped through " + this.steppedDegrees + " degrees " + where);
        }

        /** The turn of this tick, against its walk and its turn intent. */
        private void assertNoStillLegs() {
            this.helper.assertTrue(
                    this.turn <= STILL_TURN_DEGREES
                            || this.speed >= WALK_FLOOR
                            || this.animal.getTurnIntent() != TurnIntent.NONE,
                    this.name() + " turned " + this.turn + " degrees in a tick with still legs");
        }

        void assertTurnedOnTheSpot() {
            this.assertBodyTurned();
            this.helper.assertValueEqual(this.reverseTicks, 0, "the ticks of its walk backward");
            this.helper.assertTrue(
                    this.farthestBeforeTurn <= SPOT_BLOCKS,
                    this.name() + " went " + this.farthestBeforeTurn + " blocks in its turn");
        }

        /**
         * Whether it turned round, and its body with its yaw: at 10 degrees per tick the body is 20
         * to 30 behind.
         */
        private void assertBodyTurned() {
            this.helper.assertTrue(this.turnedAt != null, this.name() + " never turned round");
            this.helper.assertTrue(
                    this.bodyLag <= 45,
                    this.name() + " turned its yaw, but its body is " + this.bodyLag + " behind");
        }

        /** Whether it walked backward to a place between two x, and turned there. */
        void assertBackedToTurn(double leastX, double mostX) {
            this.assertBodyTurned();
            this.helper.assertTrue(this.reverseTicks > 0, this.name() + " never walked backward");
            double x = this.helper.relativeVec(this.turnedAt).x;
            this.helper.assertTrue(
                    x >= leastX && x <= mostX, this.name() + " turned round at x " + x);
        }

        private String name() {
            return this.animal.getType().toShortString();
        }
    }
}
