package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.FenceAwareNavigation;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the low pose of the Tyrannosaurus (F2.2, rule 12): it gets under an opening 3 blocks
 * high, a hunter at once and a calm one only when there is no other way, and it stands up only
 * where it has its 4 blocks. Run a test with {@code /test run projectnublar:<name>}, where the name
 * is the method name in lower case.
 *
 * <p>The scene is an arena of 24 x 24 blocks with a wall across it, 4 blocks thick, with openings.
 * The animals have no behaviours: each goes only where the test sends it. In each tick {@link
 * WalkVerdict} looks that no part of the body is in a block, and each scene also looks at the pose:
 * under a roof that is lower than 4 blocks the animal is low, and an animal that is far from one is
 * not.
 */
public final class DuckGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The columns of the wall. */
    private static final int WALL_X = 10;

    private static final int WALL_END_X = 13;

    /** The rows of the opening on the straight way, and of the one beside it. */
    private static final int FIRST_ROW = 11;

    private static final int LAST_ROW = 13;

    private static final int OTHER_FIRST_ROW = 2;
    private static final int OTHER_LAST_ROW = 8;

    private static final int LAST = 22;

    /** So high no animal jumps or steps onto the wall. */
    private static final int WALL_ROWS = 6;

    /** The free height that a Tyrannosaurus needs to walk upright, and low. */
    private static final int UPRIGHT = 4;

    private static final int LOW = 3;

    private static final BlockPos START = new BlockPos(4, FLOOR_Y, 12);
    private static final BlockPos GOAL = new BlockPos(20, FLOOR_Y, 12);
    private static final BlockPos INSIDE = new BlockPos(12, FLOOR_Y, 12);

    /** Farther than this from a low roof no animal is low: a trunk length and a step, in blocks. */
    private static final double FAR_BLOCKS = 4;

    private static final double ARRIVAL_BLOCKS = 1.5;

    /** The amble of an adult, in blocks per tick: 2.25 blocks per second. */
    private static final double AMBLE = 2.25 / 20;

    /** After so many ticks in the pose a hunter has braked from its run (a guess). */
    private static final int BRAKE_TICKS = 30;

    private static final double TOLERANCE = 1.0E-3;

    private static final int WAIT_TICKS = 40;

    private DuckGameTests() {
        throw new AssertionError("No DuckGameTests instances");
    }

    private static EntityType<? extends Dinosaur> rex() {
        return EntityInit.TYRANNOSAURUS_REX.get();
    }

    // The way through.

    /** It walks upright up to the wall and behind it, and goes at its amble while it is low. */
    public static void aHuntingTyrannosaurusPassesAThreeHighOpening(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> scene.assertWasLow(true))
                .thenExecute(() -> helper.assertFalse(scene.animal.isCrouching(), "it stays low"))
                .thenSucceed();
    }

    /** The other opening has its full height. */
    public static void aCalmOneTakesTheOtherWay(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.openOther();
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> scene.assertWasLow(false))
                .thenSucceed();
    }

    public static void aCalmOneDucksWhenThereIsNoOtherWay(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> scene.assertWasLow(true))
                .thenSucceed();
    }

    /**
     * The other opening has its full height, but something holds the animal on that way. When its
     * tries are used up it looks for a low way. It is held for a moment more, and then it gets
     * through on that one.
     */
    public static void aCalmOneThatDoesNotGetOnUprightDucksAtLast(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.openOther();
        scene.spawn(rex());
        Vec3 place = scene.animal.position();
        int[] lowTicks = new int[1];
        helper.onEachTick(() -> {
            lowTicks[0] += scene.goesThroughLowOpening() ? 1 : 0;
            if (lowTicks[0] < 5) {
                scene.animal.setPos(place);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenExecute(() -> {
                    scene.assertGoesThrough(OTHER_FIRST_ROW, OTHER_LAST_ROW);
                    WalkTarget walk = new WalkTarget(helper.absolutePos(GOAL), 1F, 0);
                    BrainUtil.setMemory(scene.animal, MemoryModuleType.WALK_TARGET, walk);
                })
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> scene.assertWasLow(true))
                .thenSucceed();
    }

    /** Neither a calm one nor a hunter gets in. */
    public static void anOpeningTwoHighGivesNoWay(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW - 1);
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertNoWay(scene.walk(GOAL)))
                .thenWaitUntil(() -> scene.assertNoWay(scene.hunt(GOAL)))
                .thenIdle(WAIT_TICKS)
                .thenExecute(() -> scene.assertWasLow(false))
                .thenSucceed();
    }

    /** Its opening is 2 blocks high. One of 1 block is no way, and it never gets low. */
    public static void aVelociraptorDoesNotDuck(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(1);
        scene.spawn(EntityInit.VELOCIRAPTOR.get());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertNoWay(scene.hunt(GOAL)))
                .thenExecute(() -> scene.free(1, 2, WALL_X, WALL_END_X))
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> scene.assertWasLow(false))
                .thenSucceed();
    }

    /**
     * There is a low opening on the straight way and a high one beside it. The upright path of a
     * calm one and the low path of a hunter to the same goal are two.
     */
    public static void anUprightPathIsNotReusedForTheLowBody(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.openOther();
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenExecute(() -> scene.assertGoesThrough(OTHER_FIRST_ROW, OTHER_LAST_ROW))
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenExecute(() -> scene.assertGoesThrough(FIRST_ROW, LAST_ROW))
                .thenWaitUntil(() -> scene.assertWay(scene.askCalmly(GOAL)))
                .thenExecute(() -> scene.assertGoesThrough(OTHER_FIRST_ROW, OTHER_LAST_ROW))
                .thenSucceed();
    }

    // Under the roof.

    /** The second half of the wall is open up to 4 blocks: there it stands up, and not before. */
    public static void itStandsUpOnlyUnderFourBlocks(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        int high = WALL_X + 2;
        scene.free(LOW, UPRIGHT, high, WALL_END_X);
        scene.spawn(rex());
        double freeFrom = high + scene.animal.getBbWidth() / 2 + 2 * AMBLE;
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(() ->
                        helper.assertTrue(scene.place().x > freeFrom, "it is under the low half"))
                .thenExecute(() -> {
                    helper.assertTrue(scene.place().x < WALL_END_X + 1, "it is out already");
                    helper.assertFalse(scene.animal.isCrouching(), "it stays low");
                })
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenSucceed();
    }

    /** Somebody closes the way out, and then its hunt ends: it stands before the block, low. */
    public static void stoppedUnderTheRoofItStaysLow(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(scene::assertIsInside)
                .thenExecute(() -> scene.fill(15, 0, 1, 15, WALL_ROWS - 1, LAST))
                .thenIdle(WAIT_TICKS)
                .thenExecute(scene::endHunt)
                .thenIdle(WAIT_TICKS)
                .thenExecute(scene::assertStaysInside)
                .thenSucceed();
    }

    /** It keeps the pose with no order, and walks out in it with the next one. */
    public static void aCancelledOrderUnderTheRoofStaysLow(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(scene::assertIsInside)
                .thenExecute(scene::endHunt)
                .thenIdle(WAIT_TICKS)
                .thenExecute(scene::assertStaysInside)
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> helper.assertFalse(scene.animal.isCrouching(), "it stays low"))
                .thenSucceed();
    }

    public static void pushedUnderALowRoofItStaysDown(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.spawn(rex());
        double[] from = new double[1];
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(scene::assertIsInside)
                .thenExecute(scene::endHunt)
                .thenIdle(WAIT_TICKS)
                .thenExecute(() -> {
                    from[0] = scene.place().x;
                    scene.animal.setDeltaMovement(-0.3, 0, 0.1);
                })
                .thenIdle(WAIT_TICKS)
                .thenExecute(() -> {
                    helper.assertTrue(
                            scene.place().x < from[0] - 0.2,
                            "it was pushed only from " + from[0] + " to " + scene.place());
                    scene.assertStaysInside();
                })
                .thenSucceed();
    }

    // A low beam.

    /**
     * It stands in a passage with a low beam 3 blocks behind it and has to turn into the opening
     * beside it, so it goes backward up to the beam. It gets low for that, though the beam is not
     * on its path.
     */
    public static void aHunterGoesBackwardUnderALowBeam(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.fill(4, 0, 5, 4, WALL_ROWS - 1, 17);
        scene.fill(10, 0, 5, 10, WALL_ROWS - 1, 13);
        scene.fill(4, 0, 17, 10, WALL_ROWS - 1, 17);
        scene.beam(5, 9, 9, 9);
        scene.spawn(rex());
        Vec3 start = helper.absoluteVec(new Vec3(7, FLOOR_Y, 13));
        scene.animal.snapTo(start.x, start.y, start.z);
        WalkScenes.face(scene.animal, Direction.SOUTH.toYRot());
        BlockPos goal = new BlockPos(18, FLOOR_Y, 16);
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(goal)))
                .thenWaitUntil(() -> scene.assertIsAt(goal))
                .thenExecute(() -> scene.assertWasLow(true))
                .thenSucceed();
    }

    /** The passage is 7 blocks wide here, and the hunter stands one block beside its middle. */
    public static void aHunterTurnsOutOfAWidePassageIntoTheOpeningBesideIt(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.fill(4, 0, 5, 4, WALL_ROWS - 1, 17);
        scene.fill(12, 0, 5, 12, WALL_ROWS - 1, 13);
        scene.fill(4, 0, 17, 12, WALL_ROWS - 1, 17);
        scene.beam(5, 9, 11, 9);
        huntsFrom(scene, new Vec3(8, FLOOR_Y, 13), Direction.SOUTH, GOAL);
    }

    /** Its way leads round the end of a wall and then back toward the row of its start. */
    public static void aHunterRoundsALongWallAndGoesOnToItsGoal(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.fill(8, 0, 1, 8, WALL_ROWS - 1, 10);
        huntsFrom(scene, new Vec3(2, FLOOR_Y, 2), Direction.SOUTH, new BlockPos(21, FLOOR_Y, 5));
    }

    /** It comes so near its prey that it can bite it, also where it faces it from the side. */
    private static void huntsFrom(Scene scene, Vec3 place, Direction facing, BlockPos prey) {
        GameTestHelper helper = scene.helper;
        scene.spawn(rex());
        Vec3 start = helper.absoluteVec(place);
        scene.animal.snapTo(start.x, start.y, start.z);
        WalkScenes.face(scene.animal, facing.toYRot());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(prey)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                scene.animal.isWithinMeleeAttackRange(scene.animal.getTarget()),
                                "it is only at " + scene.place()))
                .thenSucceed();
    }

    /** Its order begins under a roof, so the first path is low, also under the beam behind it. */
    public static void aCalmOneGivesItsLowPathUpBehindTheRoof(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.beam(2, FIRST_ROW, 5, LAST_ROW);
        scene.beam(14, FIRST_ROW, 14, LAST_ROW);
        scene.spawn(rex());
        scene.animal.setPose(Pose.CROUCHING);
        WalkScenes.face(scene.animal, Direction.EAST.toYRot());
        helper.startSequence()
                .thenIdle(2)
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> scene.assertWasLow(true))
                .thenExecute(() ->
                        helper.assertTrue(
                                scene.lastLowX < WALL_X, "it was low at x " + scene.lastLowX))
                .thenSucceed();
    }

    /**
     * It has to go under the first beam, in a wall from one side of the field to the other. Round
     * the second one there is a way for the upright body.
     */
    public static void aCalmOneLooksForAnUprightWayBehindEachRoof(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        int wallX = 12;
        int beamX = 22;
        scene.fill(wallX, 0, 0, wallX, WALL_ROWS - 1, FIRST_ROW - 1);
        scene.fill(wallX, 0, LAST_ROW + 1, wallX, WALL_ROWS - 1, WalkScenes.FIELD_BLOCKS - 1);
        scene.beam(wallX, FIRST_ROW, wallX, LAST_ROW);
        scene.beam(beamX, FIRST_ROW, beamX, LAST_ROW);
        scene.spawn(rex());
        BlockPos goal = new BlockPos(30, FLOOR_Y, START.getZ());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.walk(goal)))
                .thenWaitUntil(() -> scene.assertIsAt(goal))
                .thenExecute(() -> scene.assertWasLow(true))
                .thenExecute(() ->
                        helper.assertTrue(
                                scene.lastLowX < beamX - FAR_BLOCKS,
                                "it was low at x " + scene.lastLowX))
                .thenSucceed();
    }

    /**
     * Behind the opening a Jeep fills a lane as wide as that. The calm animal has to go low and to
     * push the Jeep away: only a path for both leads out.
     */
    public static void aCalmOneFindsItsWayLowAndThroughAJeep(GameTestHelper helper) {
        Scene scene = behindAnOpeningWithAJeep(helper);
        helper.startSequence()
                .thenIdle(WAIT_TICKS)
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenExecute(scene::assertShovesVehicles)
                .thenSucceed();
    }

    /**
     * As {@link #aCalmOneFindsItsWayLowAndThroughAJeep}, with one search of the whole level in each
     * tick. The animal needs three of them one after the other: upright, low, and low through the
     * Jeep.
     */
    public static void aCalmOneFindsThatWayWithOneSearchInATickToo(GameTestHelper helper) {
        Scene scene = behindAnOpeningWithAJeep(helper);
        var oneSearch = new ServerConfigTestEnvironment("ai.path_budget_per_tick", "1");
        Object before = oneSearch.setup(helper.getLevel());
        TestCleanup budget =
                TestCleanup.atEnd(helper, () -> oneSearch.teardown(helper.getLevel(), before));
        helper.startSequence()
                .thenIdle(WAIT_TICKS)
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenExecute(scene::assertShovesVehicles)
                // Now: the next test can have a budget of its own, and would keep this one.
                .thenExecute(budget::close)
                .thenSucceed();
    }

    private static Scene behindAnOpeningWithAJeep(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        int laneEnd = 19;
        scene.fill(WALL_END_X + 1, 0, 5, laneEnd, WALL_ROWS - 1, FIRST_ROW - 1);
        scene.fill(WALL_END_X + 1, 0, LAST_ROW + 1, laneEnd, WALL_ROWS - 1, 19);
        VehicleEntity jeep = parkJeep(helper, new Vec3(16.5, FLOOR_Y, 12.5));
        helper.runBeforeTestEnd(jeep::discard);
        scene.spawn(rex());
        return scene;
    }

    /** Puts a finished Jeep somewhere that looks to the east. */
    private static VehicleEntity parkJeep(GameTestHelper helper, Vec3 place) {
        VehicleEntity jeep =
                VehicleKind.JEEP.entityType().create(helper.getLevel(), EntitySpawnReason.COMMAND);
        helper.assertTrue(jeep != null, "no Jeep was made");
        Vec3 at = helper.absoluteVec(place);
        jeep.snapTo(at.x, at.y, at.z, Direction.EAST.toYRot(), 0);
        jeep.completeParts();
        helper.assertTrue(helper.getLevel().addFreshEntity(jeep), "the Jeep is not in the level");
        jeep.ensureSections();
        return jeep;
    }

    // No roof.

    /** The straight line of its low path cuts the end of the wall. */
    public static void aHunterDoesNotDuckBesideAWall(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.fill(9, 0, 1, 9, WALL_ROWS - 1, 12);
        huntsUpright(scene);
    }

    public static void aHunterDoesNotDuckBetweenTrunks(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        for (int[] trunk : new int[][] {{8, 12}, {9, 7}, {12, 15}, {13, 10}, {16, 13}}) {
            scene.fill(trunk[0], 0, trunk[1], trunk[0], WALL_ROWS - 1, trunk[1]);
        }
        huntsUpright(scene);
    }

    /** It goes to the goal, which it faces at the start, and is never low. */
    private static void huntsUpright(Scene scene) {
        GameTestHelper helper = scene.helper;
        scene.spawn(rex());
        // Its place on a path, which is the corner of a block for a body two blocks wide.
        Vec3 start = helper.absoluteVec(new Vec3(START.getX(), FLOOR_Y, START.getZ()));
        scene.animal.snapTo(start.x, start.y, start.z);
        WalkScenes.face(scene.animal, Direction.EAST.toYRot());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenExecute(() -> scene.assertWasLow(false))
                .thenSucceed();
    }

    // A load.

    /** The save has the pose, so the animal is low right after the load. */
    public static void savedAndLoadedUnderTheRoofItIsLowBeforeItMoves(GameTestHelper helper) {
        loadsUnderTheRoof(helper, true);
    }

    /** With no pose in the save the blocks tell it, before the first move. */
    public static void afterARestartUnderTheRoofItIsStillLow(GameTestHelper helper) {
        loadsUnderTheRoof(helper, false);
    }

    private static void loadsUnderTheRoof(GameTestHelper helper, boolean isPoseSaved) {
        Scene scene = new Scene(helper);
        scene.wall(LOW);
        scene.spawn(rex());
        helper.startSequence()
                .thenWaitUntil(() -> scene.assertWay(scene.hunt(GOAL)))
                .thenWaitUntil(scene::assertIsInside)
                .thenExecute(() -> scene.reload(isPoseSaved))
                .thenIdle(WAIT_TICKS)
                .thenExecute(scene::assertStaysInside)
                .thenWaitUntil(() -> scene.assertWay(scene.walk(GOAL)))
                .thenWaitUntil(() -> scene.assertIsAt(GOAL))
                .thenSucceed();
    }

    /** The wall with its openings and the animal, judged in each tick. */
    private static final class Scene {
        private final GameTestHelper helper;
        private final List<AABB> lowRoofs = new ArrayList<>();
        private Dinosaur animal;

        /** The path of the last request; null before the first one, and while it is refused. */
        private @Nullable Path path;

        private boolean wasLow;
        private int lowTicks;

        /** The last column in which it was low. */
        private double lastLowX;

        Scene(GameTestHelper helper) {
            this.helper = helper;
            LandPathGameTests.setMorning(helper);
            WalkScenes.removeLeftoverDinosaurs(helper);
        }

        /** Builds the wall with one opening on the straight way. */
        void wall(int free) {
            this.fill(WALL_X, 0, 1, WALL_END_X, WALL_ROWS - 1, FIRST_ROW - 1);
            this.fill(WALL_X, 0, LAST_ROW + 1, WALL_END_X, WALL_ROWS - 1, LAST);
            this.fill(WALL_X, free, FIRST_ROW, WALL_END_X, WALL_ROWS - 1, LAST_ROW);
            if (free < UPRIGHT) {
                this.lowRoofs.add(new AABB(WALL_X, 0, FIRST_ROW, WALL_END_X + 1, 1, LAST_ROW + 1));
            }
        }

        /** Sets stone over the free height of a low body. */
        void beam(int fromX, int fromZ, int toX, int toZ) {
            this.fill(fromX, LOW, fromZ, toX, WALL_ROWS - 1, toZ);
            this.lowRoofs.add(new AABB(fromX, 0, fromZ, toX + 1, 1, toZ + 1));
        }

        /** Takes rows of the roof of the opening away. */
        void free(int fromRow, int toRow, int fromX, int toX) {
            this.set(fromX, fromRow, FIRST_ROW, toX, toRow - 1, LAST_ROW, false);
            if (toRow >= UPRIGHT) {
                this.lowRoofs.set(0, this.lowRoofs.getFirst().setMaxX(fromX));
            }
        }

        /** Opens the wall in full beside the first opening. */
        void openOther() {
            this.set(WALL_X, 0, OTHER_FIRST_ROW, WALL_END_X, WALL_ROWS - 1, OTHER_LAST_ROW, false);
        }

        /** Sets stone from one corner to the other; the rows count from the floor. */
        void fill(int fromX, int fromRow, int fromZ, int toX, int toRow, int toZ) {
            this.set(fromX, fromRow, fromZ, toX, toRow, toZ, true);
        }

        private void set(
                int fromX, int fromRow, int fromZ, int toX, int toRow, int toZ, boolean isStone) {
            BlockPos from = new BlockPos(fromX, FLOOR_Y + fromRow, fromZ);
            BlockPos to = new BlockPos(toX, FLOOR_Y + toRow, toZ);
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                this.helper.setBlock(pos, isStone ? Blocks.STONE : Blocks.AIR);
            }
        }

        void spawn(EntityType<? extends Dinosaur> type) {
            this.animal = GrowthGameTests.spawn(this.helper, type, START, 1);
            this.animal.setNoAi(false);
            this.animal.removeFreeWill();
            this.helper.onEachTick(this::tick);
        }

        /** Saves the animal, takes it away and loads it at its block. */
        void reload(boolean isPoseSaved) {
            CompoundTag saved = GrowthGameTests.save(this.helper, this.animal);
            CompoundTag own = saved.getCompoundOrEmpty("projectnublar");
            this.helper.assertTrue(own.getBooleanOr("low_pose", false), "no pose in " + own);
            if (!isPoseSaved) {
                own.remove("low_pose");
            }
            this.animal.discard();
            this.animal = WalkScenes.loadDinosaur(this.helper, rex(), saved, INSIDE);
            // The load of the tests turns it to the side wall.
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
            this.animal.removeFreeWill();
            // It has not ticked yet.
            if (isPoseSaved) {
                this.helper.assertTrue(this.animal.isCrouching(), "it loads upright");
                this.assertLowBox();
            }
        }

        // Its orders.

        /** Sends the animal as a sprint after prey, and returns the path. */
        @Nullable
        Path hunt(BlockPos goal) {
            return this.send(this.askAsHunter(goal), this.animal.runModifier());
        }

        /** Sends the animal calmly, and returns the path. */
        @Nullable
        Path walk(BlockPos goal) {
            return this.send(this.askCalmly(goal), 1);
        }

        private @Nullable Path send(@Nullable Path way, double modifier) {
            this.animal.getNavigation().moveTo(way, modifier);
            return way;
        }

        /** Asks for a path as a hunter. The path in use stays. */
        @Nullable
        Path askAsHunter(BlockPos goal) {
            WalkScenes.letSprintAfterPrey(this.helper, this.animal, goal);
            return this.ask(goal);
        }

        @Nullable
        Path askCalmly(BlockPos goal) {
            this.forgetPrey();
            return this.ask(goal);
        }

        private @Nullable Path ask(BlockPos goal) {
            this.path = this.animal.getNavigation().createPath(this.helper.absolutePos(goal), 0);
            return this.path;
        }

        void endHunt() {
            this.forgetPrey();
            this.animal.getNavigation().stop();
        }

        private void forgetPrey() {
            BrainUtil.setTargetOfEntity(this.animal, null);
            BrainUtil.clearMemory(this.animal, MemoryModuleType.WALK_TARGET);
        }

        // The checks.

        private void tick() {
            AABB body = this.animal.getBoundingBox();
            this.helper.assertTrue(
                    this.helper.getLevel().noBlockCollision(this.animal, body.deflate(TOLERANCE)),
                    "the body is in a block at " + this.place());
            boolean isLow = this.animal.isCrouching();
            this.wasLow |= isLow;
            this.lowTicks = isLow ? this.lowTicks + 1 : 0;
            this.lastLowX = isLow ? this.place().x : this.lastLowX;
            if (this.animal.tickCount < 2) {
                return;
            }
            double toRoof = this.wayToRoof();
            this.helper.assertTrue(
                    isLow || toRoof > 0 || !isRex(this.animal), "it is upright at " + this.place());
            this.helper.assertFalse(
                    isLow && toRoof > FAR_BLOCKS, "it is low far from a roof, at " + this.place());
            if (isLow) {
                this.assertLowBox();
                double back = this.animal.ownMoveControl().backPace();
                this.helper.assertTrue(
                        back <= AMBLE + TOLERANCE, "low, it may go backward at " + back);
            }
            this.helper.assertTrue(
                    this.lowTicks < BRAKE_TICKS
                            || Math.abs(this.animal.ownMoveControl().ownMove())
                                    <= AMBLE + TOLERANCE,
                    "it goes " + this.animal.ownMoveControl().ownMove() + " while it is low");
        }

        private static boolean isRex(Dinosaur animal) {
            return animal.getType() == EntityInit.TYRANNOSAURUS_REX.get();
        }

        /** How far the body is from the nearest low roof, in blocks; 0 under it. */
        private double wayToRoof() {
            // Where it was at the start of the last tick: then the pose was chosen.
            Vec3 old = this.helper.relativeVec(this.animal.oldPosition());
            double half = this.animal.getBbWidth() / 2 - 0.01;
            double nearest = Double.POSITIVE_INFINITY;
            for (AABB roof : this.lowRoofs) {
                double x = Math.max(roof.minX - old.x - half, old.x - half - roof.maxX);
                double z = Math.max(roof.minZ - old.z - half, old.z - half - roof.maxZ);
                nearest = Math.min(nearest, Math.max(0, Math.max(x, z)));
            }
            return nearest;
        }

        private void assertLowBox() {
            this.helper.assertTrue(
                    this.animal.getBbHeight() <= LOW && this.animal.getEyeHeight() < LOW,
                    "its box is " + this.animal.getBbHeight() + " high");
        }

        void assertWasLow(boolean isExpected) {
            this.helper.assertValueEqual(this.wasLow, isExpected, "whether it was low");
        }

        void assertWay(@Nullable Path way) {
            this.helper.assertTrue(way != null && way.canReach(), "there is no way");
        }

        void assertShovesVehicles() {
            var navigation = (FenceAwareNavigation) this.animal.getNavigation();
            this.helper.assertFalse(
                    navigation.goesRoundVehicles(), "its path leads round the vehicles");
        }

        void assertNoWay(@Nullable Path way) {
            this.helper.assertTrue(way != null, "the search waits");
            this.helper.assertFalse(way.canReach(), "there is a way");
        }

        /** Whether the path that it walks now goes through the wall on the straight way. */
        boolean goesThroughLowOpening() {
            Path way = this.animal.getNavigation().getPath();
            BlockPos corner = this.helper.absolutePos(BlockPos.ZERO);
            for (int i = 0; way != null && i < way.getNodeCount(); i++) {
                BlockPos node = way.getNodePos(i).subtract(corner);
                if (node.getX() == WALL_X) {
                    return node.getZ() >= FIRST_ROW && node.getZ() <= LAST_ROW;
                }
            }
            return false;
        }

        /** Whether the last path goes through the wall in these rows. */
        void assertGoesThrough(int firstRow, int lastRow) {
            int places = 0;
            BlockPos corner = this.helper.absolutePos(BlockPos.ZERO);
            for (int i = 0; i < this.path.getNodeCount(); i++) {
                BlockPos node = this.path.getNodePos(i).subtract(corner);
                if (node.getX() >= WALL_X && node.getX() <= WALL_END_X) {
                    places++;
                    this.helper.assertTrue(
                            node.getZ() >= firstRow && node.getZ() <= lastRow,
                            "the path goes through the wall at " + node);
                }
            }
            this.helper.assertTrue(places > 0, "the path does not go through the wall");
        }

        Vec3 place() {
            return this.helper.relativeVec(this.animal.position());
        }

        void assertIsAt(BlockPos goal) {
            double way = Vec3.atBottomCenterOf(goal).subtract(this.place()).horizontalDistance();
            this.helper.assertTrue(way < ARRIVAL_BLOCKS, "it is only at " + this.place());
        }

        /** Whether the middle of the body is in the third column of the wall. */
        void assertIsInside() {
            double x = this.place().x;
            this.helper.assertTrue(
                    x >= INSIDE.getX() && x < INSIDE.getX() + 1, "it is at " + this.place());
        }

        /** Whether the body is still under the roof, stands and is low. */
        void assertStaysInside() {
            Vec3 at = this.place();
            this.helper.assertTrue(
                    at.x > WALL_X && at.x < WALL_END_X + 1.5, "it is out of the wall, at " + at);
            this.helper.assertTrue(this.animal.isCrouching(), "it stands up at " + at);
            this.helper.assertValueEqual(
                    this.animal.ownMoveControl().ownMove(), 0.0, "its own move");
        }
    }
}
