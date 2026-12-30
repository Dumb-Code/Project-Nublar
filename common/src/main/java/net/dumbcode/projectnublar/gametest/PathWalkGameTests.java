package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.Trunk;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the walk along a path (F2.2): the straight way to a later place of the path, the
 * first tick of a new path, open gates, and bodies of a whole number of blocks. Run a test with
 * {@code /test run projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The animals have no behaviours: each goes only where the test sends it. A test judges the
 * place of the animal in each tick, and the place to which its move control walks. The arena is 24
 * x 24 blocks with walls 4 high, under the open sky.
 */
public final class PathWalkGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int STAND_TICKS = LandPathGameTests.STAND_TICKS;
    private static final int ROW = LandPathGameTests.MIDDLE_ROW;
    private static final int FIRST_ROW = 1;
    private static final int LAST_ROW = 22;

    /** The first row of a gap at the side of the arena. */
    private static final int SIDE_ROW = 10;

    /** The column to which a runner goes when a hazard comes before it. */
    private static final int RUN_GOAL_X = 20;

    /** The column of a wall across the arena. */
    private static final int WALL_X = LandPathGameTests.BANK_X;

    /** A wall that no animal of these tests steps or jumps over. */
    private static final int WALL_BLOCKS = 4;

    /** The side of a fence lies so far inside its block. */
    private static final double FENCE_INSET = 0.375;

    private static final float SOUTH = 0;
    private static final float WEST = 90;
    private static final float EAST = -90;

    /** The first ticks of a walk, in which the animal must take no step back. */
    private static final int FIRST_TICKS = 10;

    /** The middle of a double gate in the rows {@link #ROW} and the next one. */
    private static final double DOUBLE_GATE_Z = ROW + 1.0;

    private static final double TOLERANCE = 1.0E-3;

    /**
     * An animal 2 blocks before a gate has come to a stand after so many ticks. It stands beside
     * the last place of its new path then, and vanilla ends that path after 100 ticks.
     */
    private static final int STOP_TICKS = 60;

    private PathWalkGameTests() {
        throw new AssertionError("No PathWalkGameTests instances");
    }

    /** The way that an animal needs to come to rest when it brakes in the next tick, in blocks. */
    static double restBlocks(Dinosaur animal) {
        return animal.turnLimits().brakingWay(animal.ownMoveControl().pose().speed());
    }

    // The places of a path.

    /**
     * Vanilla's footprint of a body grows by a block at each whole number, so just below and just
     * above it the body walks to another point of each place. The search gives a body just below
     * the number a way through a gap of that number, which it walks, and one just above it none.
     * Then each body walks through a gap one block wider at the side of the arena and back to the
     * middle, so it comes to the wall at a slant and turns round its end. At last it walks up a
     * path of slabs to a place 4 blocks beside it: there it takes no straight way, so it must come
     * to each place. A wall on each side keeps the search out of the open field: it may look at 200
     * places only, and this test is not about its reach.
     */
    public static void aDinosaurOfWholeNumberWidthAdvancesThroughEveryNode(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        List<EntityType<? extends Dinosaur>> types =
                List.of(
                        EntityInit.DILOPHOSAURUS.get(),
                        EntityInit.TRICERATOPS.get(),
                        EntityInit.BRACHIOSAURUS.get());
        GameTestSequence sequence = helper.startSequence();
        for (int blocks = 1; blocks <= 3; blocks++) {
            int gap = blocks;
            sequence.thenExecute(() -> placeWall(helper, ROW, gap));
            for (double width : widthsRound(blocks)) {
                addWidthSearch(helper, sequence, types.get(blocks - 1), width, width < blocks);
            }
        }
        List<AABB> solids = new ArrayList<>();
        BlockPos behindTheWall = new BlockPos(17, FLOOR_Y, ROW);
        for (int blocks = 1; blocks <= 3; blocks++) {
            int gap = blocks + 1;
            sequence.thenExecute(() -> {
                solids.clear();
                solids.addAll(placeWall(helper, SIDE_ROW, gap));
            });
            for (double width : widthsRound(blocks)) {
                addWidthWalk(helper, sequence, types.get(blocks - 1), width, solids, behindTheWall);
            }
        }
        BlockPos onTheSlabs = new BlockPos(18, FLOOR_Y + 3, ROW - 4);
        sequence.thenExecute(() -> {
            solids.clear();
            placeWall(helper, FIRST_ROW, LAST_ROW);
            solids.addAll(placeSlabPath(helper));
            solids.add(placeSideWall(helper, FIRST_ROW + 2));
            solids.add(placeSideWall(helper, LAST_ROW - 4));
        });
        for (int blocks = 1; blocks <= 3; blocks++) {
            for (double width : widthsRound(blocks)) {
                addWidthWalk(helper, sequence, types.get(blocks - 1), width, solids, onTheSlabs);
            }
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    private static double[] widthsRound(int blocks) {
        double aside = 0.0004;
        return new double[] {blocks - aside, blocks + aside};
    }

    private static void addWidthSearch(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            double width,
            boolean isFitting) {
        BlockPos goal = new BlockPos(17, FLOOR_Y, ROW);
        Walk[] walk = new Walk[1];
        sequence.thenExecute(
                        () -> {
                            walk[0] = new Walk(helper, type, List.of());
                            // In the line of the gap, which is hardly wider than the body.
                            double middle = ROW + Mth.ceil(width) / 2.0;
                            walk[0].place(new Vec3(5.5, FLOOR_Y, middle), EAST);
                            walk[0].setWidth(width);
                        })
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            walk[0].assertWidth(width);
                            helper.assertValueEqual(
                                    walk[0].ask(goal).canReach(),
                                    isFitting,
                                    "a way through the gap for " + type + ", width " + width);
                        })
                .thenWaitUntil(() -> {
                    if (isFitting) {
                        walk[0].assertArrived(goal.getX() - 1);
                    }
                })
                .thenExecute(() -> walk[0].end());
    }

    private static void addWidthWalk(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            double width,
            List<AABB> solids,
            BlockPos goal) {
        Walk[] walk = new Walk[1];
        sequence.thenExecute(
                        () -> {
                            walk[0] = new Walk(helper, type, solids);
                            walk[0].place(new Vec3(2.5, FLOOR_Y, ROW + 0.5), EAST);
                            walk[0].setWidth(width);
                        })
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            walk[0].assertWidth(width);
                            walk[0].walkTo(goal);
                        })
                .thenWaitUntil(() -> walk[0].assertArrived(goal.getX() - 1))
                .thenExecute(() -> walk[0].end());
    }

    /**
     * Sets a wall across the arena with a gap in it.
     *
     * @return the two parts of the wall
     */
    private static List<AABB> placeWall(GameTestHelper helper, int gapRow, int gapBlocks) {
        for (int row = FIRST_ROW; row <= LAST_ROW; row++) {
            boolean isGap = row >= gapRow && row < gapRow + gapBlocks;
            for (int up = 0; up < WALL_BLOCKS; up++) {
                helper.setBlock(
                        new BlockPos(WALL_X, FLOOR_Y + up, row), isGap ? Blocks.AIR : Blocks.STONE);
            }
        }
        int top = FLOOR_Y + WALL_BLOCKS;
        return List.of(
                new AABB(WALL_X, FLOOR_Y, FIRST_ROW, WALL_X + 1, top, gapRow),
                new AABB(WALL_X, FLOOR_Y, gapRow + gapBlocks, WALL_X + 1, top, LAST_ROW + 1));
    }

    /**
     * Sets six slabs and blocks in turn across the arena, each half a block higher and two blocks
     * long. The last one goes to the far wall.
     *
     * @return the ground in each column
     */
    private static List<AABB> placeSlabPath(GameTestHelper helper) {
        int firstX = 8;
        int steps = 6;
        BlockState slab = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
        BlockState stone = Blocks.STONE.defaultBlockState();
        List<AABB> solids = new ArrayList<>();
        for (int x = firstX; x <= LAST_ROW; x++) {
            int halves = Math.min((x - firstX) / 2 + 1, steps);
            for (int up = 0; up < halves / 2; up++) {
                LandPathGameTests.fillLine(helper, x, FLOOR_Y + up, stone);
            }
            if (halves % 2 == 1) {
                LandPathGameTests.fillLine(helper, x, FLOOR_Y + halves / 2, slab);
            }
            double top = FLOOR_Y + halves / 2.0;
            solids.add(new AABB(x, FLOOR_Y, FIRST_ROW, x + 1, top, LAST_ROW + 1));
        }
        return solids;
    }

    /**
     * Sets a wall along the arena, higher than the path of slabs.
     *
     * @return the wall
     */
    private static AABB placeSideWall(GameTestHelper helper, int row) {
        int top = FLOOR_Y + WALL_BLOCKS + 2;
        for (int x = FIRST_ROW; x <= LAST_ROW; x++) {
            for (int y = FLOOR_Y; y < top; y++) {
                helper.setBlock(new BlockPos(x, y, row), Blocks.STONE);
            }
        }
        return new AABB(FIRST_ROW, FLOOR_Y, row, LAST_ROW + 1, top, row + 1);
    }

    /** On the path of slabs. */
    public static void aTriceratopsClimbsASlabPathOneSlabAtATimeAndDoesNotStall(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Walk walk = new Walk(helper, EntityInit.TRICERATOPS.get(), placeSlabPath(helper));
        walk.place(new Vec3(4, FLOOR_Y, ROW + 1), EAST);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS, () -> walk.walkTo(new BlockPos(20, FLOOR_Y + 3, ROW)))
                .thenWaitUntil(() -> walk.assertArrived(19))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            List.copyOf(walk.heights),
                            List.of(1.0, 1.5, 2.0, 2.5, 3.0, 3.5, 4.0),
                            "the heights at which it stood");
                    helper.assertTrue(
                            walk.highestStep <= 0.5 + TOLERANCE,
                            "it went up " + walk.highestStep + " in one tick");
                })
                .thenSucceed();
    }

    // The slide past the end of a wall.

    /**
     * A body of one block stands before a gap of two blocks. On one side it laps over the end of
     * the wall by 2 thousandths of a block, and that stopped it. So it slides a hair to the other
     * side. With a berry bush there, 2 thousandths of a block beside it, it does not: a bush has no
     * shape that stops a body, but it hurts.
     */
    public static void aBodyDoesNotSlidePastTheEndOfAWallIntoABerryBush(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeWall(helper, ROW, 2);
        GameTestSequence sequence = helper.startSequence();
        addSlidePastEdge(helper, sequence, -0.0051);
        sequence.thenExecute(() ->
                // With no look at its neighbours: a bush stays only on soil.
                helper.getLevel()
                        .setBlock(
                                helper.absolutePos(new BlockPos(WALL_X - 1, FLOOR_Y, ROW)),
                                Blocks.SWEET_BERRY_BUSH.defaultBlockState(),
                                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE));
        addSlidePastEdge(helper, sequence, 0);
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * The path begins behind the wall, so the body has no lane yet to which it could slide.
     *
     * @param aside how far to the south the body slides in the first tick of its path
     */
    private static void addSlidePastEdge(
            GameTestHelper helper, GameTestSequence sequence, double aside) {
        double width = widthsRound(1)[0];
        double wallEnd = ROW + 2;
        Vec3 start = new Vec3(WALL_X - 0.001 - width / 2, FLOOR_Y, wallEnd + 0.002 - width / 2);
        Walk[] walk = new Walk[1];
        sequence.thenExecute(
                        () -> {
                            walk[0] = new Walk(helper, EntityInit.DILOPHOSAURUS.get(), List.of());
                            walk[0].place(start, EAST);
                            walk[0].setWidth(width);
                        })
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            walk[0].assertWidth(width);
                            assertAside(helper, walk[0], start, 0);
                            List<Node> nodes = new ArrayList<>();
                            for (int x = WALL_X + 3; x <= WALL_X + 6; x++) {
                                BlockPos place =
                                        helper.absolutePos(new BlockPos(x, FLOOR_Y, ROW + 1));
                                nodes.add(new Node(place.getX(), place.getY(), place.getZ()));
                            }
                            BlockPos end = nodes.getLast().asBlockPos();
                            walk[0].animal.getNavigation().moveTo(new Path(nodes, end, true), 1);
                            // As after a step that the end of the wall stopped.
                            walk[0].animal.horizontalCollision = true;
                        })
                .thenExecuteAfter(1, () -> assertAside(helper, walk[0], start, aside))
                .thenExecute(() -> walk[0].end());
    }

    private static void assertAside(GameTestHelper helper, Walk walk, Vec3 start, double aside) {
        double way = walk.relative().z - start.z;
        GrowthGameTests.assertNear(helper, way, aside, 0.0005, "its way to the side");
    }

    // The first tick of a new path.

    /**
     * First a path that the test makes: its first place lies 2 blocks behind the animal. Then two
     * paths of the search to lower x. Such a path begins in the block of the animal, and a body of
     * 2 or 3 blocks walks to a point up to a block and a half behind it. An animal that wants to go
     * back turns on the spot for the first ticks, so its heading counts too, and all of it until it
     * is a block nearer to its goal.
     */
    public static void
            withItsFirstPointBehindItAnAnimalMakesNoMoveAwayFromTheGoalInTheFirstTenTicks(
                    GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        Vec3 onNode = new Vec3(ROW, FLOOR_Y, ROW + 1);
        addFirstTicks(
                helper,
                sequence,
                EntityInit.TRICERATOPS.get(),
                onNode,
                EAST,
                walk -> {
                    List<Node> nodes = new ArrayList<>();
                    for (int x : new int[] {ROW - 3, ROW, ROW + 1, ROW + 2, ROW + 3, ROW + 4}) {
                        BlockPos place = helper.absolutePos(new BlockPos(x, FLOOR_Y, ROW));
                        nodes.add(new Node(place.getX(), place.getY(), place.getZ()));
                    }
                    BlockPos end = nodes.getLast().asBlockPos();
                    walk.animal.getNavigation().moveTo(new Path(nodes, end, true), 1);
                });
        Vec3 lowInBlock = new Vec3(ROW + 0.05, FLOOR_Y, ROW + 0.5);
        for (EntityType<? extends Dinosaur> type :
                List.of(EntityInit.TRICERATOPS.get(), EntityInit.BRACHIOSAURUS.get())) {
            addFirstTicks(
                    helper,
                    sequence,
                    type,
                    lowInBlock,
                    WEST,
                    walk -> walk.walkTo(new BlockPos(4, FLOOR_Y, ROW)));
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    private static void addFirstTicks(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            Vec3 start,
            float yaw,
            Consumer<Walk> order) {
        Walk[] walk = new Walk[1];
        double[] nearest = {0};
        double way = yaw == EAST ? 1 : -1;
        sequence.thenExecute(
                        () -> {
                            walk[0] = new Walk(helper, type, List.of());
                            walk[0].place(start, yaw);
                        })
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            nearest[0] = way * walk[0].relative().x;
                            order.accept(walk[0]);
                            walk[0].check =
                                    () -> {
                                        double now = way * walk[0].relative().x;
                                        helper.assertTrue(
                                                now >= nearest[0] - TOLERANCE,
                                                type + " goes back to " + way * now);
                                        nearest[0] = Math.max(nearest[0], now);
                                        float heading = walk[0].animal.getYRot();
                                        helper.assertTrue(
                                                Mth.degreesDifferenceAbs(heading, yaw) < 45,
                                                type + " turns away from its goal: " + heading);
                                    };
                        })
                .thenIdle(FIRST_TICKS)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                way * (walk[0].relative().x - start.x) > 1,
                                type + " does not walk to its goal"))
                .thenExecute(() -> walk[0].end());
    }

    // The straight way.

    /**
     * The goal lies 13 blocks east and 6 south. A path on the block grid goes there in steps of 0
     * and 45 degrees, up to 2.9 blocks beside the straight line.
     */
    public static void onOpenGroundATriceratopsWalksAStraightLineToALaterNode(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Vec3 start = new Vec3(4, FLOOR_Y, 5);
        Walk walk = new Walk(helper, EntityInit.TRICERATOPS.get(), List.of());
        walk.place(start, (float) Math.toDegrees(Math.atan2(6, 13)) - 90);
        Vec3[] line = new Vec3[1];
        Vec3[] end = new Vec3[1];
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            Path path = walk.walkTo(new BlockPos(16, FLOOR_Y, 10));
                            // A body of 2 columns walks to a point one block past its node.
                            Vec3 last = Vec3.atLowerCornerOf(path.getEndNode().asBlockPos());
                            end[0] = helper.relativeVec(last.add(1, 0, 1));
                            line[0] = end[0].subtract(walk.relative()).normalize();
                        })
                .thenWaitUntil(() -> {
                    Vec3 left = end[0].subtract(walk.relative());
                    double beside = Math.abs(left.x * line[0].z - left.z * line[0].x);
                    helper.assertTrue(beside < 0.3, "it is " + beside + " blocks beside the line");
                })
                .thenExecuteFor(
                        150,
                        () -> {
                            Vec3 left = end[0].subtract(walk.relative());
                            double beside = Math.abs(left.x * line[0].z - left.z * line[0].x);
                            helper.assertTrue(
                                    beside < 0.3, "it is " + beside + " blocks beside the line");
                        })
                .thenWaitUntil(() -> walk.assertArrived(15))
                .thenSucceed();
    }

    /**
     * One trunk on the straight line to the goal, for a start in three rows. The way round it leads
     * close past its corner, and the body never touches it.
     */
    public static void theShortcutDoesNotCutACornerIntoATrunk(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        for (int up = 0; up < WALL_BLOCKS; up++) {
            helper.setBlock(new BlockPos(WALL_X, FLOOR_Y + up, ROW), Blocks.OAK_LOG);
        }
        List<AABB> trunk =
                List.of(new AABB(WALL_X, FLOOR_Y, ROW, WALL_X + 1, FLOOR_Y + WALL_BLOCKS, ROW + 1));
        GameTestSequence sequence = helper.startSequence();
        for (int row = ROW - 1; row <= ROW + 1; row++) {
            addWalkPastTrunk(helper, sequence, EntityInit.TRICERATOPS.get(), row, trunk);
        }
        addWalkPastTrunk(helper, sequence, EntityInit.BRACHIOSAURUS.get(), ROW, trunk);
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    private static void addWalkPastTrunk(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            int row,
            List<AABB> trunk) {
        Walk[] walk = new Walk[1];
        sequence.thenExecute(
                        () -> {
                            walk[0] = new Walk(helper, type, trunk);
                            walk[0].place(new Vec3(5.5, FLOOR_Y, row + 0.5), EAST);
                            walk[0].touchesNothing = true;
                        })
                .thenExecuteAfter(STAND_TICKS, () -> walk[0].walkTo(new BlockPos(18, FLOOR_Y, ROW)))
                .thenWaitUntil(() -> walk[0].assertArrived(17))
                .thenExecute(() -> walk[0].end());
    }

    /**
     * The way to the goal goes round the corner of a field, and the straight line goes over the
     * field: behind a fence, below a rim of 4 blocks, and of lava.
     */
    public static void theShortcutIsRefusedAcrossAFenceARimAndLava(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        GameTestSequence sequence = helper.startSequence();
        Field field = new Field(helper);
        field.addWalk(sequence, "the fence", 0, 0.375, () -> field.placeFence(Blocks.OAK_FENCE));
        field.addWalk(
                sequence,
                "the rim",
                4,
                0.1,
                () -> {
                    field.placeFence(Blocks.AIR);
                    field.placeWayOnBank(4, Blocks.STONE);
                });
        field.addWalk(
                sequence,
                "the lava",
                0,
                0.1,
                () -> {
                    field.placeWayOnBank(4, Blocks.AIR);
                    field.fillWithLava();
                });
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * A field in the corner of the arena at low x and high z, and the way round its free corner.
     */
    private record Field(GameTestHelper helper) {
        private static final int LAST_X = 15;
        private static final int FIRST_Z = 8;

        void addWalk(
                GameTestSequence sequence, String what, int height, double inset, Runnable scene) {
            Walk[] walk = new Walk[1];
            sequence.thenExecute(
                            () -> {
                                scene.run();
                                walk[0] =
                                        new Walk(
                                                this.helper,
                                                EntityInit.TRICERATOPS.get(),
                                                List.of());
                                walk[0].place(new Vec3(4, FLOOR_Y + height, 6), EAST);
                                walk[0].check = () -> this.assertOutside(walk[0], height, inset);
                            })
                    .thenExecuteAfter(
                            STAND_TICKS,
                            () -> walk[0].walkTo(new BlockPos(18, FLOOR_Y + height, 18)))
                    .thenWaitUntil(() -> {
                        Vec3 place = walk[0].relative();
                        this.helper.assertTrue(
                                place.x > 17 && place.z > 17,
                                "it came only to " + place + " at " + what);
                    })
                    .thenExecute(() -> walk[0].end());
        }

        /** Whether no part of the body is over the field, but for its outer edge, or below it. */
        private void assertOutside(Walk walk, int height, double inset) {
            Vec3 place = walk.relative();
            double half = walk.animal.getBbWidth() / 2;
            this.helper.assertTrue(
                    place.x - half >= LAST_X + 1 - inset || place.z + half <= FIRST_Z + inset,
                    "its body is over the field at " + place);
            this.helper.assertTrue(
                    place.y >= FLOOR_Y + height - TOLERANCE, "it went down at " + place);
        }

        void placeFence(Block fence) {
            for (int x = FIRST_ROW; x <= LAST_X; x++) {
                this.helper.setBlock(new BlockPos(x, FLOOR_Y, FIRST_Z), fence);
            }
            for (int z = FIRST_Z; z <= LAST_ROW; z++) {
                this.helper.setBlock(new BlockPos(LAST_X, FLOOR_Y, z), fence);
            }
        }

        /** Raises the ground beside the field, 5 blocks wide. */
        void placeWayOnBank(int height, Block block) {
            for (BlockPos pos :
                    BlockPos.betweenClosed(
                            new BlockPos(2, FLOOR_Y, FIRST_Z - 5),
                            new BlockPos(LAST_X + 5, FLOOR_Y + height - 1, 20))) {
                if (pos.getX() > LAST_X || pos.getZ() < FIRST_Z) {
                    this.helper.setBlock(pos, block);
                }
            }
        }

        /** Lava level with the floor. It lies on stone. */
        void fillWithLava() {
            for (int x = FIRST_ROW; x <= LAST_X; x++) {
                for (int z = FIRST_Z; z <= LAST_ROW; z++) {
                    this.helper.setBlock(new BlockPos(x, FLOOR_Y - 2, z), Blocks.STONE);
                    this.helper.setBlock(new BlockPos(x, FLOOR_Y - 1, z), Blocks.LAVA);
                }
            }
        }
    }

    /**
     * A fence across the arena, over which the Gallimimus jumps, so its straight way leads to the
     * place of the jump. When it is on its way a pillar comes to stand before it. No block update
     * tells of it, so vanilla plans no new path: only the check of the way can see it. It jumps
     * beside its row then, and the goal lies so far behind that its circle leads back to the row.
     */
    public static void aGallimimusGoesRoundAPillarThatIsSetOnItsStraightWayToAJump(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int fenceX = 17;
        LandPathGameTests.fillLine(helper, fenceX, FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState());
        BlockPos pillar = new BlockPos(WALL_X, FLOOR_Y, ROW);
        AABB stone = new AABB(pillar).expandTowards(0, 2, 0);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), List.of());
        walk.place(new Vec3(4.5, FLOOR_Y, ROW + 0.5), EAST);
        walk.check = () -> walk.touchesNothing = walk.relative().x < fenceX - 2;
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS, () -> walk.walkTo(new BlockPos(fenceX + 4, FLOOR_Y, ROW)))
                .thenWaitUntil(
                        () -> helper.assertTrue(walk.relative().x > 6, "it is not on its way"))
                .thenExecute(() -> {
                    for (int up = 0; up < 3; up++) {
                        helper.getLevel()
                                .setBlock(
                                        helper.absolutePos(pillar.above(up)),
                                        Blocks.STONE.defaultBlockState(),
                                        Block.UPDATE_KNOWN_SHAPE);
                    }
                    walk.solids(List.of(stone));
                })
                .thenWaitUntil(() -> walk.assertArrived(fenceX + 2))
                .thenSucceed();
    }

    /**
     * Lava comes to lie across the arena, right behind the way that a running Velociraptor needs to
     * come to rest. Vanilla plans no new path in time: on a straight way one place of the path is
     * left, so it looks for changed blocks only a block round the middle of the way, and it plans
     * no second path within a second. The test ends before the lava flows.
     */
    public static void lavaThatComesRightInFrontOfARunnerStopsIt(GameTestHelper helper) {
        BlockState lava = Blocks.LAVA.defaultBlockState();
        Walk walk =
                addHazardBeforeRunner(
                        helper, x -> LandPathGameTests.fillLine(helper, x, FLOOR_Y, lava));
        walk.sequence
                .thenExecuteAfter(
                        25,
                        () ->
                                helper.assertTrue(
                                        walk.animal.ownMoveControl().pose().speed()
                                                <= walk.animal.walkBlocksPerTick(),
                                        "it still runs before the lava"))
                .thenSucceed();
    }

    /**
     * As the test with lava, with a fire that a new path leads round. The animal knows the ground
     * there from its last look. If it trusted that, a straight way would lead through the fire
     * again.
     */
    public static void aRunnerGoesRoundAFireThatComesRightInFrontOfIt(GameTestHelper helper) {
        int half = 1;
        for (int x = WALL_X; x < WALL_X + 5; x++) {
            for (int row = ROW - half; row <= ROW + half; row++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y - 1, row), Blocks.NETHERRACK);
            }
        }
        Walk walk =
                addHazardBeforeRunner(
                        helper,
                        x -> {
                            for (int row = ROW - half; row <= ROW + half; row++) {
                                helper.setBlock(new BlockPos(x, FLOOR_Y, row), Blocks.FIRE);
                                helper.setBlock(new BlockPos(x + 1, FLOOR_Y, row), Blocks.FIRE);
                            }
                        });
        walk.sequence.thenWaitUntil(() -> walk.assertArrived(19)).thenSucceed();
    }

    /**
     * Between two walls a Gallimimus has no room to spare, so it takes no straight way. The game
     * tells nobody of a fire, because it has no shape.
     */
    public static void aFireInALaneStopsAnAnimalThatTakesNoStraightWay(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int lastX = 20;
        for (int row : new int[] {ROW - 1, ROW + 1}) {
            WaterPathGameTests.fill(helper, 3, lastX, FLOOR_Y, FLOOR_Y + 2, row, row, Blocks.STONE);
        }
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), List.of());
        walk.place(new Vec3(4.5, FLOOR_Y, ROW + 0.5), EAST);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walk.walkTo(new BlockPos(lastX, FLOOR_Y, ROW)))
                .thenWaitUntil(
                        () -> helper.assertTrue(walk.relative().x > 8, "it is not on its way"))
                .thenExecute(() -> {
                    int fireX = Mth.ceil(walk.nose() + walk.restBlocks()) + 1;
                    helper.setBlock(new BlockPos(fireX, FLOOR_Y - 1, ROW), Blocks.NETHERRACK);
                    helper.setBlock(new BlockPos(fireX, FLOOR_Y, ROW), Blocks.FIRE);
                    walk.check =
                            () ->
                                    helper.assertTrue(
                                            walk.nose() <= fireX + TOLERANCE,
                                            "its nose is at "
                                                    + walk.nose()
                                                    + ", in the fire at "
                                                    + fireX);
                })
                .thenIdle(80)
                .thenSucceed();
    }

    public static void aFireOnAStepUpStopsAnAnimal(GameTestHelper helper) {
        stopsBeforeAFireOnAStep(helper, FLOOR_Y, FLOOR_Y + 1);
    }

    public static void aFireBelowAStepDownStopsAnAnimal(GameTestHelper helper) {
        stopsBeforeAFireOnAStep(helper, FLOOR_Y + 1, FLOOR_Y);
    }

    /** A lane with one step. The fire comes onto the first block behind it during the walk. */
    private static void stopsBeforeAFireOnAStep(GameTestHelper helper, int feetY, int behindY) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int stepX = 15;
        int lastX = 21;
        for (int row : new int[] {ROW - 1, ROW + 1}) {
            WaterPathGameTests.fill(helper, 3, lastX, FLOOR_Y, FLOOR_Y + 3, row, row, Blocks.STONE);
        }
        int highFirst = feetY > behindY ? 3 : stepX;
        int highLast = feetY > behindY ? stepX - 1 : lastX;
        WaterPathGameTests.fill(
                helper, highFirst, highLast, FLOOR_Y, FLOOR_Y, ROW, ROW, Blocks.STONE);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), List.of());
        walk.place(new Vec3(4.5, feetY, ROW + 0.5), EAST);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walk.walkTo(new BlockPos(lastX, behindY, ROW)))
                .thenWaitUntil(
                        () -> helper.assertTrue(walk.relative().x > 8, "it is not on its way"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            walk.nose() + walk.restBlocks() < stepX - 1, "too late for the fire");
                    helper.setBlock(new BlockPos(stepX, behindY - 1, ROW), Blocks.NETHERRACK);
                    helper.setBlock(new BlockPos(stepX, behindY, ROW), Blocks.FIRE);
                    walk.check =
                            () ->
                                    helper.assertTrue(
                                            walk.nose() <= stepX + TOLERANCE,
                                            "its nose is at " + walk.nose() + ", in the fire");
                })
                .thenIdle(100)
                .thenSucceed();
    }

    /**
     * A Tyrannosaurus runs over rails and loses its goal right before a fire. It rolls out no
     * farther than its glide takes it: a rail does it no harm, so it does not run on to get away.
     */
    public static void aRunnerOnRailsThatLosesItsGoalDoesNotRollIntoAFire(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Walk walk = new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), List.of());
        walk.place(new Vec3(3, FLOOR_Y, ROW + 0.5), EAST);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walk.runTo(new BlockPos(20, FLOOR_Y, ROW)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                walk.relative().x > 8
                                        && walk.fireBehindGlide() - walk.glideEnd() < 0.4,
                                "it is not on its way"))
                .thenExecute(() -> {
                    walk.assertRuns();
                    int fireX = walk.fireBehindGlide();
                    int y = FLOOR_Y;
                    WaterPathGameTests.fill(
                            helper,
                            fireX,
                            fireX,
                            y - 1,
                            y - 1,
                            ROW - 3,
                            ROW + 3,
                            Blocks.NETHERRACK);
                    WaterPathGameTests.fill(
                            helper, fireX, fireX, y, y, ROW - 3, ROW + 3, Blocks.FIRE);
                    WaterPathGameTests.fill(
                            helper, fireX - 6, fireX - 1, y, y, ROW - 3, ROW + 3, Blocks.RAIL);
                    walk.animal.getNavigation().stop();
                    walk.check =
                            () ->
                                    helper.assertTrue(
                                            walk.nose() <= fireX + TOLERANCE,
                                            "its nose is at "
                                                    + walk.nose()
                                                    + ", in the fire at "
                                                    + fireX);
                })
                .thenIdle(40)
                .thenSucceed();
    }

    /**
     * An animal knows the open ground before it from its last look. Then a rock comes there, and it
     * gets a path round it. Its first aim on the new path leads past the rock too.
     */
    public static void theFirstAimOnANewPathLeadsPastABlockThatJustCame(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), List.of());
        walk.place(new Vec3(5.5, FLOOR_Y, ROW + 0.5), EAST);
        BlockPos goal = new BlockPos(20, FLOOR_Y, ROW);
        AABB rock = new AABB(WALL_X, FLOOR_Y, ROW - 1, WALL_X + 1, FLOOR_Y + WALL_BLOCKS, ROW + 2);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walk.walkTo(goal))
                .thenWaitUntil(() ->
                        helper.assertTrue(walk.wanted().x > WALL_X + 1, "it takes no straight way"))
                .thenExecuteAfter(
                        4,
                        () -> {
                            WaterPathGameTests.fill(
                                    helper,
                                    WALL_X,
                                    WALL_X,
                                    FLOOR_Y,
                                    FLOOR_Y + WALL_BLOCKS - 1,
                                    ROW - 1,
                                    ROW + 1,
                                    Blocks.STONE);
                            walk.walkTo(goal);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            double half = walk.animal.getBbWidth() / 2 - TOLERANCE;
                            Vec3 up = new Vec3(0, 0.5, 0);
                            Vec3 from = walk.relative().add(up);
                            Vec3 to = walk.wanted().add(up);
                            helper.assertTrue(
                                    rock.inflate(half, 0, half).clip(from, to).isEmpty(),
                                    "its way from " + from + " to " + to + " leads into the rock");
                        })
                .thenWaitUntil(() -> walk.assertArrived(19))
                .thenSucceed();
    }

    /**
     * Lets a Velociraptor run to the east, and sets a hazard as near before it as it can still
     * stop. It planned its path shortly before, as a hunter does. From then on it may not burn.
     *
     * @param hazard sets the hazard, whose first column it gets
     * @return the walk; its sequence goes on after the hazard is set
     */
    private static Walk addHazardBeforeRunner(GameTestHelper helper, IntConsumer hazard) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Walk walk = new Walk(helper, EntityInit.VELOCIRAPTOR.get(), List.of());
        walk.place(new Vec3(3.5, FLOOR_Y, ROW + 0.5), EAST);
        ChunkLoadWatch.guard(helper);
        walk.sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                STAND_TICKS,
                                () -> walk.runTo(new BlockPos(RUN_GOAL_X, FLOOR_Y, ROW)))
                        .thenWaitUntil(() ->
                                helper.assertTrue(walk.relative().x > 9, "it is not on its way"))
                        .thenExecute(() -> walk.animal.getNavigation().recomputePath())
                        .thenWaitUntil(() ->
                                helper.assertTrue(walk.relative().x > 10.5, "it is not on its way"))
                        .thenExecute(() -> {
                            walk.assertRuns();
                            int first = Mth.ceil(walk.nose() + walk.restBlocks());
                            helper.assertTrue(
                                    first + 2 < RUN_GOAL_X,
                                    "its way does not cross the hazard at " + first);
                            hazard.accept(first);
                            walk.check =
                                    () ->
                                            helper.assertFalse(
                                                    walk.animal.isOnFire(),
                                                    "it burns, its nose is at "
                                                            + walk.nose()
                                                            + ", the hazard at "
                                                            + first);
                        });
        return walk;
    }

    /**
     * A Tyrannosaurus runs across open ground. A wall comes to stand before it, as near as it can
     * still stop, and it gets a new goal beside it. Its turning circle at a run is wider than the
     * room before the wall, so it must stop to turn.
     */
    public static void aRunnerThatMustTurnRightBeforeAWallDoesNotTouchIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Walk walk = new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), List.of());
        walk.place(new Vec3(3, FLOOR_Y, ROW + 5), EAST);
        BlockPos goal = new BlockPos(9, FLOOR_Y, 3);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walk.runTo(new BlockPos(20, FLOOR_Y, ROW + 4)))
                .thenWaitUntil(() -> {
                    double wall = walk.nose() + walk.restBlocks();
                    helper.assertTrue(
                            walk.relative().x > 8 && Mth.ceil(wall) - wall < 0.35,
                            "it is not on its way");
                })
                .thenExecute(() -> {
                    int wallX = Mth.ceil(walk.nose() + walk.restBlocks());
                    walk.assertRuns();
                    for (int up = 0; up < WALL_BLOCKS; up++) {
                        LandPathGameTests.fillLine(
                                helper, wallX, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
                    }
                    walk.touchesNothing = true;
                    walk.runTo(goal);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                walk.animal.getNavigation().isDone()
                                        && walk.relative().z < goal.getZ() + 2,
                                "it is still on its way at " + walk.relative()))
                .thenSucceed();
    }

    /**
     * Three rises of one block, 3 blocks apart, on a straight path. A straight way ends before each
     * rise, and the block behind its end is no wall: a runner steps onto it at its run.
     */
    public static void aRunningVelociraptorKeepsItsSpeedUpAStair(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int firstX = 9;
        int rises = 3;
        for (int x = firstX; x <= LAST_ROW; x++) {
            for (int up = 0; up < Math.min((x - firstX) / 3 + 1, rises); up++) {
                LandPathGameTests.fillLine(
                        helper, x, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
            }
        }
        Walk walk = new Walk(helper, EntityInit.VELOCIRAPTOR.get(), List.of());
        walk.place(new Vec3(2.5, FLOOR_Y, ROW + 0.5), EAST);
        double least = 0.85 * walk.animal.runBlocksPerTick();
        walk.check =
                () -> {
                    Vec3 place = walk.relative();
                    double step = place.subtract(walk.lastPlace).horizontalDistance();
                    helper.assertTrue(
                            place.x < firstX - 3
                                    || place.x > firstX + 3 * rises - 2
                                    || step >= least,
                            "it slows down to " + step + " at " + place);
                };
        BlockPos goal = new BlockPos(20, FLOOR_Y + rises, ROW);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walk.runTo(goal))
                .thenWaitUntil(() -> walk.assertArrived(goal.getX() - 1))
                .thenSucceed();
    }

    // Turns before a wall.

    /**
     * A wall stands across the arena, one block before the front of the animal, and its way leads
     * off along the wall, almost a quarter turn aside. The curve of its walk is wider than that
     * block. So it turns where it stands and does not touch the wall.
     */
    public static void anAnimalWithAWideCurveTurnsOffBeforeAWallAndDoesNotTouchIt(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        for (int up = 0; up < 3; up++) {
            LandPathGameTests.fillLine(
                    helper, WALL_X, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
        }
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type :
                List.of(EntityInit.TYRANNOSAURUS_REX.get(), EntityInit.BRACHIOSAURUS.get())) {
            Walk[] walk = new Walk[1];
            sequence.thenExecute(
                            () -> {
                                walk[0] = new Walk(helper, type, List.of());
                                float width = walk[0].animal.getBbWidth();
                                double x = WALL_X - 1 - width / 2;
                                walk[0].place(new Vec3(x, FLOOR_Y, 16.5), EAST);
                                walk[0].touchesNothing = true;
                            })
                    .thenExecuteAfter(
                            STAND_TICKS,
                            () -> {
                                int cells = Mth.floor(walk[0].animal.getBbWidth() + 1);
                                walk[0].walkTo(new BlockPos(WALL_X - cells, FLOOR_Y, 4));
                            })
                    .thenWaitUntil(() -> {
                        double z = walk[0].relative().z;
                        helper.assertTrue(z < 7, walk[0].name() + " came only to z " + z);
                    })
                    .thenExecute(() -> walk[0].end());
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * A Brachiosaurus stands half a block beside a long wall and faces along it. Its goal is 8
     * blocks behind it and a little nearer to the wall, so the short way round leads towards the
     * wall. It walks round on its circle on the free side, and not backward along the wall.
     */
    public static void aBrachiosaurusBesideALongWallDoesNotWalkBackwardToAGoalBehindIt(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        int wallRow = ROW - 9;
        for (int x = FIRST_ROW; x <= LAST_ROW; x++) {
            for (int up = 0; up < 3; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, wallRow), Blocks.STONE);
            }
        }
        Walk walk = new Walk(helper, EntityInit.BRACHIOSAURUS.get(), List.of());
        double z = wallRow + 1.5 + walk.animal.getBbWidth() / 2;
        walk.place(new Vec3(12.5, FLOOR_Y, z), EAST);
        BackWatch watch = new BackWatch(walk.animal);
        walk.check =
                () -> {
                    watch.tick();
                    helper.assertTrue(watch.starts == 0, "it walks backward at " + walk.relative());
                };
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS, () -> walk.walkTo(new BlockPos(4, FLOOR_Y, wallRow + 1)))
                .thenWaitUntil(() -> {
                    Vec3 place = walk.relative();
                    helper.assertTrue(place.x < 8.5, "it came only to " + place);
                })
                .thenSucceed();
    }

    /**
     * A wall begins 2 blocks beside the way of a Brachiosaurus that faces away from its goal. Its
     * curve would lead it round the end of the wall. It comes to its goal, on its own side of the
     * wall, and does not step onto it.
     */
    public static void aBrachiosaurusThatTurnsAtTheEndOfAWallComesToItsGoalBesideIt(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        for (int x = WALL_X - 4; x <= WALL_X + 6; x++) {
            for (int up = 0; up < 3; up++) {
                helper.setBlock(new BlockPos(x, FLOOR_Y + up, ROW + 2), Blocks.STONE);
            }
        }
        Walk walk = new Walk(helper, EntityInit.BRACHIOSAURUS.get(), List.of());
        walk.place(new Vec3(6.5, FLOOR_Y, ROW + 0.5), SOUTH);
        walk.check =
                () ->
                        helper.assertTrue(
                                walk.relative().y < FLOOR_Y + 0.5,
                                "it is on the wall at " + walk.relative());
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS, () -> walk.walkTo(new BlockPos(15, FLOOR_Y, ROW - 1)))
                .thenWaitUntil(() -> {
                    Vec3 place = walk.relative();
                    helper.assertTrue(
                            place.x > 15 && place.z < ROW + 2, "it came only to " + place);
                })
                .thenSucceed();
    }

    // Gates.

    /**
     * A single gate, to which the animal comes at a slant: it is 0.8 wide and the gap between the
     * fences 1.0, and it touches nothing. Then a double gate straight ahead of one half of it: the
     * animal goes to the middle of both, and it is on its line when its trunk comes to the gate.
     */
    public static void aGallimimusAimsSquareThroughAnOpenGateFromThreeBlocksBefore(
            GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        Walk[] walk = new Walk[1];
        GameTestSequence sequence = helper.startSequence();
        sequence.thenExecute(
                        () -> {
                            placeGate(helper, 1, true);
                            walk[0] = gateWalker(helper, 8.5);
                        })
                .thenExecuteAfter(STAND_TICKS, () -> walk[0].walkTo(new BlockPos(18, FLOOR_Y, ROW)))
                .thenWaitUntil(() -> walk[0].assertArrived(16))
                .thenExecute(() -> {
                    walk[0].assertCrossedAt(ROW + 0.5, 15);
                    walk[0].end();
                    placeGate(helper, 2, true);
                    walk[0] = gateWalker(helper, ROW + 0.5);
                    walk[0].check = walk[0]::assertOnLineInGate;
                })
                .thenExecuteAfter(STAND_TICKS, () -> walk[0].walkTo(new BlockPos(18, FLOOR_Y, ROW)))
                .thenWaitUntil(() -> walk[0].assertArrived(16))
                .thenExecute(() -> walk[0].assertCrossedAt(DOUBLE_GATE_Z, 15));
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /**
     * The animal goes straight on until its trunk is out of the double gate. Then it goes back to
     * the row of its path: its walk ends within half its width of the middle of its goal.
     */
    public static void theAimEndsOneBlockPastTheGate(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeGate(helper, 2, true);
        Walk walk = gateWalker(helper, ROW + 0.5);
        walk.check = walk::assertOnLineInGate;
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walk.walkTo(new BlockPos(20, FLOOR_Y, ROW)))
                .thenWaitUntil(() -> walk.assertArrived(18))
                .thenExecute(() -> {
                    walk.assertCrossedAt(DOUBLE_GATE_Z, 15);
                    GrowthGameTests.assertNear(
                            helper, walk.relative().z, ROW + 0.5, 0.4, "its row behind the gate");
                })
                .thenSucceed();
    }

    /**
     * The path of an animal ends in one half of an open double gate. On the way through the middle
     * of both it goes past that place half a block beside it. Its walk ends there.
     */
    public static void aWalkThatEndsInAnOpenDoubleGateEndsThere(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeGate(helper, 2, true);
        endsInThePassage(helper, EntityInit.GALLIMIMUS.get());
    }

    /** As with the gate, but the search itself marks the doors. */
    public static void aWalkThatEndsInAnOpenDoubleDoorEndsThere(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeWall(helper, ROW, 2);
        placeOpenDoor(helper, ROW, DoorHingeSide.LEFT);
        placeOpenDoor(helper, ROW + 1, DoorHingeSide.RIGHT);
        endsInThePassage(helper, EntityInit.VELOCIRAPTOR.get());
    }

    /** One animal for each half of the passage; each comes along the middle of both. */
    private static void endsInThePassage(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        GameTestSequence sequence = helper.startSequence();
        for (int row = ROW; row <= ROW + 1; row++) {
            BlockPos goal = new BlockPos(WALL_X, FLOOR_Y, row);
            Walk[] walk = new Walk[1];
            sequence.thenExecute(
                            () -> {
                                walk[0] = new Walk(helper, type, List.of());
                                walk[0].place(new Vec3(4.5, FLOOR_Y, DOUBLE_GATE_Z), EAST);
                            })
                    .thenExecuteAfter(
                            STAND_TICKS,
                            () -> {
                                // Vanilla takes a gate for a solid block and looks above it, so
                                // the path does not say that it reaches this goal.
                                helper.assertValueEqual(
                                        walk[0].ask(goal).getEndNode().asBlockPos(),
                                        helper.absolutePos(goal),
                                        "the end of the path");
                            })
                    .thenWaitUntil(() -> walk[0].assertArrived(WALL_X - 0.5))
                    .thenExecuteAfter(
                            STAND_TICKS,
                            () -> {
                                double x = walk[0].relative().x;
                                helper.assertTrue(x < WALL_X + 1.5, "it went on to x " + x);
                                walk[0].end();
                            });
        }
        ChunkLoadWatch.guard(helper);
        sequence.thenSucceed();
    }

    /** Sets both halves of an open door in the wall, with its panel beside the way through. */
    private static void placeOpenDoor(GameTestHelper helper, int row, DoorHingeSide hinge) {
        BlockState lower =
                Blocks.OAK_DOOR
                        .defaultBlockState()
                        .setValue(DoorBlock.FACING, Direction.EAST)
                        .setValue(DoorBlock.HINGE, hinge)
                        .setValue(DoorBlock.OPEN, true);
        BlockPos place = helper.absolutePos(new BlockPos(WALL_X, FLOOR_Y, row));
        int flags = Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE;
        helper.getLevel().setBlock(place, lower, flags);
        helper.getLevel()
                .setBlock(
                        place.above(),
                        lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER),
                        flags);
    }

    /**
     * The search gives no way through a closed gate. Then an open one closes 2 blocks ahead. In the
     * first tick no block update tells of it, so vanilla plans no new path, and the animal must see
     * it itself. Then the update comes, as in play. The animal stops before the gate and does not
     * touch it.
     */
    public static void aClosedGateChangesNothingAndStaysClosed(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        placeGate(helper, 2, false);
        Walk walk = gateWalker(helper, ROW + 0.5);
        BlockPos goal = new BlockPos(18, FLOOR_Y, ROW);
        double fence = WALL_X + FENCE_INSET;
        walk.check =
                () -> {
                    double front = walk.relative().x + walk.animal.getBbWidth() / 2;
                    helper.assertTrue(front <= fence + TOLERANCE, "its front is at x " + front);
                };
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () ->
                                helper.assertFalse(
                                        walk.ask(goal).canReach(),
                                        "there is a way through a closed gate"))
                .thenExecuteAfter(
                        LandPathGameTests.NO_WAY_TICKS,
                        () -> {
                            assertGate(helper, false);
                            walk.animal.getNavigation().stop();
                            walk.moveTo(new Vec3(5.5, FLOOR_Y, ROW + 0.5));
                            placeGate(helper, 2, true);
                        })
                .thenExecuteAfter(STAND_TICKS, () -> walk.walkTo(goal))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                walk.relative().x > WALL_X + 0.5 - 2, "it is not near the gate"))
                .thenExecute(() -> {
                    double z = walk.relative().z;
                    helper.assertTrue(z > ROW + 0.6, "it keeps its row at an open gate, z " + z);
                    setGate(helper, ROW, false, Block.UPDATE_KNOWN_SHAPE);
                    setGate(helper, ROW + 1, false, Block.UPDATE_KNOWN_SHAPE);
                    walk.mayStand = true;
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    walk.animal.getNavigation().isInProgress(), "its path is gone");
                            for (int row = ROW; row <= ROW + 1; row++) {
                                BlockPos gate =
                                        helper.absolutePos(new BlockPos(WALL_X, FLOOR_Y, row));
                                BlockState shut = helper.getLevel().getBlockState(gate);
                                helper.getLevel()
                                        .sendBlockUpdated(
                                                gate,
                                                shut.setValue(FenceGateBlock.OPEN, true),
                                                shut,
                                                Block.UPDATE_ALL);
                            }
                        })
                .thenExecuteAfter(STOP_TICKS, () -> assertGate(helper, false))
                .thenSucceed();
    }

    private static Walk gateWalker(GameTestHelper helper, double z) {
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), List.of());
        walk.place(new Vec3(4.5, FLOOR_Y, z), EAST);
        walk.touchesNothing = true;
        return walk;
    }

    /**
     * Sets a wall across the arena with a gate in it, from {@link #ROW} on. The block on each side
     * of the gate is a fence. A Gallimimus would jump a closed gate, so a beam lies 4 blocks over
     * the ground: it walks under it, and its body of 2.39 blocks has no room to rise over the gate.
     */
    private static void placeGate(GameTestHelper helper, int gates, boolean isOpen) {
        placeWall(helper, ROW, gates);
        // The beam is above the arena, which vanilla does not clear.
        TestCleanup.atEnd(helper, () -> placeBeam(helper, gates, Blocks.AIR));
        placeBeam(helper, gates, Blocks.STONE);
        for (int row : new int[] {ROW - 1, ROW + gates}) {
            for (int up = 0; up < 3; up++) {
                helper.setBlock(new BlockPos(WALL_X, FLOOR_Y + up, row), Blocks.OAK_FENCE);
            }
        }
        for (int gate = 0; gate < gates; gate++) {
            setGate(helper, ROW + gate, isOpen, Block.UPDATE_ALL);
        }
    }

    private static void placeBeam(GameTestHelper helper, int gates, Block block) {
        for (int gate = 0; gate < gates; gate++) {
            helper.setBlock(new BlockPos(WALL_X, FLOOR_Y + 4, ROW + gate), block);
        }
    }

    private static void setGate(GameTestHelper helper, int row, boolean isOpen, int flags) {
        BlockState gate =
                Blocks.OAK_FENCE_GATE
                        .defaultBlockState()
                        .setValue(FenceGateBlock.FACING, Direction.EAST)
                        .setValue(FenceGateBlock.OPEN, isOpen);
        BlockPos place = helper.absolutePos(new BlockPos(WALL_X, FLOOR_Y, row));
        helper.getLevel().setBlock(place, gate, flags);
    }

    private static void assertGate(GameTestHelper helper, boolean isOpen) {
        BlockState gate = helper.getBlockState(new BlockPos(WALL_X, FLOOR_Y, ROW));
        helper.assertTrue(
                gate.is(Blocks.OAK_FENCE_GATE) && gate.getValue(FenceGateBlock.OPEN) == isOpen,
                "the gate is " + gate);
    }

    // The animal.

    /** One animal with no behaviours that a test sends on a path, and what it did in each tick. */
    private static final class Walk {
        /** An animal on a path that gets nowhere for so long stalls (D388). */
        private static final int STALL_TICKS = 20;

        /**
         * As {@link #STALL_TICKS}, for the species that go backward once for the room of a turn:
         * with the braking before it and the first quarter block they need 24 and 29 ticks.
         */
        private static final Map<EntityType<?>, Integer> WAY_BACK_TICKS =
                Map.of(EntityInit.GALLIMIMUS.get(), 25, EntityInit.BRACHIOSAURUS.get(), 30);

        /** An animal gets somewhere when it is this far from where its count began, in blocks. */
        private static final double STALL_BLOCKS = 0.25;

        final Dinosaur animal;
        private final GameTestHelper helper;
        private @Nullable WalkVerdict verdict;

        /** Whether it fails the test when the body runs against a block. */
        private boolean touchesNothing;

        /** Whether it may stand on its path: its way was closed. */
        private boolean mayStand;

        /** What the test does with it, when a helper sets the scene. */
        private @Nullable GameTestSequence sequence;

        /** What the test looks at in each tick. */
        private Runnable check = () -> {};

        /** Where it was one tick ago, relative to the test: its aim is from there. */
        private Vec3 lastPlace = Vec3.ZERO;

        private Vec3 stallPlace = Vec3.ZERO;
        private int stallTicks;

        /** The heights at which it stood on the ground, relative to the test. */
        private final TreeSet<Double> heights = new TreeSet<>();

        private double highestStep;

        /** Where it was, and its yaw, in each tick in which it was in the wall. */
        private final List<Vec3> crossings = new ArrayList<>();

        private final List<Float> crossingYaws = new ArrayList<>();

        /**
         * Spawns the animal.
         *
         * @param solids the solid boxes of the scene, or none for no verdict on them
         */
        Walk(GameTestHelper helper, EntityType<? extends Dinosaur> type, List<AABB> solids) {
            this.helper = helper;
            this.animal = LandPathGameTests.walker(helper, type, LandPathGameTests.START, 1);
            this.solids(solids);
            helper.onEachTick(this::tick);
        }

        /** Judges the walk against these boxes from now on. */
        void solids(List<AABB> solids) {
            this.verdict = solids.isEmpty() ? null : WalkVerdict.of(this.helper, solids);
        }

        /** Puts the animal at a place and turns all of it. Before its first tick only. */
        void place(Vec3 at, float yaw) {
            Vec3 place = this.helper.absoluteVec(at);
            this.animal.snapTo(place.x, place.y, place.z, yaw, 0F);
            this.animal.setYBodyRot(yaw);
            this.animal.setYHeadRot(yaw);
            this.moveTo(at);
        }

        void moveTo(Vec3 at) {
            this.animal.snapTo(this.helper.absoluteVec(at));
            this.lastPlace = at;
            this.stallPlace = at;
        }

        /** Makes the body wider or narrower; its height goes with it. */
        void setWidth(double width) {
            AttributeInstance scale = this.animal.getAttribute(Attributes.SCALE);
            scale.addTransientModifier(
                    new AttributeModifier(
                            Constants.modLoc("test_width"),
                            width / this.animal.getBbWidth() - 1,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            this.animal.refreshDimensions();
        }

        void assertWidth(double width) {
            GrowthGameTests.assertNear(
                    this.helper, this.animal.getBbWidth(), width, 0.0001, "its width");
        }

        /** Asks for a path and walks on it, wherever it ends. */
        Path ask(BlockPos goal) {
            return LandPathGameTests.findPath(this.helper, this.animal, goal);
        }

        Path walkTo(BlockPos goal) {
            Path path = this.ask(goal);
            this.helper.assertTrue(path.canReach(), this.name() + " finds no way to " + goal);
            return path;
        }

        /** As {@link #walkTo}, at its run. */
        void runTo(BlockPos goal) {
            this.walkTo(goal);
            WalkScenes.letSprintAfterPrey(this.helper, this.animal, goal);
            this.animal.getNavigation().setSpeedModifier(this.animal.runModifier());
        }

        void end() {
            this.animal.discard();
        }

        Vec3 relative() {
            return LandPathGameTests.relative(this.helper, this.animal);
        }

        /** How far to the east its body reaches. */
        double nose() {
            return this.relative().x + this.animal.getBbWidth() / 2;
        }

        /** The way that it needs to come to rest when it brakes in the next tick, in blocks. */
        double restBlocks() {
            return PathWalkGameTests.restBlocks(this.animal);
        }

        /** How far to the east its body glides when nothing pushes it any more. */
        double glideEnd() {
            // Friction leaves 1.2 times the last move.
            return this.nose() + 1.21 * this.animal.ownMoveControl().pose().speed();
        }

        /** The first column that its glide does not touch, with a little to spare. */
        int fireBehindGlide() {
            return Mth.ceil(this.glideEnd() + 0.02);
        }

        void assertRuns() {
            double speed = this.animal.ownMoveControl().pose().speed();
            this.helper.assertTrue(
                    speed > 2 * this.animal.walkBlocksPerTick(),
                    "it does not run, but goes " + speed);
        }

        /** Returns the place to which the move control walked in this tick. */
        Vec3 wanted() {
            MoveControl<?> control = this.animal.getMoveControl();
            return this.helper.relativeVec(
                    new Vec3(control.getWantedX(), control.getWantedY(), control.getWantedZ()));
        }

        /**
         * While its trunk is in the double gate it goes straight through the middle; its path leads
         * half a block beside that.
         */
        void assertOnLineInGate() {
            Vec3 place = this.relative();
            if (Math.abs(place.x - (WALL_X + 0.5)) < 0.5 + Trunk.reach(this.animal)) {
                GrowthGameTests.assertNear(
                        this.helper, place.z, DOUBLE_GATE_Z, 0.25, "its line in the gate");
                double turn = Mth.degreesDifference(EAST, this.animal.getYRot());
                GrowthGameTests.assertNear(this.helper, turn, 0, 3, "its turn in the gate");
            }
        }

        private void tick() {
            if (!this.animal.isAlive()) {
                return;
            }
            if (this.verdict != null) {
                this.verdict.tick(this.animal);
            }
            Vec3 place = this.relative();
            this.helper.assertFalse(
                    this.touchesNothing && this.animal.horizontalCollision,
                    this.name() + " runs against a block at " + place);
            this.highestStep = Math.max(this.highestStep, place.y - this.lastPlace.y);
            if (this.animal.onGround()) {
                this.heights.add(Math.round(place.y * 1000) / 1000.0);
            }
            if (Math.abs(place.x - (WALL_X + 0.5)) < 0.5) {
                this.crossings.add(place);
                this.crossingYaws.add(this.animal.getYRot());
            }
            this.countStall(place);
            this.check.run();
            this.lastPlace = place;
        }

        private void countStall(Vec3 place) {
            if (this.mayStand
                    || this.animal.getNavigation().isDone()
                    || place.subtract(this.stallPlace).horizontalDistance() >= STALL_BLOCKS) {
                this.stallPlace = place;
                this.stallTicks = 0;
                return;
            }
            this.stallTicks++;
            int most = WAY_BACK_TICKS.getOrDefault(this.animal.getType(), STALL_TICKS);
            this.helper.assertTrue(
                    this.stallTicks <= most, this.name() + " stalls on its path at " + place);
        }

        /** Whether its walk is over, behind a column. */
        void assertArrived(double x) {
            Vec3 place = this.relative();
            this.helper.assertTrue(
                    this.animal.getNavigation().isDone() && place.x > x,
                    this.name() + " is still on its way at " + place);
        }

        /** Whether it went through the wall on a line, and with its face to the east. */
        void assertCrossedAt(double z, float degrees) {
            this.helper.assertFalse(this.crossings.isEmpty(), "no tick in the gate");
            for (int i = 0; i < this.crossings.size(); i++) {
                GrowthGameTests.assertNear(
                        this.helper, this.crossings.get(i).z, z, 0.1, "z in the gate");
                float yaw = this.crossingYaws.get(i);
                this.helper.assertTrue(
                        Mth.degreesDifferenceAbs(yaw, EAST) <= degrees,
                        "its yaw in the gate is " + yaw);
            }
        }

        private String name() {
            return this.animal.getType().toShortString();
        }
    }
}
