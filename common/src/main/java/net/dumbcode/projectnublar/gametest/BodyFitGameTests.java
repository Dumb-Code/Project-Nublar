package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * GameTests of the box by which paths and walks test the way (F2.2): it is the box that the game
 * moves, at its real size. Run a test with {@code /test run projectnublar:<name>}, where the name
 * is the method name in lower case.
 *
 * <p>In most of the tests the animals have no behaviours: they go where the test sends them, by a
 * path ({@link LandPathGameTests#findPath}) or straight on ({@link #goStraight}). The arena is 24 x
 * 24 blocks with walls 4 high, and a wall or a row of a test goes from one side of it to the other.
 */
public final class BodyFitGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int MIDDLE_ROW = LandPathGameTests.MIDDLE_ROW;
    private static final BlockPos START = LandPathGameTests.START;

    /** The rows of blocks between the two side walls of the arena. */
    private static final int FIRST_ROW = 1;

    private static final int LAST_ROW = 22;

    /** The column of a wall, a fence or a row of blocks. The walks go to higher x. */
    private static final int WALL_X = LandPathGameTests.BANK_X;

    private static final int WALL_BLOCKS = 4;

    /** The place behind the wall to which the walks go. */
    private static final BlockPos BEHIND = new BlockPos(WALL_X + 5, FLOOR_Y, MIDDLE_ROW);

    /**
     * The pond: 13 x 13 blocks, 3 deep, so that a Triceratops swims in it and has room for its
     * circle of 4 blocks before the exit.
     */
    private static final int POND_FIRST = 5;

    private static final int POND_LAST = 17;
    private static final int POND_DEPTH = 3;

    /** The low gap: from the top of a stonecutter to the underside of a trapdoor, 2.25 blocks. */
    private static final double LOW_GAP_BOTTOM = FLOOR_Y + 9.0 / 16;

    private static final double LOW_GAP_TOP = FLOOR_Y + 2 + 13.0 / 16;

    /** The rows of the low gap. */
    private static final int LOW_GAP_FIRST = 11;

    private static final int LOW_GAP_LAST = 13;

    /** The rows of the free passage in the same wall. */
    private static final int PASSAGE_FIRST = 18;

    private static final int PASSAGE_LAST = 19;

    /** The west side of the rail of a fence, and of a wall between two walls, in their block. */
    private static final double FENCE_SIDE = 0.375;

    private static final double WALL_SIDE = 5.0 / 16;

    /** The yaw of an animal that looks to higher x. */
    private static final float EAST = -90;

    /**
     * The row of hoppers or walls along which a Brachiosaurus walks, 9 blocks long. Its path lies
     * one block beside the row, turns behind the last block and goes on along z. Between the row
     * and the way along z there is just the room that its circle of 6 blocks needs.
     */
    private static final int ROW_FIRST_X = 5;

    private static final int ROW_LAST_X = 13;
    private static final int ROW_Z = 14;

    /** Where a Gallimimus starts to walk to a bend, along x. It then slows down right before it. */
    private static final double BEND_START_X = 6.7;

    /** The column in which the path of a Gallimimus bends, right before a block. */
    private static final int BEND_X = 13;

    /** The last row of the paths round a bend. */
    private static final int BEND_END_Z = 19;

    /** Ticks for an animal to come from its start to the fence, and to press on there. */
    private static final int FENCE_TICKS = 160;

    /** The place of an animal, or the side of its body, in blocks. */
    private static final double TOLERANCE = 0.01;

    private BodyFitGameTests() {
        throw new AssertionError("No BodyFitGameTests instances");
    }

    // One box.

    /**
     * The banks are 2 blocks higher round the whole pond but for one exit, 3 blocks wide. With a
     * box of 2.25 blocks wide and 4.25 high no animal ever came out.
     */
    public static void fourTriceratopsLeaveTheWaterByAnExitThreeWide(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake lake =
                SwimLake.pit(helper, POND_FIRST, POND_LAST, POND_FIRST, POND_LAST, POND_DEPTH);
        lake.raiseBanks();
        lake.openBank(POND_LAST + 1, POND_LAST + 2, 10, 12);
        List<Dinosaur> animals = new ArrayList<>();
        for (int x : new int[] {7, 10}) {
            for (int z : new int[] {9, 12}) {
                Dinosaur animal = lake.dinosaur(EntityInit.TRICERATOPS.get(), 1, x, z);
                animals.add(animal);
            }
        }
        List<Dinosaur> inWater = new ArrayList<>(animals);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> animals.forEach(animal -> lake.assertMode(animal, Mode.SWIM)))
                .thenWaitUntil(() -> {
                    inWater.removeIf(BodyFitGameTests::standsOnLand);
                    helper.assertTrue(inWater.isEmpty(), "still in the water: " + inWater.size());
                })
                .thenExecute(() -> lake.end(animals.toArray(Dinosaur[]::new)))
                .thenSucceed();
    }

    private static boolean standsOnLand(Dinosaur animal) {
        return animal.waterMode() == Mode.LAND && animal.onGround() && !animal.isInWater();
    }

    /**
     * The gap is 4 blocks high, as high as a Triceratops needs, and a carpet lies on its ground: it
     * takes nothing off the head room. The animal has no room to step up a whole block there.
     */
    public static void aCarpetUnderARoofFourHighStopsNoTriceratops(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        WalkVerdict verdict = WalkVerdict.of(helper, placeWallWithGap(helper));
        for (int z = MIDDLE_ROW; z <= MIDDLE_ROW + 1; z++) {
            helper.setBlock(new BlockPos(WALL_X, FLOOR_Y, z), Blocks.MOSS_CARPET);
        }
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.TRICERATOPS.get(), START, 1);
        verdict.watch(animal);
        double[] highest = {0};
        helper.onEachTick(
                () -> highest[0] = Math.max(highest[0], relative(helper, animal).y - FLOOR_Y));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> sendBehindTheWall(helper, animal))
                .thenWaitUntil(() -> assertIsBehindTheWall(helper, animal))
                .thenExecute(() ->
                        GrowthGameTests.assertNear(
                                helper,
                                highest[0],
                                1.0 / 16,
                                TOLERANCE,
                                "how high it stood on the carpet"))
                .thenSucceed();
    }

    /**
     * The opening goes up to the top of the wall, because the animal needs 4 free blocks. Beside
     * the panel the body has 0.01 blocks to spare, and the wall has no other way through.
     */
    public static void aGallimimusWalksThroughAnOpenDoor(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper);
        clear(helper, MIDDLE_ROW, MIDDLE_ROW, WALL_BLOCKS);
        placeOpenDoor(helper, new BlockPos(WALL_X, FLOOR_Y, MIDDLE_ROW));
        int top = FLOOR_Y + WALL_BLOCKS;
        WalkVerdict verdict =
                WalkVerdict.of(
                        helper,
                        List.of(
                                wallBox(FLOOR_Y, top, FIRST_ROW, MIDDLE_ROW),
                                wallBox(FLOOR_Y, top, MIDDLE_ROW + 1, LAST_ROW + 1),
                                wallBox(FLOOR_Y, FLOOR_Y + 2, MIDDLE_ROW, MIDDLE_ROW + 3.0 / 16)));
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        verdict.watch(animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> sendBehindTheWall(helper, animal))
                .thenWaitUntil(() -> assertIsBehindTheWall(helper, animal))
                .thenSucceed();
    }

    /**
     * The gap is 2.25 blocks high and the box of a Gallimimus 2.39. Vanilla's search leads through
     * it, because it takes a closed trapdoor for a free block, and the body would stand before it
     * for ever. The way that is left goes round by the passage. The goal lies right behind the gap.
     */
    public static void aLoneAnimalNeverEntersAGapLowerThanItsBox(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        placeWallWithLowGap(helper);
        AABB gap =
                helper.absoluteAABB(
                        new AABB(
                                WALL_X,
                                LOW_GAP_BOTTOM,
                                LOW_GAP_FIRST,
                                WALL_X + 1,
                                LOW_GAP_TOP,
                                LOW_GAP_LAST + 1));
        helper.onEachTick(() ->
                helper.assertFalse(
                        animal.getBoundingBox().intersects(gap), "its body is in the low gap"));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> sendBehindTheWall(helper, animal))
                .thenWaitUntil(() -> {
                    Vec3 place = relative(helper, animal);
                    helper.assertTrue(
                            place.x > WALL_X + 2 && Math.abs(place.z - MIDDLE_ROW - 0.5) < 1.5,
                            "it is at " + place);
                })
                .thenSucceed();
    }

    // The way round a corner.

    /**
     * The path turns before a wall in a lane of 3 blocks. The curve of 2.5 blocks needs 2.31 blocks
     * of lane; a lane one wide has no room for it.
     */
    public static void aGallimimusWalksRoundTheBendOfALaneThreeWide(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        for (int up = 0; up < WALL_BLOCKS - 1; up++) {
            int y = FLOOR_Y + up;
            for (int x = FIRST_ROW; x <= BEND_X + 2; x++) {
                helper.setBlock(new BlockPos(x, y, MIDDLE_ROW - 2), Blocks.STONE);
                if (x <= BEND_X - 2) {
                    helper.setBlock(new BlockPos(x, y, MIDDLE_ROW + 2), Blocks.STONE);
                }
            }
            for (int z = MIDDLE_ROW - 1; z <= BEND_END_Z + 1; z++) {
                helper.setBlock(new BlockPos(BEND_X + 2, y, z), Blocks.STONE);
                if (z >= MIDDLE_ROW + 2) {
                    helper.setBlock(new BlockPos(BEND_X - 2, y, z), Blocks.STONE);
                }
            }
        }
        walksRoundTheBend(helper, animal);
    }

    /**
     * A hopper stands right behind the place where the path turns. Its box meets the hopper before
     * the animal is at the middle of the place, and with a step of 1 it could step onto it.
     */
    public static void aGallimimusWalksOnWhereItsPathTurnsBeforeAHopper(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        helper.setBlock(new BlockPos(BEND_X + 1, FLOOR_Y, MIDDLE_ROW), Blocks.HOPPER);
        walksRoundTheBend(helper, animal);
    }

    private static void walksRoundTheBend(GameTestHelper helper, Dinosaur animal) {
        placeAt(helper, animal, BEND_START_X, MIDDLE_ROW + 0.5);
        staysOnTheFloor(helper, animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                sendAlong(
                                        helper,
                                        animal,
                                        START,
                                        new BlockPos(BEND_X, FLOOR_Y, MIDDLE_ROW),
                                        new BlockPos(BEND_X, FLOOR_Y, BEND_END_Z)))
                .thenWaitUntil(() -> assertIsNear(helper, animal, BEND_X + 0.5, BEND_END_Z + 0.5))
                .thenSucceed();
    }

    /**
     * The game keeps a lily pad as a block with a shape, on the ground and on water. An animal
     * wades through the one on water, and steps onto the other one.
     */
    public static void aLilyPadOnWaterIsACoverAndALilyPadOnLandIsNot(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        SwimLake lake = SwimLake.pit(helper, 12, 15, FIRST_ROW, LAST_ROW, 2);
        lake.fill(
                new BlockPos(12, FLOOR_Y, FIRST_ROW),
                new BlockPos(15, FLOOR_Y, LAST_ROW),
                Blocks.LILY_PAD);
        lake.fill(
                new BlockPos(8, FLOOR_Y, FIRST_ROW),
                new BlockPos(8, FLOOR_Y, LAST_ROW),
                Blocks.LILY_PAD);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        ChunkLoadWatch.guard(helper);
        helper.assertTrue(isFreeInCell(helper, animal, 13), "a pad on water is no cover");
        helper.assertFalse(isFreeInCell(helper, animal, 8), "a pad on land is a cover");
        lake.end(animal);
        helper.succeed();
    }

    /** Whether a box of 2 blocks over one block of the middle row is free for the animal. */
    private static boolean isFreeInCell(GameTestHelper helper, Dinosaur animal, int x) {
        AABB box =
                helper.absoluteAABB(
                        new AABB(
                                x + 0.1,
                                FLOOR_Y + 0.01,
                                MIDDLE_ROW + 0.1,
                                x + 0.9,
                                FLOOR_Y + 2,
                                MIDDLE_ROW + 0.9));
        return BodyFit.isFree(helper.getLevel(), animal, box, ThinCover.readAsAir(animal));
    }

    // The step onto a fence.

    /**
     * It walks straight at an oak fence and then at a stone wall. Both are 1.5 blocks high and its
     * step is 2.5, so vanilla would take it over them. Onto a full block it steps as before.
     */
    public static void aBrachiosaurusThatIsSteeredAtAFenceDoesNotStepOntoIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        stepsOntoNoFence(
                helper, LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1));
    }

    private static void stepsOntoNoFence(GameTestHelper helper, Dinosaur animal) {
        fillRow(helper, FLOOR_Y, Blocks.OAK_FENCE);
        goStraight(helper, animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        FENCE_TICKS, () -> assertStaysBefore(helper, animal, WALL_X + FENCE_SIDE))
                .thenExecute(() -> {
                    assertIsAtTheFence(helper, animal);
                    startAgain(helper, animal);
                    fillRow(helper, FLOOR_Y, Blocks.COBBLESTONE_WALL);
                })
                .thenExecuteFor(
                        FENCE_TICKS, () -> assertStaysBefore(helper, animal, WALL_X + WALL_SIDE))
                .thenExecute(() -> {
                    assertIsAtTheFence(helper, animal);
                    startAgain(helper, animal);
                    fillRow(helper, FLOOR_Y, Blocks.STONE);
                })
                .thenWaitUntil(() -> assertStandsAt(helper, animal, 1))
                .thenSucceed();
    }

    /**
     * The strip of fence stands one block lower than the floor, so its top is half a block above
     * the floor, within the step of a Triceratops. A stone on the fence hides it.
     */
    public static void aTriceratopsThatIsSteeredAtASunkFenceDoesNotStepOntoIt(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.runBeforeTestEnd(() -> fillRow(helper, FLOOR_Y - 1, Blocks.STONE));
        fillRow(helper, FLOOR_Y - 1, Blocks.OAK_FENCE);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.TRICERATOPS.get(), START, 1);
        goStraight(helper, animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        FENCE_TICKS, () -> assertStaysBefore(helper, animal, WALL_X + FENCE_SIDE))
                .thenExecute(() -> {
                    assertIsAtTheFence(helper, animal);
                    startAgain(helper, animal);
                    fillRow(helper, FLOOR_Y, Blocks.STONE);
                })
                .thenWaitUntil(() -> assertStandsAt(helper, animal, 1))
                .thenExecute(() -> fillRow(helper, FLOOR_Y - 1, Blocks.STONE))
                .thenSucceed();
    }

    /** The animal goes through leaves, so leaves on a sunk fence do not hide it. */
    public static void aTriceratopsDoesNotStepOntoASunkFenceUnderLeaves(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.runBeforeTestEnd(() -> fillRow(helper, FLOOR_Y - 1, Blocks.STONE));
        fillRow(helper, FLOOR_Y - 1, Blocks.OAK_FENCE);
        BlockState leaves =
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        LandPathGameTests.fillLine(helper, WALL_X, FLOOR_Y, leaves);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.TRICERATOPS.get(), START, 1);
        goStraight(helper, animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        FENCE_TICKS, () -> assertStaysBefore(helper, animal, WALL_X + FENCE_SIDE))
                .thenExecute(() -> {
                    assertIsAtTheFence(helper, animal);
                    fillRow(helper, FLOOR_Y - 1, Blocks.STONE);
                })
                .thenSucceed();
    }

    /**
     * The fence ends at a stone wall 3 blocks high, and the way of the animal leans to that wall.
     * So its box meets the fence and the higher wall at once. The step onto the fence is refused
     * there too. The animal faces its way from the start: its curve out of another heading would
     * lead it round the end of the wall. It starts less than a block before the fence, for beside
     * the wall there is no room for a curve that leads it nearer.
     */
    public static void aBrachiosaurusDoesNotStepOntoAFenceThatEndsAtAStoneWall(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillRow(helper, FLOOR_Y, Blocks.OAK_FENCE);
        for (int x = WALL_X - 4; x <= WALL_X + 6; x++) {
            for (int up = 0; up < WALL_BLOCKS - 1; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, ROW_Z), Blocks.STONE);
            }
        }
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1);
        placeAt(helper, animal, WALL_X - 2, MIDDLE_ROW + 0.5);
        animal.setYBodyRot(EAST);
        goTo(helper, animal, 18.5, MIDDLE_ROW + 2.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        FENCE_TICKS, () -> assertStaysBefore(helper, animal, WALL_X + FENCE_SIDE))
                .thenExecute(() -> assertIsAtTheFence(helper, animal))
                .thenSucceed();
    }

    /**
     * A Dilophosaurus stands in a pocket with a wall behind it. The only way out is a lane as wide
     * as its body, and the middle of the lane is 0.2 blocks beside it. It has no room for a curve,
     * so it slides into the lane, with no turn and no step up, and walks out (D388).
     */
    public static void aDilophosaurusBesideItsLaneSlidesIntoItAndWalksOut(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int pocketX = 6;
        int laneEndX = 12;
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        pocketX - 1, FLOOR_Y, MIDDLE_ROW - 1, laneEndX, FLOOR_Y + 2, ROW_Z)) {
            boolean isLane = pos.getZ() == MIDDLE_ROW && pos.getX() >= pocketX;
            boolean isPocket = pos.getZ() == MIDDLE_ROW + 1 && pos.getX() == pocketX;
            helper.setBlock(pos, isLane || isPocket ? Blocks.AIR : Blocks.STONE);
        }
        double middle = MIDDLE_ROW + 0.5;
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.DILOPHOSAURUS.get(), START, 1);
        placeAt(helper, animal, pocketX + 0.5, middle + 0.2);
        staysOnTheFloor(helper, animal);
        double[] beside = {0.2};
        helper.onEachTick(() -> {
            Vec3 at = relative(helper, animal);
            double now = Math.abs(at.z - middle);
            helper.assertTrue(
                    now <= beside[0] + 1.0E-6 && now >= beside[0] - 0.02 - 1.0E-6,
                    "it jumps from " + beside[0] + " to " + now + " blocks beside its lane");
            beside[0] = now;
            helper.assertTrue(
                    Math.abs(animal.yBodyRot - EAST) < TOLERANCE,
                    "its body turned to " + animal.yBodyRot);
            helper.assertTrue(
                    now < TOLERANCE || at.x < pocketX + 0.5 + TOLERANCE,
                    "it goes on at " + at + " and is not in its lane");
        });
        int goalX = laneEndX + 5;
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                sendAlong(
                                        helper,
                                        animal,
                                        new BlockPos(pocketX, FLOOR_Y, MIDDLE_ROW),
                                        new BlockPos(goalX, FLOOR_Y, MIDDLE_ROW)))
                .thenWaitUntil(() -> assertIsNear(helper, animal, goalX + 0.5, middle))
                .thenSucceed();
    }

    /**
     * A hopper is hollow, so no animal steps onto it. The path turns behind the last hopper, and
     * the wide body cuts that corner on its curve.
     */
    public static void aBrachiosaurusWalksAlongARowOfHoppersAndRoundItsEnd(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        AABB row = new AABB(ROW_FIRST_X, FLOOR_Y, ROW_Z, ROW_LAST_X + 1, FLOOR_Y + 1, ROW_Z + 1);
        walksRoundTheRow(
                helper,
                LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1),
                Blocks.HOPPER,
                List.of(row));
    }

    /** As {@link #aBrachiosaurusWalksAlongARowOfHoppersAndRoundItsEnd}, along walls. */
    public static void aBrachiosaurusWalksAlongCobblestoneWallsAndRoundTheirEnd(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        AABB row =
                new AABB(
                        ROW_FIRST_X + 0.25,
                        FLOOR_Y,
                        ROW_Z + 5.0 / 16,
                        ROW_LAST_X + 0.75,
                        FLOOR_Y + 1.5,
                        ROW_Z + 11.0 / 16);
        AABB lastPost =
                new AABB(
                        ROW_LAST_X + 0.25,
                        FLOOR_Y,
                        ROW_Z + 0.25,
                        ROW_LAST_X + 0.75,
                        FLOOR_Y + 1.5,
                        ROW_Z + 0.75);
        walksRoundTheRow(
                helper,
                LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1),
                Blocks.COBBLESTONE_WALL,
                List.of(row, lastPost));
    }

    private static void walksRoundTheRow(
            GameTestHelper helper, Dinosaur animal, Block block, List<AABB> solids) {
        for (int x = ROW_FIRST_X; x <= ROW_LAST_X; x++) {
            helper.setBlock(new BlockPos(x, FLOOR_Y, ROW_Z), block);
        }
        placeAt(helper, animal, START.getX() + 0.5, MIDDLE_ROW + 0.5);
        staysOnTheFloor(helper, animal);
        WalkVerdict.of(helper, solids).watch(animal);
        // A path node is the block with the lowest x and z of the 3 x 3 blocks under the body.
        int besideTheRow = ROW_Z - 3;
        int behindTheRow = ROW_LAST_X + 5;
        int end = ROW_Z + 5;
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                sendAlong(
                                        helper,
                                        animal,
                                        new BlockPos(ROW_FIRST_X, FLOOR_Y, besideTheRow),
                                        new BlockPos(behindTheRow, FLOOR_Y, besideTheRow),
                                        new BlockPos(behindTheRow, FLOOR_Y, end)))
                .thenWaitUntil(() -> assertIsNear(helper, animal, behindTheRow + 1.5, end + 1.5))
                .thenSucceed();
    }

    /** The rule is for the walk of the animal. What pushes it still takes it over a fence. */
    public static void aBrachiosaurusThatIsShovedAtAFenceStillStepsOntoIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillRow(helper, FLOOR_Y, Blocks.OAK_FENCE);
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1);
        placeAt(helper, animal, WALL_X - animal.getBbWidth() / 2, MIDDLE_ROW + 0.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertStandsAt(helper, animal, 0);
                            animal.push(1, 0, 0);
                        })
                .thenWaitUntil(() -> assertStandsAt(helper, animal, 1.5))
                .thenSucceed();
    }

    /** Neither is a fence, and neither has a gap. */
    public static void aTriceratopsStillStepsOntoASlabAndACarpet(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        LandPathGameTests.fillLine(helper, 10, FLOOR_Y, slab);
        LandPathGameTests.fillLine(helper, 14, FLOOR_Y, Blocks.MOSS_CARPET.defaultBlockState());
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.TRICERATOPS.get(), START, 1);
        goStraight(helper, animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertStandsAt(helper, animal, 0.5))
                .thenWaitUntil(() -> assertStandsAt(helper, animal, 1.0 / 16))
                .thenWaitUntil(() -> {
                    double x = relative(helper, animal).x;
                    helper.assertTrue(x > 16, "it came only to x " + x);
                })
                .thenSucceed();
    }

    private static void sendBehindTheWall(GameTestHelper helper, Dinosaur animal) {
        Path path = LandPathGameTests.findPath(helper, animal, BEHIND);
        helper.assertTrue(path.canReach(), "no way behind the wall");
    }

    /** Makes an animal walk straight on along its row in each tick, with no path. */
    private static void goStraight(GameTestHelper helper, Dinosaur animal) {
        goTo(helper, animal, 20, MIDDLE_ROW + 0.5);
    }

    /** Makes an animal walk straight at a place in each tick, with no path. */
    private static void goTo(GameTestHelper helper, Dinosaur animal, double x, double z) {
        Vec3 goal = helper.absoluteVec(new Vec3(x, FLOOR_Y, z));
        helper.onEachTick(
                () -> animal.getMoveControl().setWantedPosition(goal.x, goal.y, goal.z, 1));
    }

    /**
     * Gives an animal a path through places of the test, whatever the path search says: from each
     * of them straight to the next.
     *
     * @param corners path nodes, each on one line along x or z with the one before
     */
    private static void sendAlong(GameTestHelper helper, Dinosaur animal, BlockPos... corners) {
        List<Node> nodes = new ArrayList<>();
        BlockPos place = corners[0];
        addNode(helper, nodes, place);
        for (BlockPos corner : corners) {
            while (!place.equals(corner)) {
                place =
                        place.offset(
                                Integer.signum(corner.getX() - place.getX()),
                                0,
                                Integer.signum(corner.getZ() - place.getZ()));
                addNode(helper, nodes, place);
            }
        }
        Path path = new Path(nodes, helper.absolutePos(place), true);
        helper.assertTrue(animal.getNavigation().moveTo(path, 1), "it does not take its path");
    }

    private static void addNode(GameTestHelper helper, List<Node> nodes, BlockPos place) {
        BlockPos at = helper.absolutePos(place);
        Node node = new Node(at.getX(), at.getY(), at.getZ());
        node.type = PathType.WALKABLE;
        nodes.add(node);
    }

    /** Puts an animal on the floor, at rest and with its face to higher x. */
    private static void placeAt(GameTestHelper helper, Dinosaur animal, double x, double z) {
        Vec3 at = helper.absoluteVec(new Vec3(x, FLOOR_Y, z));
        animal.snapTo(at.x, at.y, at.z, EAST, 0);
        animal.setDeltaMovement(Vec3.ZERO);
    }

    /**
     * Puts an animal that touches a fence back, before other blocks take the place of the fence.
     */
    private static void startAgain(GameTestHelper helper, Dinosaur animal) {
        placeAt(helper, animal, START.getX() + 0.5, MIDDLE_ROW + 0.5);
    }

    private static Vec3 relative(GameTestHelper helper, Dinosaur animal) {
        return LandPathGameTests.relative(helper, animal);
    }

    // Blocks.

    private static void fillRow(GameTestHelper helper, int y, Block block) {
        LandPathGameTests.fillLine(helper, WALL_X, y, block.defaultBlockState());
    }

    private static void fillWall(GameTestHelper helper) {
        for (int up = 0; up < WALL_BLOCKS; up++) {
            fillRow(helper, FLOOR_Y + up, Blocks.STONE);
        }
    }

    /**
     * Sets a wall with one gap, 2 blocks wide and 4 high.
     *
     * @return the boxes of the wall, relative to the test
     */
    private static List<AABB> placeWallWithGap(GameTestHelper helper) {
        fillWall(helper);
        clear(helper, MIDDLE_ROW, MIDDLE_ROW + 1, WALL_BLOCKS);
        int top = FLOOR_Y + WALL_BLOCKS;
        // The roof is above the arena, which vanilla does not clear.
        TestCleanup.atEnd(helper, () -> fillRow(helper, top, Blocks.AIR));
        for (int z = MIDDLE_ROW; z <= MIDDLE_ROW + 1; z++) {
            helper.setBlock(new BlockPos(WALL_X, top, z), Blocks.STONE);
        }
        return List.of(
                wallBox(FLOOR_Y, top, FIRST_ROW, MIDDLE_ROW),
                wallBox(FLOOR_Y, top, MIDDLE_ROW + 2, LAST_ROW + 1),
                wallBox(top, top + 1, MIDDLE_ROW, MIDDLE_ROW + 2));
    }

    /** Sets a wall with the low gap and, some blocks beside it, the free passage. */
    private static void placeWallWithLowGap(GameTestHelper helper) {
        fillWall(helper);
        clear(helper, PASSAGE_FIRST, PASSAGE_LAST, WALL_BLOCKS);
        placeLowGap(helper);
    }

    private static void placeLowGap(GameTestHelper helper) {
        // Over the trapdoors it is free: only their collision shape closes the gap.
        clear(helper, LOW_GAP_FIRST, LOW_GAP_LAST, WALL_BLOCKS);
        BlockState trapdoor =
                Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP);
        for (int z = LOW_GAP_FIRST; z <= LOW_GAP_LAST; z++) {
            helper.setBlock(new BlockPos(WALL_X, FLOOR_Y, z), Blocks.STONECUTTER);
            helper.setBlock(new BlockPos(WALL_X, FLOOR_Y + 2, z), trapdoor);
        }
    }

    private static void clear(GameTestHelper helper, int firstRow, int lastRow, int height) {
        for (int z = firstRow; z <= lastRow; z++) {
            for (int up = 0; up < height; up++) {
                helper.setBlock(new BlockPos(WALL_X, FLOOR_Y + up, z), Blocks.AIR);
            }
        }
    }

    /** Sets both halves of an open door in the wall, with its panel on the side of the lower z. */
    private static void placeOpenDoor(GameTestHelper helper, BlockPos pos) {
        BlockState lower =
                Blocks.OAK_DOOR
                        .defaultBlockState()
                        .setValue(DoorBlock.FACING, Direction.EAST)
                        .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                        .setValue(DoorBlock.OPEN, true);
        BlockPos place = helper.absolutePos(pos);
        int flags = Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE;
        helper.getLevel().setBlock(place, lower, flags);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        helper.getLevel().setBlock(place.above(), upper, flags);
    }

    /** A box of the wall between two heights and two places on the z axis, relative to the test. */
    private static AABB wallBox(double bottom, double top, double firstZ, double lastZ) {
        return new AABB(WALL_X, bottom, firstZ, WALL_X + 1, top, lastZ);
    }

    private static void assertIsBehindTheWall(GameTestHelper helper, Dinosaur animal) {
        double x = relative(helper, animal).x;
        helper.assertTrue(x > WALL_X + 3, "it came only to x " + x);
    }

    /** Whether the feet are at a height over the floor now, in blocks. */
    private static void assertStandsAt(GameTestHelper helper, Dinosaur animal, double height) {
        GrowthGameTests.assertNear(
                helper,
                relative(helper, animal).y - FLOOR_Y,
                height,
                TOLERANCE,
                "the height of its feet over the floor");
    }

    /** Whether the animal stands on the floor with its whole body before a place on the x axis. */
    private static void assertStaysBefore(GameTestHelper helper, Dinosaur animal, double x) {
        assertStandsAt(helper, animal, 0);
        double front = frontOf(helper, animal);
        helper.assertTrue(front <= x + TOLERANCE, "the front of its body is at x " + front);
    }

    /** Whether the animal walked up to the fence: a block or less is free before it. */
    private static void assertIsAtTheFence(GameTestHelper helper, Dinosaur animal) {
        double front = frontOf(helper, animal);
        helper.assertTrue(front > WALL_X - 1, "the front of its body came only to x " + front);
    }

    /** Where the side of its body with the highest x is. */
    private static double frontOf(GameTestHelper helper, Dinosaur animal) {
        return helper.relativeAABB(animal.getBoundingBox()).maxX;
    }

    /** Whether the middle of an animal is less than a block from a place, along x and along z. */
    private static void assertIsNear(GameTestHelper helper, Dinosaur animal, double x, double z) {
        Vec3 place = relative(helper, animal);
        helper.assertTrue(
                Math.abs(place.x - x) < 1 && Math.abs(place.z - z) < 1, "it is at " + place);
    }

    /** Fails the test in a tick in which the animal stands on something. */
    private static void staysOnTheFloor(GameTestHelper helper, Dinosaur animal) {
        helper.onEachTick(() -> assertStandsAt(helper, animal, 0));
    }
}
