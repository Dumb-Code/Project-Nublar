package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests that a path fits the body, proved by the walk (F2.2). One adult of each species after
 * the other goes through a wood, a corridor, a doorway and up a path of slabs. In each tick {@link
 * WalkVerdict} compares its body with the blocks that the test has set, so no answer comes from the
 * search that is judged. Where the body does not fit, the search has no path and the animal stays
 * out. Run a test with {@code /test run projectnublar:<name>}, where the name is the method name in
 * lower case.
 *
 * <p>The animals have no behaviours: each goes only where the test sends it. The arena is 24 x 24
 * blocks with walls 4 high, under the open sky, because a Brachiosaurus is higher than vanilla's
 * barrier roof. The scene of a roof that comes over a path has the track, 64 blocks long.
 */
public final class FitWalkGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The rows and the columns of blocks between the walls of the arena. */
    private static final int FIRST = 1;

    private static final int LAST = 22;

    /** The highest row of the arena; no animal steps or jumps over a wall up to it. */
    private static final int TOP_Y = FLOOR_Y + 3;

    /** The column of a wall across the arena. */
    private static final int WALL_X = LandPathGameTests.BANK_X;

    /** The leaves of a tree fall when their log is gone; these stay. */
    private static final BlockState LEAVES =
            Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    private static final BlockState BRANCH =
            Blocks.OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);

    /** Half the width of a chain in the middle of its block: 3 of 16 pixels in all. */
    private static final double HALF_CHAIN = 1.5 / 16;

    private static final BlockPos GOAL = new BlockPos(19, FLOOR_Y, 12);

    /** A path ends up to a block before its goal, and a body stands in the middle of a block. */
    private static final double ARRIVAL_BLOCKS = 1.5;

    /** The path of the Brachiosaurus may end beside its goal: it rests 2.06 blocks from it. */
    private static final double WIDEST_GOAL_BLOCKS = 2.1;

    /** The path of a wide body may end so far from the goal. */
    private static final double MOST_BLOCKS_TO_GOAL = 2;

    /** A walk may take half as long again as the straight way at the walk of the species ... */
    private static final double SPARE_FACTOR = 1.5;

    /**
     * ... and so many ticks more, for the start, the stop and one way back: before a narrow place a
     * body that comes in askew walks backward once and comes in again.
     */
    private static final int SPARE_TICKS = 60;

    private static final int TICKS_PER_SECOND = 20;

    private static final double TOLERANCE = 1.0E-3;

    /** So near to a place of its path the middle of a body has come to it (a guess). */
    private static final double PLACE_BLOCKS = 0.5;

    /** An animal may come no nearer to the next place of its path for so many ticks. */
    private static final int STALL_TICKS = 20;

    /** An animal that stays out comes so near to the wall with its front. */
    private static final double NEAR_BLOCKS = 2;

    /** The way along the track on which an animal meets a roof, 2 blocks deep from a column on. */
    private static final Vec3 ROOF_START = new Vec3(4.5, FLOOR_Y, 12.5);

    private static final int ROOF_X = 20;

    /** The rows of blocks of that roof. */
    private static final int ROOF_THICKNESS = 3;

    private static final BlockPos BEHIND_ROOF = new BlockPos(29, FLOOR_Y, 12);

    private static final float EAST = -90;

    private FitWalkGameTests() {
        throw new AssertionError("No FitWalkGameTests instances");
    }

    /**
     * An adult of one species.
     *
     * @param size its size against an adult of the base height
     * @param width the width of the box that meets blocks, in blocks
     * @param height the height of that box, in blocks
     * @param headRoom the whole blocks that must be free over its feet, by the design's table
     * @param walkSpeed its walk, in blocks per second
     */
    record Adult(
            EntityType<? extends Dinosaur> type,
            double size,
            double width,
            double height,
            int headRoom,
            double walkSpeed) {
        /** An adult for a scene with nothing over it. */
        Adult(
                EntityType<? extends Dinosaur> type,
                double size,
                double width,
                double height,
                double walkSpeed) {
            this(type, size, width, height, 0, walkSpeed);
        }

        /** Whether the species has a low pose. */
        boolean ducks() {
            return this.type == EntityInit.TYRANNOSAURUS_REX.get();
        }
    }

    static List<Adult> adults() {
        return List.of(
                new Adult(EntityInit.VELOCIRAPTOR.get(), 1, 0.67, 1.53, 2, 2.2),
                new Adult(EntityInit.GALLIMIMUS.get(), 1, 0.8, 2.39, 4, 2.8),
                new Adult(EntityInit.DILOPHOSAURUS.get(), 1, 0.94, 2.43, 3, 2.3),
                new Adult(EntityInit.TRICERATOPS.get(), 1, 1.45, 2.81, 4, 1.4),
                new Adult(EntityInit.PARASAUROLOPHUS.get(), 1, 1.63, 3.77, 4, 1.8),
                new Adult(EntityInit.TYRANNOSAURUS_REX.get(), 1, 1.56, 3.81, 4, 2.2),
                brachiosaurus());
    }

    private static Adult brachiosaurus() {
        return new Adult(EntityInit.BRACHIOSAURUS.get(), 1, 2.37, 5.96, 13, 1.3);
    }

    // The scenes.

    /**
     * Trunks with 3 free blocks between them, under one roof of leaves 3 blocks over the ground.
     * Leaves stop no dinosaur, so each species goes through, also with its head or its back in the
     * leaves. A trunk stands right before the start.
     */
    public static void eachSpeciesWalksThroughAWoodUnderItsCanopy(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        for (int x = 10; x <= 16; x += 3) {
            for (int z = 2; z <= LAST; z += 4) {
                scene.fill(x, FLOOR_Y, z, x, TOP_Y, z, Blocks.OAK_LOG.defaultBlockState());
            }
        }
        scene.fillLeaves(8, 18);
        for (Adult adult : adults()) {
            // From row 10.5 the Brachiosaurus has a way only with a curve while it goes backward.
            boolean isLong = adult.type == EntityInit.BRACHIOSAURUS.get();
            Vec3 start = isLong ? new Vec3(3.5, FLOOR_Y, 11.5) : new Vec3(4.5, FLOOR_Y, 10.5);
            scene.walk(adult, start, GOAL);
        }
        scene.end();
    }

    /**
     * In the leaves lies a branch across the whole wood, 3 blocks over the ground. The Velociraptor
     * needs 2 free blocks and the Dilophosaurus 3, so they walk under it. The others hold their
     * heads higher in a gait: they need 4 blocks, the Brachiosaurus 13. They find no way and stay
     * before it, also the Gallimimus and the Triceratops, whose bodies are lower than the branch.
     * The Tyrannosaurus ducks under it ({@link DuckGameTests}), so it is not in this scene.
     */
    public static void aBranchThreeBlocksHighLetsOnlyTheVelociraptorAndTheDilophosaurusThrough(
            GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.fillLeaves(8, 18);
        scene.fill(WALL_X, TOP_Y, FIRST, WALL_X, TOP_Y, LAST, BRANCH);
        Vec3 start = new Vec3(4.5, FLOOR_Y, 10.5);
        for (Adult adult : adults()) {
            if (adult.headRoom <= 3) {
                scene.walk(adult, start, GOAL);
            } else if (!adult.ducks()) {
                scene.stayOut(adult, start, GOAL, WALL_X);
            }
        }
        scene.end();
    }

    /**
     * The corridor is 6 long, and the animals come to it at a slant.
     *
     * <p>The Tyrannosaurus starts one row nearer to its middle than the others. From row 9.5 it
     * shifts by 3.3 blocks, which takes 7.4 on its circle. From as far back as the arena lets it,
     * it has 6.1 until its trunk is at the corridor. From row 10.5 the shift takes 6.3, and it ends
     * its turn in the entrance.
     *
     * <p>The trunk of the Parasaurolophus leaves 0.1 blocks on each side, so it has to be in line
     * before it comes in. From 5.5 blocks before the corridor, as the others start, no curve does
     * that. It gets 12.5 blocks.
     */
    public static void
            eachSpeciesUpToTwoWideWalksThroughACorridorTwoWideAndTheBrachiosaurusStaysOut(
                    GameTestHelper helper) {
        int firstX = 10;
        int fartherX = 7;
        Scene scene = new Scene(helper);
        fillCorridor(scene, firstX);
        Vec3 start = new Vec3(4.5, FLOOR_Y, 9.5);
        for (Adult adult : adults()) {
            if (adult.type == EntityInit.PARASAUROLOPHUS.get()) {
                scene.change(() -> fillCorridor(scene, firstX + fartherX));
                scene.walk(adult, start, GOAL.east(fartherX));
                scene.change(() -> fillCorridor(scene, firstX));
            } else if (adult.type == EntityInit.TYRANNOSAURUS_REX.get()) {
                scene.walk(adult, start.add(0, 0, 1), GOAL);
            } else if (adult.width < 2) {
                scene.walk(adult, start, GOAL);
            } else {
                scene.stayOut(adult, start, GOAL, firstX);
            }
        }
        scene.end();
    }

    /** Sets a corridor 2 wide and 6 long between two walls. */
    private static void fillCorridor(Scene scene, int firstX) {
        int lastX = firstX + 5;
        BlockState stone = Blocks.STONE.defaultBlockState();
        scene.fill(firstX, FLOOR_Y, FIRST, lastX, TOP_Y, 11, stone);
        scene.fill(firstX, FLOOR_Y, 14, lastX, TOP_Y, LAST, stone);
    }

    /**
     * The doorway of the Brachiosaurus. The animals come to it at a slant, and each gets its path
     * from its first search.
     *
     * <p>The Brachiosaurus starts one row nearer to its middle than the others. From row 8.5 it
     * shifts by 3.8 blocks, which takes 8.8 on its circle. From as far back as the arena lets it,
     * it has 6.7 until its trunk is at the wall. From row 9.5 the shift takes 7.7, and it ends its
     * turn in the doorway.
     */
    public static void eachSpeciesWalksThroughADoorwayThreeWideAndThirteenHigh(
            GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.fillDoorwayWall(13);
        Vec3 start = new Vec3(4.5, FLOOR_Y, 8.5);
        for (Adult adult : adults()) {
            boolean isWide = adult.type == EntityInit.BRACHIOSAURUS.get();
            scene.walk(adult, isWide ? start.add(0, 0, 1) : start, GOAL);
        }
        scene.end();
    }

    /**
     * Its body of 5.96 blocks would fit into that doorway, and its neck would be in the wall.
     *
     * <p>Its path ends before the middle of the doorway, 6 blocks ahead. From row 8.5 that is a
     * shift of 5 blocks, which takes 9.7 on its circle. From row 11.5 the shift takes 4.8.
     */
    public static void theBrachiosaurusFindsNoPathThroughADoorwaySixHigh(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        scene.fillDoorwayWall(6);
        scene.stayOut(brachiosaurus(), new Vec3(4.5, FLOOR_Y, 11.5), GOAL, WALL_X);
        scene.end();
    }

    /**
     * A roof comes to lie over the path of a walking animal, one block lower than it needs. First
     * it goes across the whole arena: the animal stops before it, and there is no other way. Then
     * it leaves 9 blocks free on one side: the animal goes round it. It never comes under the roof.
     * The Tyrannosaurus would duck under the first roof, so it has only the second one.
     */
    public static void aRoofPutOverThePathStopsItAndItFindsAnotherWayOrRefuses(
            GameTestHelper helper) {
        Scene scene = new Scene(helper);
        for (Adult adult : adults()) {
            if (!adult.ducks()) {
                scene.meetRoof(adult, FIRST);
            }
            scene.meetRoof(adult, FIRST + 9);
        }
        scene.end();
    }

    /**
     * A roof comes to lie over a standing animal, lower than it needs to walk and higher than its
     * movement box. It still finds its way, and gets out.
     */
    public static void anAnimalUnderALowRoofThatSomebodyPutOverItWalksOut(GameTestHelper helper) {
        Scene scene = new Scene(helper);
        Vec3 start = new Vec3(4.5, FLOOR_Y, 12.5);
        for (Adult adult : adults()) {
            int free = (int) Math.ceil(adult.height);
            if (free < adult.headRoom) {
                BlockPos from = new BlockPos(1, FLOOR_Y + free, 8);
                scene.walkOut(adult, start, GOAL, from, from.offset(8, 0, 8));
            }
        }
        scene.end();
    }

    /**
     * Slabs and blocks in turn, each half a block higher and two blocks long, between two walls. At
     * their end the ground lies 3 blocks higher.
     */
    public static void eachSpeciesWalksUpAPathOfSlabs(GameTestHelper helper) {
        int firstX = 8;
        int firstZ = 9;
        int lastZ = 16;
        Scene scene = new Scene(helper);
        for (int x = firstX; x <= LAST; x++) {
            int halves = Math.min((x - firstX) / 2 + 1, 6);
            if (halves > 1) {
                BlockState stone = Blocks.STONE.defaultBlockState();
                scene.fill(x, FLOOR_Y, firstZ, x, FLOOR_Y + halves / 2 - 1, lastZ, stone);
            }
            if (halves % 2 == 1) {
                scene.fillSlabs(x, FLOOR_Y + halves / 2, firstZ, lastZ);
            }
        }
        BlockState wall = Blocks.STONE.defaultBlockState();
        scene.fill(FIRST, FLOOR_Y, firstZ - 1, LAST, FLOOR_Y + 5, firstZ - 1, wall);
        scene.fill(FIRST, FLOOR_Y, lastZ + 1, LAST, FLOOR_Y + 5, lastZ + 1, wall);
        scene.walkEach(adults(), new Vec3(4.5, FLOOR_Y, 12.5), GOAL.above(3));
        scene.end();
    }

    /**
     * A wall with one gap. First the gap is narrower than the animal: it finds no path, goes as far
     * as it can and stays before the wall. Then the gap is one block wider than that, or free of
     * its chain, and the same animal walks through it.
     *
     * <p>Three species are narrower than a block. For them a chain hangs in a gap of one block,
     * with 0.41 blocks free on each side of it.
     */
    public static void noSpeciesEntersAGapNarrowerThanItsBodyAndEachWalksThroughAWiderOne(
            GameTestHelper helper) {
        Scene scene = new Scene(helper);
        BlockState stone = Blocks.STONE.defaultBlockState();
        Vec3 start = new Vec3(4.5, FLOOR_Y, 12.5);
        for (Adult adult : adults()) {
            int wide = (int) Math.ceil(adult.width);
            int narrow = Math.max(1, wide - 1);
            scene.change(() -> {
                scene.fill(WALL_X, FLOOR_Y, FIRST, WALL_X, TOP_Y, 11, stone);
                scene.fill(WALL_X, FLOOR_Y, 12 + narrow, WALL_X, TOP_Y, LAST, stone);
                if (wide == 1) {
                    scene.hangChain(WALL_X, 12);
                }
            });
            scene.stayOut(adult, start, GOAL, WALL_X);
            scene.change(() -> {
                scene.fill(WALL_X, FLOOR_Y, FIRST, WALL_X, TOP_Y, 11, stone);
                scene.fill(WALL_X, FLOOR_Y, 12 + wide, WALL_X, TOP_Y, LAST, stone);
            });
            scene.walk(adult, start, GOAL);
        }
        scene.end();
    }

    /** The blocks of a test, and its walks, one after the other. No chunk may load in it. */
    static final class Scene {
        private final GameTestHelper helper;
        private final GameTestSequence sequence;
        private final List<AABB> solids = new ArrayList<>();

        /** All blocks that the test has set. Vanilla clears only the lowest rows after a test. */
        private final List<BlockPos> placed = new ArrayList<>();

        /** The walk that goes on now. */
        private @Nullable Walk walk;

        Scene(GameTestHelper helper) {
            WalkScenes.removeLeftoverDinosaurs(helper);
            this.helper = helper;
            this.sequence = helper.startSequence();
            helper.runBeforeTestEnd(this::clear);
            ChunkLoadWatch.guard(helper);
            helper.onEachTick(() -> {
                if (this.walk != null) {
                    this.walk.tick();
                }
            });
        }

        /** Sets full blocks from one corner to the other. */
        void fill(int fromX, int fromY, int fromZ, int toX, int toY, int toZ, BlockState state) {
            BlockPos from = new BlockPos(fromX, fromY, fromZ);
            BlockPos to = new BlockPos(toX, toY, toZ);
            this.place(from, to, state);
            this.solids.add(AABB.encapsulatingFullBlocks(from, to));
        }

        /** Sets a wall across the arena with a doorway in it, 3 blocks wide. */
        void fillDoorwayWall(int free) {
            int top = FLOOR_Y + free;
            BlockState stone = Blocks.STONE.defaultBlockState();
            this.fill(WALL_X, FLOOR_Y, FIRST, WALL_X, top, 10, stone);
            this.fill(WALL_X, FLOOR_Y, 14, WALL_X, top, LAST, stone);
            this.fill(WALL_X, top, 11, WALL_X, top, 13, stone);
        }

        /** Sets a line of bottom slabs. */
        void fillSlabs(int x, int y, int fromZ, int toZ) {
            this.place(
                    new BlockPos(x, y, fromZ),
                    new BlockPos(x, y, toZ),
                    Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
            this.solids.add(new AABB(x, y, fromZ, x + 1, y + 0.5, toZ + 1));
        }

        /** Sets a line of stairs that lead up to higher x or to lower x. */
        void fillStairs(int x, int fromZ, int toZ, Direction up) {
            this.place(
                    new BlockPos(x, FLOOR_Y, fromZ),
                    new BlockPos(x, FLOOR_Y, toZ),
                    Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up));
            this.solids.add(new AABB(x, FLOOR_Y, fromZ, x + 1, FLOOR_Y + 0.5, toZ + 1));
            double high = up == Direction.EAST ? x + 0.5 : x;
            this.solids.add(new AABB(high, FLOOR_Y, fromZ, high + 0.5, FLOOR_Y + 1, toZ + 1));
        }

        /** Hangs a chain from the top of a wall to the ground. */
        void hangChain(int x, int z) {
            this.place(
                    new BlockPos(x, FLOOR_Y, z),
                    new BlockPos(x, TOP_Y, z),
                    Blocks.IRON_CHAIN.defaultBlockState());
            this.solids.add(
                    new AABB(
                            x + 0.5 - HALF_CHAIN,
                            FLOOR_Y,
                            z + 0.5 - HALF_CHAIN,
                            x + 0.5 + HALF_CHAIN,
                            TOP_Y + 1,
                            z + 0.5 + HALF_CHAIN));
        }

        /** Sets a roof of leaves in the highest row, round the logs that are there. */
        void fillLeaves(int fromX, int toX) {
            for (BlockPos pos : BlockPos.betweenClosed(fromX, TOP_Y, FIRST, toX, TOP_Y, LAST)) {
                if (this.helper.getBlockState(pos).isAir()) {
                    this.place(pos, pos, LEAVES);
                }
            }
        }

        private void place(BlockPos from, BlockPos to, BlockState state) {
            for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
                this.helper.setBlock(pos, state);
                this.placed.add(pos.immutable());
            }
        }

        private void clear() {
            this.placed.forEach(pos -> this.helper.setBlock(pos, Blocks.AIR));
            this.placed.clear();
            this.solids.clear();
        }

        /** Takes all blocks away, and sets others, between two walks. */
        void change(Runnable blocks) {
            this.sequence.thenExecute(() -> {
                this.clear();
                blocks.run();
            });
        }

        void walkEach(List<Adult> adults, Vec3 start, BlockPos goal) {
            adults.forEach(adult -> this.walk(adult, start, goal));
        }

        /** The animal finds a way to the goal and gets there in its time. */
        void walk(Adult adult, Vec3 start, BlockPos goal) {
            this.walk(adult, start, goal, false);
        }

        /** As {@link #walk}, and on its way the body comes to each place of its path. */
        void walkEachPlace(Adult adult, Vec3 start, BlockPos goal) {
            this.walk(adult, start, goal, true);
        }

        private void walk(Adult adult, Vec3 start, BlockPos goal, boolean isEachPlaceWatched) {
            this.spawn(adult, start);
            this.sequence
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> {
                                Path path = this.walk.ask(goal);
                                this.helper.assertTrue(
                                        path.canReach(), this.walk.name() + " finds no way");
                                this.walk.startClock(path, goal);
                                if (isEachPlaceWatched) {
                                    this.walk.watchPlaces(path);
                                }
                            })
                    .thenWaitUntil(() -> this.walk.assertArrived())
                    .thenExecute(this::discard);
        }

        /**
         * The animal finds no way to the goal. It goes as far as it can, and never past the column.
         */
        void stayOut(Adult adult, Vec3 start, BlockPos goal, int column) {
            this.spawn(adult, start);
            this.sequence
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> {
                                Path path = this.walk.ask(goal);
                                this.helper.assertFalse(
                                        path.canReach(), this.walk.name() + " finds a way");
                                this.walk.keepBefore(column);
                            })
                    .thenExecuteAfter(
                            LandPathGameTests.NO_WAY_TICKS,
                            () -> {
                                this.walk.assertCameNear(column);
                                this.discard();
                            });
        }

        /** A roof comes over the standing animal. It then finds a way and gets there. */
        void walkOut(Adult adult, Vec3 start, BlockPos goal, BlockPos from, BlockPos to) {
            this.spawnBefore(adult, start, from, to);
            this.sequence
                    .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> this.fillStone(from, to))
                    .thenExecuteAfter(
                            1,
                            () -> {
                                Path path = this.walk.ask(goal);
                                this.helper.assertTrue(
                                        path.canReach(), this.walk.name() + " finds no way out");
                                this.walk.startClock(path, goal);
                            })
                    .thenWaitUntil(() -> this.walk.assertArrived())
                    .thenExecute(this::discard)
                    .thenExecute(this::clear);
        }

        /**
         * The animal walks along the track when a roof comes over its path, from a row to the last
         * one. With no other way it stops, and a new search finds none. Else it goes on to its
         * goal.
         */
        void meetRoof(Adult adult, int firstRow) {
            int y = FLOOR_Y + adult.headRoom - 1;
            BlockPos from = new BlockPos(ROOF_X, y, firstRow);
            // So thick that no animal can jump onto it.
            BlockPos to = new BlockPos(ROOF_X + 1, y + ROOF_THICKNESS - 1, LAST);
            this.spawnBefore(adult, ROOF_START, from, to);
            this.sequence
                    .thenExecuteAfter(
                            LandPathGameTests.STAND_TICKS,
                            () -> {
                                this.walk.end = Vec3.atBottomCenterOf(BEHIND_ROOF);
                                this.walk.goal = this.walk.end;
                                this.helper.assertTrue(
                                        this.walk.ask(BEHIND_ROOF).canReach(),
                                        this.walk.name() + " finds no way with no roof");
                            })
                    .thenWaitUntil(() -> this.walk.assertIsPast(ROOF_START.x + 2))
                    .thenExecute(() -> {
                        this.fillStone(from, to);
                        this.walk.keepOut(AABB.encapsulatingFullBlocks(from, to));
                    });
            if (firstRow == FIRST) {
                this.sequence
                        .thenWaitUntil(() -> this.walk.assertStands())
                        .thenExecute(() ->
                                this.helper.assertFalse(
                                        this.walk.ask(BEHIND_ROOF).canReach(),
                                        this.walk.name() + " finds a way under the roof"));
            } else {
                this.sequence.thenWaitUntil(() -> this.walk.assertArrived());
            }
            this.sequence.thenExecute(this::discard).thenExecute(this::clear);
        }

        private void fillStone(BlockPos from, BlockPos to) {
            this.place(from, to, Blocks.STONE.defaultBlockState());
        }

        /** Makes an animal that is judged by blocks that come later. */
        private void spawnBefore(Adult adult, Vec3 start, BlockPos from, BlockPos to) {
            List<AABB> later = List.of(AABB.encapsulatingFullBlocks(from, to));
            this.sequence.thenExecute(() -> this.walk = new Walk(this.helper, adult, start, later));
        }

        private void spawn(Adult adult, Vec3 start) {
            this.sequence.thenExecute(
                    () -> this.walk = new Walk(this.helper, adult, start, this.solids));
        }

        private void discard() {
            this.walk.animal.discard();
            this.walk = null;
        }

        void end() {
            this.sequence.thenExecute(this::clear).thenSucceed();
        }
    }

    /** One animal on its way, judged in each tick. */
    private static final class Walk {
        private final GameTestHelper helper;
        private final Adult adult;
        private final Dinosaur animal;
        private final WalkVerdict verdict;

        /** The ticks that are left for the way to the goal; it runs from {@link #startClock} on. */
        private int ticksLeft = Integer.MAX_VALUE;

        /** The place that it goes to. */
        private Vec3 end = Vec3.ZERO;

        /** The middle of its goal. */
        private Vec3 goal = Vec3.ZERO;

        /** The front of the body may not come farther than this, in x. */
        private double farthestFront = Double.POSITIVE_INFINITY;

        /** How far the front of the body has come, in x. */
        private double front = Double.NEGATIVE_INFINITY;

        /** The blocks under which the body may not come; null for none. */
        private @Nullable AABB roof;

        /** Where the animal was in the last tick, and the ticks since it moved. */
        private Vec3 lastPlace = Vec3.ZERO;

        private int standTicks;

        /** The places that the body has to come to, one after the other. */
        private final List<Vec3> places = new ArrayList<>();

        /** The place that it comes to next, its smallest distance yet, and the ticks since then. */
        private int nextPlace;

        private double nearest = Double.POSITIVE_INFINITY;
        private int stallTicks;

        Walk(GameTestHelper helper, Adult adult, Vec3 start, List<AABB> solids) {
            this.helper = helper;
            this.adult = adult;
            this.animal =
                    GrowthGameTests.place(
                            helper,
                            GrowthGameTests.create(helper, adult.type),
                            LandPathGameTests.START,
                            GrowthGameTests.withSizeRoll(adult.type, adult.size),
                            1);
            this.animal.setNoAi(false);
            this.animal.removeFreeWill();
            float width = this.animal.getBbWidth();
            helper.assertTrue(
                    width == (float) adult.width, this.name() + " is " + width + " blocks wide");
            Vec3 place = helper.absoluteVec(start);
            this.animal.snapTo(place.x, place.y, place.z, EAST, 0);
            this.animal.setYBodyRot(EAST);
            this.animal.setYHeadRot(EAST);
            this.verdict = WalkVerdict.of(helper, solids);
        }

        Path ask(BlockPos goal) {
            return LandPathGameTests.findPath(this.helper, this.animal, goal);
        }

        /** It goes to the end of its path. That of a wide body may end beside the goal. */
        void startClock(Path path, BlockPos goal) {
            this.end = this.middleAt(path, path.getNodeCount() - 1);
            this.goal = Vec3.atBottomCenterOf(goal);
            double left = Vec3.atBottomCenterOf(goal).subtract(this.end).horizontalDistance();
            this.helper.assertTrue(
                    left <= MOST_BLOCKS_TO_GOAL,
                    this.name() + " gets a path that ends " + left + " blocks from its goal");
            double way = this.end.subtract(this.place()).horizontalDistance();
            double ticks = way * TICKS_PER_SECOND / this.adult.walkSpeed;
            this.ticksLeft = (int) (ticks * SPARE_FACTOR) + SPARE_TICKS;
        }

        void watchPlaces(Path path) {
            for (int i = 0; i < path.getNodeCount(); i++) {
                this.places.add(this.middleAt(path, i));
            }
            this.stallTicks = 0;
        }

        /**
         * The middle of the body at a place is the middle of the whole blocks that it needs there.
         * The test reckons that itself.
         */
        private Vec3 middleAt(Path path, int place) {
            double half = Math.ceil(this.adult.width) / 2;
            // Not relativePos: in a test that is not turned it turns the place round.
            Vec3 node = Vec3.atLowerCornerOf(path.getNode(place).asBlockPos());
            return this.helper.relativeVec(node).add(half, 0, half);
        }

        private void checkPlaces() {
            Vec3 now = this.place();
            this.stallTicks++;
            while (this.nextPlace < this.places.size()) {
                double left = this.places.get(this.nextPlace).subtract(now).horizontalDistance();
                if (left >= PLACE_BLOCKS) {
                    if (left < this.nearest - TOLERANCE) {
                        this.nearest = left;
                        this.stallTicks = 0;
                    }
                    break;
                }
                this.nextPlace++;
                this.nearest = Double.POSITIVE_INFINITY;
                this.stallTicks = 0;
            }
            this.helper.assertTrue(
                    this.nextPlace == this.places.size() || this.stallTicks <= STALL_TICKS,
                    this.name() + " at " + now + " comes no nearer to place " + this.nextPlace);
        }

        void keepBefore(int column) {
            this.farthestFront = column + TOLERANCE;
        }

        void keepOut(AABB roof) {
            this.roof = roof;
        }

        private boolean isUnderRoof(Vec3 place) {
            double half = this.adult.width / 2 - TOLERANCE;
            return this.roof != null
                    && place.x + half > this.roof.minX
                    && place.x - half < this.roof.maxX
                    && place.z + half > this.roof.minZ
                    && place.z - half < this.roof.maxZ;
        }

        void assertIsPast(double x) {
            Vec3 place = this.place();
            this.helper.assertTrue(place.x > x, this.name() + " is only at " + place);
        }

        void assertStands() {
            this.helper.assertTrue(this.standTicks >= STALL_TICKS, this.name() + " still walks");
        }

        void tick() {
            this.verdict.check(this.animal);
            this.helper.assertTrue(
                    this.verdict.backwardStarts(this.animal) <= 1,
                    this.name() + " goes backward a second time, at " + this.place());
            this.checkPlaces();
            Vec3 place = this.place();
            this.standTicks =
                    place.distanceTo(this.lastPlace) < TOLERANCE ? this.standTicks + 1 : 0;
            this.lastPlace = place;
            this.helper.assertFalse(
                    this.isUnderRoof(place), this.name() + " came under the roof, to " + place);
            this.front = Math.max(this.front, place.x + this.adult.width / 2);
            this.helper.assertTrue(
                    this.front <= this.farthestFront,
                    this.name() + " went in where it does not fit, to " + place);
            this.helper.assertTrue(
                    this.ticksLeft-- > 0, this.name() + " came only to " + place + " in its time");
        }

        /** An animal that never tried to get in shows nothing. */
        void assertCameNear(int column) {
            this.helper.assertTrue(
                    this.front >= column - NEAR_BLOCKS,
                    this.name() + " stayed " + (column - this.front) + " blocks before the wall");
        }

        void assertArrived() {
            Vec3 place = this.place();
            Vec3 left = place.subtract(this.end);
            double toGoal = place.subtract(this.goal).horizontalDistance();
            boolean isWidest = this.adult.type == EntityInit.BRACHIOSAURUS.get();
            this.helper.assertTrue(
                    left.horizontalDistance() < ARRIVAL_BLOCKS
                            && toGoal < (isWidest ? WIDEST_GOAL_BLOCKS : ARRIVAL_BLOCKS)
                            && Math.abs(left.y) < TOLERANCE,
                    this.name() + " is on its way");
            this.helper.assertTrue(
                    this.nextPlace == this.places.size(),
                    this.name() + " has not come to place " + this.nextPlace);
        }

        private Vec3 place() {
            return LandPathGameTests.relative(this.helper, this.animal);
        }

        String name() {
            return this.adult.type.toShortString();
        }
    }
}
