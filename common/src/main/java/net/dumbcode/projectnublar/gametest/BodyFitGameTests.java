package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ThinCover;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.GroupManager;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.HerdMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.JoinGroup;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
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
 * GameTests of the box by which paths, steering and the guard test the way (F2.2): it is the box
 * that the game moves, at its real size, for an animal with a herd as for one with none. Run a test
 * with {@code /test run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>In most of the tests the animals have no behaviours: a member of a herd stands still while the
 * other one goes where the test sends it, by a path ({@link LandPathGameTests#findPath}), by the
 * steering of the herd ({@link HerdMoveControl#steerTo}) or straight on ({@link #goStraight}). The
 * arena is 24 x 24 blocks with walls 4 high, and a wall or a row of a test goes from one side of it
 * to the other.
 */
public final class BodyFitGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int MIDDLE_ROW = LandPathGameTests.MIDDLE_ROW;
    private static final BlockPos START = LandPathGameTests.START;

    /** Where the mate of the animal that walks stands: out of its way, and near enough to join. */
    private static final BlockPos MATE = START.south(7);

    /** The rows of blocks between the two side walls of the arena. */
    private static final int FIRST_ROW = 1;

    private static final int LAST_ROW = 22;

    /** The column of a wall, a fence or a row of blocks. The walks go to higher x. */
    private static final int WALL_X = LandPathGameTests.BANK_X;

    private static final int WALL_BLOCKS = 4;

    /** The place behind the wall to which the walks go. */
    private static final BlockPos BEHIND = new BlockPos(WALL_X + 5, FLOOR_Y, MIDDLE_ROW);

    /** The pond of the herd: 7 x 7 blocks, 3 deep, so that a Triceratops swims in it. */
    private static final int POND_FIRST = 8;

    private static final int POND_LAST = 14;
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

    /** No animal presses against a wall for more ticks in a row than this (the lead's rule). */
    private static final int WALL_PRESS_TICKS = 40;

    /** The west side of the rail of a fence, and of a wall between two walls, in their block. */
    private static final double FENCE_SIDE = 0.375;

    private static final double WALL_SIDE = 5.0 / 16;

    /** The yaw of an animal that looks to higher x. */
    private static final float EAST = -90;

    /**
     * The row of hoppers or walls along which a Brachiosaurus walks, 9 blocks long. Its path lies
     * one block beside the row, turns right behind the last block and goes on along z.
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

    /**
     * Where an animal starts to a single block, to one side of its middle and to the other. Which
     * corner of the block it meets hangs on where its steps fall, so it starts from four places
     * along its way: together they are longer than its way between two looks of the steering.
     */
    private static final double[] STEER_START_ROWS = {MIDDLE_ROW, MIDDLE_ROW + 1};

    private static final double[] STEER_STARTS = {6, 6.1, 6.2, 6.3};

    /** The ends of a dam between two waters, along x. */
    private static final int DAM_FIRST_X = 9;

    private static final int DAM_LAST_X = 15;

    /** The first start on the dam, along x, and how far each start is behind the one before. */
    private static final double DAM_START_X = 10.5;

    private static final double DAM_START_GAP = 0.1;

    /**
     * How far beside the middle of the dam an animal starts. The grid of the probes takes each of
     * these places for the middle: it rounds up to 0.125 blocks away.
     */
    private static final double[] DAM_OFFSETS = {0.05, -0.05, 0.08, -0.08, 0.1, -0.1};

    /** A stop before a block that lasts for so many ticks is one of the guard. */
    private static final int HOLD_TICKS = 20;

    /** Ticks for an animal to come from its start to the fence, and to press on there. */
    private static final int FENCE_TICKS = 160;

    /** Ticks for a steered animal to walk on, if it would, beside the water. */
    private static final int SHORE_TICKS = 60;

    /** The first block of the lake at which a follower turns. */
    private static final int SHORE_X = 12;

    /** The room between the front of that follower and the edge, in blocks. */
    private static final double SHORE_GAP = 0.1;

    /** The place of an animal, or the side of its body, in blocks. */
    private static final double TOLERANCE = 0.01;

    private BodyFitGameTests() {
        throw new AssertionError("No BodyFitGameTests instances");
    }

    // One box, with a herd or alone.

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
        for (int x : new int[] {9, 12}) {
            for (int z : new int[] {9, 12}) {
                Dinosaur animal = lake.dinosaur(EntityInit.TRICERATOPS.get(), 1, x, z);
                WalkScenes.staysAlone(animal);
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
     * One Triceratops plans the way through the gap alone, and once more from the same place as a
     * member of a herd. Then it walks it.
     */
    public static void aLoneAnimalAndAHerdMemberGetTheSamePathThroughAGapTwoWide(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        WalkVerdict verdict = WalkVerdict.of(helper, placeWallWithGap(helper));
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur animal = LandPathGameTests.walker(helper, type, START, 1);
        Dinosaur mate = LandPathGameTests.walker(helper, type, MATE, 1);
        verdict.watch(animal);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            helper.assertTrue(
                                    GroupManager.groupOf(animal) == null, "it has a herd already");
                            Path alone =
                                    animal.getNavigation()
                                            .createPath(helper.absolutePos(BEHIND), 0);
                            helper.assertTrue(
                                    alone != null && alone.canReach(), "no way for it alone");

                            formHerd(helper, List.of(animal, mate));
                            assertHasHerd(helper, animal);
                            Path inHerd = LandPathGameTests.findPath(helper, animal, BEHIND);
                            helper.assertTrue(inHerd.canReach(), "no way for it in a herd");
                            helper.assertValueEqual(
                                    nodesOf(inHerd), nodesOf(alone), "the way in a herd");
                        })
                .thenWaitUntil(() -> assertIsBehindTheWall(helper, animal))
                .thenExecute(() -> assertHasHerd(helper, animal))
                .thenSucceed();
    }

    /**
     * The gap is 3 blocks high with a carpet on its ground, so 2.94 are free for a Triceratops of
     * 2.81. It has no room to step up a whole block there.
     */
    public static void aCarpetUnderARoofThreeHighStopsNoTriceratops(GameTestHelper helper) {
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
     * The opening is one block higher than the door, for a body of 2.39 blocks. Beside the panel
     * the body has 0.01 blocks to spare, and the wall has no other way through.
     */
    public static void aGallimimusWalksThroughAnOpenDoor(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper);
        clear(helper, MIDDLE_ROW, MIDDLE_ROW, WALL_BLOCKS - 1);
        placeOpenDoor(helper, new BlockPos(WALL_X, FLOOR_Y, MIDDLE_ROW));
        int top = FLOOR_Y + WALL_BLOCKS;
        WalkVerdict verdict =
                WalkVerdict.of(
                        helper,
                        List.of(
                                wallBox(FLOOR_Y, top, FIRST_ROW, MIDDLE_ROW),
                                wallBox(FLOOR_Y, top, MIDDLE_ROW + 1, LAST_ROW + 1),
                                wallBox(top - 1, top, MIDDLE_ROW, MIDDLE_ROW + 1),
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
    public static void aHerdMemberNeverEntersAGapLowerThanItsBox(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        goesRoundTheLowGap(helper, herdMember(helper, EntityInit.GALLIMIMUS.get()));
    }

    /** As {@link #aHerdMemberNeverEntersAGapLowerThanItsBox}, for an animal with no herd. */
    public static void aLoneAnimalNeverEntersAGapLowerThanItsBox(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        goesRoundTheLowGap(
                helper, LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1));
    }

    private static void goesRoundTheLowGap(GameTestHelper helper, Dinosaur animal) {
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
        HerdMoveControl control = (HerdMoveControl) animal.getMoveControl();
        helper.onEachTick(() -> {
            helper.assertFalse(
                    animal.getBoundingBox().intersects(gap), "its body is in the low gap");
            helper.assertTrue(
                    control.wallBlockedTicks() <= WALL_PRESS_TICKS, "it presses against a wall");
        });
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

    /**
     * The wall has no other way through, and the steering of a herd leads the animal at the gap.
     */
    public static void aHerdMemberThatIsSteeredAtALowGapStopsBeforeIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillWall(helper);
        placeLowGap(helper);
        Dinosaur animal = herdMember(helper, EntityInit.GALLIMIMUS.get());
        steer(helper, animal, WALL_X + 5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        FENCE_TICKS,
                        () -> {
                            double front = frontOf(helper, animal);
                            helper.assertTrue(
                                    front < WALL_X - 0.05,
                                    "it presses against the gap, its front is at x " + front);
                        })
                .thenExecute(() -> {
                    double front = frontOf(helper, animal);
                    helper.assertTrue(front > WALL_X - 2, "it came only to x " + front);
                    assertHasHerd(helper, animal);
                })
                .thenSucceed();
    }

    // The way round a corner.

    /**
     * The path turns right before a wall, and the box of a Gallimimus reaches the wall 0.1 blocks
     * behind the middle of the place where it turns.
     */
    public static void aGallimimusWalksRoundTheBendOfALaneOneWide(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Dinosaur animal = LandPathGameTests.walker(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        BlockPos first = new BlockPos(START.getX() - 2, FLOOR_Y, MIDDLE_ROW);
        WalkScenes.placeCorner(helper, first, BEND_X, BEND_END_Z + 1, WALL_BLOCKS - 1);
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
     * Somebody sets a pillar into the way after the animal planned it, and the game does not tell
     * the path of it. The guard stops the body before it touches the pillar.
     */
    public static void aHerdMemberStopsBeforeAPillarThatIsSetInItsWay(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Dinosaur animal = herdMember(helper, EntityInit.GALLIMIMUS.get());
        placeAt(helper, animal, BEND_START_X, MIDDLE_ROW + 0.5);
        HerdMoveControl control = (HerdMoveControl) animal.getMoveControl();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            sendAlong(helper, animal, START, BEHIND);
                            for (int up = 0; up < WALL_BLOCKS - 1; up++) {
                                BlockPos place = new BlockPos(WALL_X, FLOOR_Y + up, MIDDLE_ROW);
                                helper.getLevel()
                                        .setBlock(
                                                helper.absolutePos(place),
                                                Blocks.STONE.defaultBlockState(),
                                                Block.UPDATE_NONE);
                            }
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                control.wallBlockedTicks() >= HOLD_TICKS,
                                "the guard does not hold it"))
                .thenExecute(() -> {
                    double front = frontOf(helper, animal);
                    helper.assertTrue(
                            front < WALL_X - 0.1, "it presses, its front is at x " + front);
                    assertIsAtTheFence(helper, animal);
                    assertHasHerd(helper, animal);
                })
                .thenSucceed();
    }

    // What the blocks are for the animal.

    /**
     * Leaves 3 blocks high fill the arena round the animal, so each place that its steering tests
     * is in leaves. If the stand test took them for blocks, no heading would be open and the animal
     * would stand still.
     */
    public static void aHerdGallimimusStandsInLeavesAndItsStandTestSaysFree(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        BlockState leaves =
                Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = 3; x <= 20; x++) {
            for (int up = 0; up < 3; up++) {
                LandPathGameTests.fillLine(helper, x, FLOOR_Y + up, leaves);
            }
        }
        Dinosaur animal = herdMember(helper, EntityInit.GALLIMIMUS.get());
        steer(helper, animal, 17);
        helper.onEachTick(() ->
                GrowthGameTests.assertNear(
                        helper,
                        relative(helper, animal).y,
                        FLOOR_Y,
                        TOLERANCE,
                        "the height of its feet"));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double x = relative(helper, animal).x;
                    helper.assertTrue(x > 15, "it came only to x " + x);
                })
                .thenExecute(() -> {
                    BlockPos feet = animal.blockPosition();
                    helper.assertTrue(
                            helper.getLevel().getBlockState(feet).is(Blocks.OAK_LEAVES),
                            "it does not stand in leaves");
                    assertHasHerd(helper, animal);
                })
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

    /**
     * A row of lily pads lies on the floor, and behind it pads cover a pond. The steering takes the
     * animal over the pads on the floor and holds it at the pond: the pads there are no blocks, so
     * under its feet it finds the water. If they were blocks, it would step onto them.
     */
    public static void aLilyPadOnWaterIsStillReadAsACoverAndALilyPadOnLandIsNot(
            GameTestHelper helper) {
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
        Dinosaur animal = herdMember(helper, EntityInit.GALLIMIMUS.get());
        helper.assertTrue(isFreeInCell(helper, animal, 13), "a pad on water is no cover");
        helper.assertFalse(isFreeInCell(helper, animal, 8), "a pad on land is a cover");

        steer(helper, animal, 20);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> {
                    double x = relative(helper, animal).x;
                    helper.assertTrue(x > 9.2, "it came only to x " + x);
                })
                .thenExecuteFor(
                        SHORE_TICKS,
                        () -> {
                            Vec3 place = relative(helper, animal);
                            helper.assertTrue(
                                    place.x < 12 && place.y > FLOOR_Y - TOLERANCE,
                                    "it left the land: " + place);
                        })
                .thenExecute(() -> {
                    assertHasHerd(helper, animal);
                    lake.end(animal);
                })
                .thenSucceed();
    }

    /**
     * A follower stands with its front at the edge of a lake and faces the water, and its herd
     * leads it along the shore. It turns where it stands. On the curve that it walks in open ground
     * a Brachiosaurus would go 3 blocks on, into the lake.
     */
    public static void aFollowerThatTurnsAtAShoreGoesNoStepNearerToTheWater(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        SwimLake lake = SwimLake.pit(helper, SHORE_X, SHORE_X + 6, FIRST_ROW, LAST_ROW, 4);
        ChunkLoadWatch.guard(helper);
        double[] farthest = new double[1];
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type :
                List.of(EntityInit.BRACHIOSAURUS.get(), EntityInit.GALLIMIMUS.get())) {
            Dinosaur[] animal = new Dinosaur[1];
            sequence.thenExecute(
                            () -> {
                                animal[0] = herdMember(helper, type);
                                double x = SHORE_X - animal[0].getBbWidth() / 2 - SHORE_GAP;
                                placeAt(helper, animal[0], x, MIDDLE_ROW + 0.5);
                                animal[0].setYBodyRot(EAST);
                                steer(helper, animal[0], new Vec3(x, FLOOR_Y, FIRST_ROW));
                            })
                    .thenWaitUntil(() -> {
                        Vec3 place = relative(helper, animal[0]);
                        double front = place.x + animal[0].getBbWidth() / 2;
                        // Once over the edge it fails in each later tick too, with this message.
                        farthest[0] = Math.max(farthest[0], front);
                        helper.assertTrue(
                                farthest[0] < SHORE_X + SHORE_GAP,
                                type + " goes " + (farthest[0] - SHORE_X) + " over the water");
                        helper.assertTrue(
                                place.z < MIDDLE_ROW - 3, type + " came only to z " + place.z);
                    })
                    .thenExecute(() -> {
                        assertHasHerd(helper, animal[0]);
                        WalkScenes.removeLeftoverDinosaurs(helper);
                    });
        }
        sequence.thenExecute(lake::end).thenSucceed();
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

    /** As {@link #aBrachiosaurusThatIsSteeredAtAFenceDoesNotStepOntoIt}, for a herd member. */
    public static void aHerdBrachiosaurusThatIsSteeredAtAFenceDoesNotStepOntoIt(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        stepsOntoNoFence(helper, herdMember(helper, EntityInit.BRACHIOSAURUS.get()));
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
     * lead it round the end of the wall.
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
        startAgain(helper, animal);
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
     * The way of the animal goes past the end of a wall, and its body meets the last post by 0.3
     * blocks. It slides along the post and goes on: it neither stands still there nor steps up.
     */
    public static void aBrachiosaurusSlidesPastTheEndOfAWallAndDoesNotStepOntoIt(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        for (int z = ROW_Z; z <= LAST_ROW; z++) {
            helper.setBlock(new BlockPos(WALL_X, FLOOR_Y, z), Blocks.COBBLESTONE_WALL);
        }
        Dinosaur animal =
                LandPathGameTests.walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1);
        placeAt(helper, animal, START.getX() + 0.5, MIDDLE_ROW + 1.6);
        staysOnTheFloor(helper, animal);
        WalkVerdict.of(
                        helper,
                        List.of(
                                new AABB(
                                        WALL_X + 0.25,
                                        FLOOR_Y,
                                        ROW_Z + 0.25,
                                        WALL_X + 0.75,
                                        FLOOR_Y + 1.5,
                                        ROW_Z + 0.75)))
                .watch(animal);
        goTo(helper, animal, 19.5, MIDDLE_ROW + 0.5);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertIsBehindTheWall(helper, animal))
                .thenSucceed();
    }

    /**
     * A hopper is hollow, so no animal steps onto it. The path turns right behind the last hopper,
     * and the wide body cuts that corner.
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
        int behindTheRow = ROW_LAST_X + 1;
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

    /**
     * The steering of a herd leads the animal straight at a hopper. It sees that no step leads onto
     * it, and takes a heading beside it. Its body does not stay at a corner of the hopper.
     */
    public static void aHerdGallimimusThatIsSteeredAtAHopperWalksRoundIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setBlock(new BlockPos(WALL_X, FLOOR_Y, MIDDLE_ROW), Blocks.HOPPER);
        isSteeredRoundABlock(helper);
    }

    /** As {@link #aHerdGallimimusThatIsSteeredAtAHopperWalksRoundIt}, at a trunk 3 blocks high. */
    public static void aHerdGallimimusThatIsSteeredAtATrunkWalksRoundIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        for (int up = 0; up < WALL_BLOCKS - 1; up++) {
            helper.setBlock(new BlockPos(WALL_X, FLOOR_Y + up, MIDDLE_ROW), Blocks.OAK_LOG);
        }
        isSteeredRoundABlock(helper);
    }

    private static void isSteeredRoundABlock(GameTestHelper helper) {
        Dinosaur animal = herdMember(helper, EntityInit.GALLIMIMUS.get());
        staysOnTheFloor(helper, animal);
        steer(helper, animal, WALL_X + 6);
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (double z : STEER_START_ROWS) {
            for (double x : STEER_STARTS) {
                sequence.thenExecute(() -> placeAt(helper, animal, x, z))
                        .thenWaitUntil(() -> assertIsBehindTheWall(helper, animal));
            }
        }
        sequence.thenExecute(() -> assertHasHerd(helper, animal)).thenSucceed();
    }

    /**
     * The dam between two waters is 1 block wide and the body 0.94. So from 0.03 blocks beside the
     * middle on, the body hangs over the water. It touches nothing there, and the steering of the
     * herd leads it on to the end of the dam. It starts on the dam: before it, the steering finds
     * the middle by chance.
     */
    public static void aHerdDilophosaurusThatIsSteeredAlongADamOneWideReachesItsEnd(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        SwimLake lake =
                SwimLake.pit(helper, DAM_FIRST_X, DAM_LAST_X, MIDDLE_ROW - 2, MIDDLE_ROW + 2, 2);
        lake.fill(
                new BlockPos(DAM_FIRST_X, FLOOR_Y - 2, MIDDLE_ROW),
                new BlockPos(DAM_LAST_X, FLOOR_Y - 1, MIDDLE_ROW),
                Blocks.STONE);
        Dinosaur animal = herdMember(helper, EntityInit.DILOPHOSAURUS.get());
        staysOnTheFloor(helper, animal);
        steer(helper, animal, DAM_LAST_X + 6);
        ChunkLoadWatch.guard(helper);
        GameTestSequence sequence = helper.startSequence();
        for (int i = 0; i < DAM_OFFSETS.length; i++) {
            double x = DAM_START_X + i * DAM_START_GAP;
            double beside = DAM_OFFSETS[i];
            sequence.thenExecute(() -> placeOnTheDam(helper, animal, x, beside))
                    .thenWaitUntil(() -> assertIsPastTheDam(helper, animal));
        }
        sequence.thenExecute(
                        () -> {
                            assertHasHerd(helper, animal);
                            lake.end(animal);
                        })
                .thenSucceed();
    }

    private static void placeOnTheDam(
            GameTestHelper helper, Dinosaur animal, double x, double beside) {
        helper.assertTrue(
                animal.getBbWidth() / 2 + Math.abs(beside) > 0.5,
                "it does not hang over the water: " + animal.getBbWidth() + " wide");
        placeAt(helper, animal, x, MIDDLE_ROW + 0.5 + beside);
        animal.setYBodyRot(EAST);
    }

    private static void assertIsPastTheDam(GameTestHelper helper, Dinosaur animal) {
        Vec3 place = relative(helper, animal);
        helper.assertTrue(place.x > DAM_LAST_X + 1, "it came only to " + place);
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

    // Animals.

    /**
     * A member of a herd of two at {@link #START}, with no behaviours, that is not the leader: the
     * leader makes moves of its own. The other one stands at {@link #MATE}.
     */
    private static Dinosaur herdMember(GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur first = LandPathGameTests.walker(helper, type, START, 1);
        Dinosaur second = LandPathGameTests.walker(helper, type, MATE, 1);
        formHerd(helper, List.of(first, second));
        assertHasHerd(helper, first);
        if (!GroupManager.isLeader(first)) {
            return first;
        }
        Vec3 place = first.position();
        first.snapTo(second.position());
        second.snapTo(place);
        return second;
    }

    private static void formHerd(GameTestHelper helper, List<Dinosaur> animals) {
        ServerLevel level = helper.getLevel();
        for (Dinosaur animal : animals) {
            new JoinGroup<Dinosaur>().tryStart(level, animal, level.getGameTime());
        }
    }

    private static void sendBehindTheWall(GameTestHelper helper, Dinosaur animal) {
        Path path = LandPathGameTests.findPath(helper, animal, BEHIND);
        helper.assertTrue(path.canReach(), "no way behind the wall");
    }

    /** Steers a herd member along its row in each tick, as a follower does. */
    private static void steer(GameTestHelper helper, Dinosaur animal, int x) {
        steer(helper, animal, new Vec3(x, FLOOR_Y, MIDDLE_ROW + 0.5));
    }

    /** As {@link #steer(GameTestHelper, Dinosaur, int)}, to any place. */
    private static void steer(GameTestHelper helper, Dinosaur animal, Vec3 place) {
        HerdMoveControl control = (HerdMoveControl) animal.getMoveControl();
        Vec3 goal = helper.absoluteVec(place);
        helper.onEachTick(() -> control.steerTo(goal.x, goal.z, 1));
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

    private static List<BlockPos> nodesOf(Path path) {
        List<BlockPos> nodes = new ArrayList<>(path.getNodeCount());
        for (int i = 0; i < path.getNodeCount(); i++) {
            nodes.add(path.getNodePos(i));
        }
        return nodes;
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
     * Sets a wall with one gap, 2 blocks wide and 3 high.
     *
     * @return the boxes of the wall, relative to the test
     */
    private static List<AABB> placeWallWithGap(GameTestHelper helper) {
        fillWall(helper);
        int height = WALL_BLOCKS - 1;
        clear(helper, MIDDLE_ROW, MIDDLE_ROW + 1, height);
        int top = FLOOR_Y + WALL_BLOCKS;
        return List.of(
                wallBox(FLOOR_Y, top, FIRST_ROW, MIDDLE_ROW),
                wallBox(FLOOR_Y, top, MIDDLE_ROW + 2, LAST_ROW + 1),
                wallBox(FLOOR_Y + height, top, MIDDLE_ROW, MIDDLE_ROW + 2));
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

    // Checks.

    private static void assertHasHerd(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(GroupManager.groupOf(animal) != null, "it has no herd");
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
