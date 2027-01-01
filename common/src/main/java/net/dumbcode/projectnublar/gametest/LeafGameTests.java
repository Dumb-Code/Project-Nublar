package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.dumbcode.projectnublar.api.dinosaur.LeafRule;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.BlockFilter;
import net.dumbcode.projectnublar.entity.dinosaur.BlockReads;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LeafShapes;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.EatFromMeatFeeder;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the leaf rule (F2.2): dinosaurs walk through leaves and see through them, but less
 * far, and no other animal is touched by the rule. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>Each route is walked: a test looks at where the animal is. In all tests but the hunts and the
 * meal the animals have no behaviours, so only the walk that the test asks for moves them. A line
 * of leaves goes from one side of the arena to the other, so there is no way round it.
 *
 * <p>The arena is 24 x 24 blocks with walls 4 high. Each test of a walk, a path or a look has an
 * environment of its own, because it watches that no chunk loads; the switch and the count of
 * {@link LeafShapes} need that too.
 */
public final class LeafGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;

    /** The highest row that vanilla clears after a test. */
    private static final int TOP_Y = FLOOR_Y + 3;

    private static final int MIDDLE = LandPathGameTests.MIDDLE_ROW;

    /** The last row of blocks before the side wall of the arena. */
    private static final int LAST_ROW = 22;

    /** The column of a wall of leaves. */
    private static final int LINE_X = LandPathGameTests.BANK_X;

    private static final BlockPos START = LandPathGameTests.START;
    private static final BlockPos BEHIND = new BlockPos(LINE_X + 6, FLOOR_Y, MIDDLE);
    private static final BlockPos FAR_BEHIND = new BlockPos(20, FLOOR_Y, MIDDLE);

    /** The leaves of a tree fall when their log is gone; these stay. */
    private static final BlockState LEAVES =
            Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);

    /** The first and the last column of 10 blocks of low leaves. */
    private static final int LOW_FIRST = 8;

    private static final int LOW_LAST = 17;

    /** How long an animal goes straight at a wall of leaves: more than it needs to get there. */
    private static final int PUSH_TICKS = 120;

    private static final double TOLERANCE = 1.0E-3;

    private static final float EAST_YAW = -90F;

    /** Hungry (below 75 % of its bar), and far from starving. */
    private static final float HUNGRY_SHARE = 0.5F;

    // The cow behind a fence corner, and the zombie before a door.

    private static final BlockPos COW_START = new BlockPos(8, FLOOR_Y, 3);
    private static final BlockPos COW_GOAL = new BlockPos(12, FLOOR_Y, 3);
    private static final BlockPos ZOMBIE_START = new BlockPos(8, FLOOR_Y, 16);
    private static final BlockPos DOOR = new BlockPos(14, FLOOR_Y, 16);

    /**
     * The goal of the zombie. The door itself is none: vanilla moves a goal out of a solid block,
     * so a goal in a closed door comes to lie on top of it.
     */
    private static final BlockPos BEFORE_DOOR = DOOR.west();

    /** A path ends up to a block before its goal, and the body stands in the middle of a block. */
    private static final double ARRIVAL_BLOCKS = 1.5;

    // The looks at the edge of the loaded land.

    /** So far over the arena nothing stops a look, in blocks. */
    private static final int SKY_BLOCKS = 50;

    /** So far south of the arena no test was yet, and a chunk watch still hears of a load. */
    private static final int CHUNKS_FROM_ARENA = 16;

    /** From one loaded chunk to the other, along each axis. */
    private static final int CHUNKS_APART = 3;

    /** Vanilla keeps so many more chunks loaded round a chunk that ticks. */
    private static final int LOADED_BESIDE = 2;

    private LeafGameTests() {
        throw new AssertionError("No LeafGameTests instances");
    }

    // Walks through leaves.

    /** The wall is 4 blocks high, more than a Gallimimus jumps. */
    public static void aGallimimusWalksThroughALeafWallAndFindsAPathThroughIt(
            GameTestHelper helper) {
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), START);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> assertOnTheFloor(helper, walk.start(BEHIND, 1)))
                .thenWaitUntil(() -> walk.assertIsBehind(LINE_X + 4))
                .thenExecute(() -> walk.assertStayedOnTheFloor(LINE_X + 4 - START.getX() - 1))
                .thenSucceed();
    }

    /** It finds no path, and when it goes straight at the wall it stands before it. */
    public static void aPigDoesNeither(GameTestHelper helper) {
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path path =
                                    pig.getNavigation().createPath(helper.absolutePos(BEHIND), 0);
                            helper.assertTrue(
                                    path == null || !path.canReach(),
                                    "a pig has a way through the leaves");
                        })
                .thenExecuteFor(
                        PUSH_TICKS,
                        () -> {
                            goStraight(helper, pig, BEHIND);
                            assertBeforeTheLine(helper, pig);
                        })
                .thenExecute(() -> assertAtTheLine(helper, pig, 0.1))
                .thenSucceed();
    }

    /**
     * The canopy leaves 3 blocks free, and in its middle leaves hang into the way of the body. No
     * place of the path is on top of it: leaves are no floor.
     */
    public static void aGallimimusWalksUnderAThreeHighCanopy(GameTestHelper helper) {
        fillLeaves(helper, LOW_FIRST, LOW_LAST, TOP_Y, TOP_Y);
        fillLeaves(helper, LINE_X - 1, LINE_X + 1, TOP_Y - 1, TOP_Y - 1);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), START);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> assertOnTheFloor(helper, walk.start(FAR_BEHIND, 1)))
                .thenWaitUntil(() -> walk.assertIsBehind(LOW_LAST + 1))
                .thenExecute(() -> walk.assertStayedOnTheFloor(LOW_LAST + 1 - LOW_FIRST))
                .thenSucceed();
    }

    /**
     * As {@link #aGallimimusWalksUnderAThreeHighCanopy}, with stone in place of the leaves: 3 free
     * blocks are more than its body of 2.39, but it holds its head higher in a gait. The way opens
     * when the roof lies one block higher.
     */
    public static void underASolidRoofItNeedsFour(GameTestHelper helper) {
        // The higher roof is above the arena, which vanilla does not clear.
        TestCleanup.atEnd(helper, () -> fillRoof(helper, TOP_Y + 1, Blocks.AIR));
        fillRoof(helper, TOP_Y, Blocks.STONE);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), START);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () ->
                                helper.assertFalse(
                                        LandPathGameTests.findPath(
                                                        helper, walk.animal(), FAR_BEHIND)
                                                .canReach(),
                                        "there is a way under a roof 3 blocks high"))
                .thenExecuteAfter(
                        LandPathGameTests.NO_WAY_TICKS,
                        () -> {
                            double front = frontOf(helper, walk.animal());
                            helper.assertTrue(
                                    front <= LOW_FIRST + TOLERANCE, "its front is at x " + front);
                            fillRoof(helper, TOP_Y, Blocks.AIR);
                            fillRoof(helper, TOP_Y + 1, Blocks.STONE);
                            walk.start(FAR_BEHIND, 1);
                        })
                .thenWaitUntil(() -> walk.assertIsBehind(LOW_LAST + 1))
                .thenExecute(() -> walk.assertStayedOnTheFloor(LOW_LAST + 1 - LOW_FIRST))
                .thenSucceed();
    }

    private static void fillRoof(GameTestHelper helper, int y, Block block) {
        for (int x = LOW_FIRST; x <= LOW_LAST; x++) {
            LandPathGameTests.fillLine(helper, x, y, block.defaultBlockState());
        }
    }

    /** Vanilla's move control asks for a jump in each block with a shape at the feet. */
    public static void aGallimimusWalksTenBlocksThroughFloorLevelLeavesAndItsHeightNeverRises(
            GameTestHelper helper) {
        fillLeaves(helper, LOW_FIRST, LOW_LAST, FLOOR_Y, FLOOR_Y);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), START);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> assertOnTheFloor(helper, walk.start(FAR_BEHIND, 1)))
                .thenWaitUntil(() -> walk.assertIsBehind(LOW_LAST + 1))
                .thenExecute(() -> walk.assertStayedOnTheFloor(LOW_LAST + 1 - LOW_FIRST))
                .thenSucceed();
    }

    /** The same leaves lead up to a full block, and lie on it. It steps up and does not jump. */
    public static void theSameAnimalStillClimbsAFullBlock(GameTestHelper helper) {
        for (int x = LINE_X; x <= FAR_BEHIND.getX() + 2; x++) {
            LandPathGameTests.fillLine(helper, x, FLOOR_Y, Blocks.STONE.defaultBlockState());
        }
        fillLeaves(helper, LOW_FIRST, LINE_X - 1, FLOOR_Y, FLOOR_Y);
        fillLeaves(helper, LINE_X, LINE_X + 2, FLOOR_Y + 1, FLOOR_Y + 1);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), START);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> walk.start(FAR_BEHIND.above(), 1))
                .thenWaitUntil(() -> walk.assertIsBehind(LINE_X + 4))
                .thenExecute(() -> walk.assertHeights(FLOOR_Y + 1, FLOOR_Y + 1))
                .thenSucceed();
    }

    /** The top of a low line of leaves is a place on its path, and it gets there by a jump. */
    public static void aPigStillJumpsAtALeafBlock(GameTestHelper helper) {
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, FLOOR_Y);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, START);
        ChunkLoadWatch.guard(helper);
        double[] highest = {FLOOR_Y};
        helper.onEachTick(() -> highest[0] = Math.max(highest[0], place(helper, pig).y));
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            Path path =
                                    pig.getNavigation().createPath(helper.absolutePos(BEHIND), 0);
                            helper.assertTrue(
                                    path != null && path.canReach(),
                                    "a pig has no way over low leaves");
                            pig.getNavigation().moveTo(path, 1);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                place(helper, pig).x > LINE_X + 2,
                                "the pig is not behind the leaves"))
                .thenExecute(() ->
                        helper.assertTrue(
                                highest[0] > FLOOR_Y + 1,
                                "the pig came only to the height " + highest[0]))
                .thenSucceed();
    }

    /**
     * Leaves stand over the fence, in the way of the whole jump. The search and the launch ask for
     * them both.
     */
    public static void aGallimimusJumpsAFenceUnderLeaves(GameTestHelper helper) {
        LandPathGameTests.fillLine(helper, LINE_X, FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState());
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y + 1, TOP_Y);
        Walk walk = new Walk(helper, EntityInit.GALLIMIMUS.get(), START);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> walk.start(BEHIND, 1))
                .thenWaitUntil(() -> walk.assertIsBehind(LINE_X + 3))
                .thenExecute(() ->
                        helper.assertTrue(
                                walk.highest() > FLOOR_Y + 1.5, "it did not jump over the fence"))
                .thenSucceed();
    }

    // Species and the game rule.

    /** The record of the Gallimimus gets the mode "solid". It walks up to the leaves and stops. */
    public static void aSpeciesWithTheSolidModeIsStoppedByLeaves(GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        EntityType<? extends Dinosaur> type = EntityInit.GALLIMIMUS.get();
        SpeciesData solid = withLeaves(loaded.get(type), new LeafRule(LeafRule.Mode.SOLID, 0));
        SpeciesRegistry.replace(SpeciesRecordSwap.withRecord(loaded, type, solid));

        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        Dinosaur animal = LandPathGameTests.walker(helper, type, START, 1);
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        restoring(
                                loaded,
                                () -> {
                                    Path path = LandPathGameTests.findPath(helper, animal, BEHIND);
                                    helper.assertFalse(
                                            path.canReach(), "there is a way through the leaves");
                                    animal.getNavigation().stop();
                                }))
                .thenExecuteFor(
                        PUSH_TICKS,
                        restoring(
                                loaded,
                                () -> {
                                    goStraight(helper, animal, BEHIND);
                                    assertBeforeTheLine(helper, animal);
                                }))
                .thenExecute(restoring(loaded, () -> assertAtTheLine(helper, animal, 1)))
                .thenExecute(() -> SpeciesRegistry.replace(loaded))
                .thenSucceed();
    }

    private static Runnable restoring(Map<EntityType<?>, SpeciesData> loaded, Runnable step) {
        return SpeciesRecordSwap.restoringSpecies(loaded, step);
    }

    /**
     * The adult Tyrannosaurus runs. With the game rule on it would break the leaves; with the rule
     * off it goes through them, and each one stays.
     */
    public static void withMobGriefingOffABreakerStillPassesLeaves(GameTestHelper helper) {
        fillLeaves(helper, LINE_X, LINE_X + 2, FLOOR_Y, TOP_Y);
        BlockPos start = new BlockPos(3, FLOOR_Y, MIDDLE);
        Walk walk = new Walk(helper, EntityInit.TYRANNOSAURUS_REX.get(), start);
        Dinosaur tyrannosaurus = walk.animal();
        int[] runTicksInLeaves = new int[1];
        helper.onEachTick(() -> {
            double x = place(helper, tyrannosaurus).x;
            if (tyrannosaurus.sprints() && x > LINE_X && x < LINE_X + 3) {
                runTicksInLeaves[0]++;
            }
            helper.assertValueEqual(
                    tyrannosaurus.blockFilter().of(LEAVES),
                    BlockFilter.Pass.PASS,
                    "what leaves are for it");
        });
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            WalkScenes.letSprintAfterPrey(helper, tyrannosaurus, FAR_BEHIND);
                            assertOnTheFloor(
                                    helper, walk.start(FAR_BEHIND, tyrannosaurus.runModifier()));
                        })
                .thenWaitUntil(() -> walk.assertIsBehind(LINE_X + 4))
                .thenExecute(() -> {
                    walk.assertStayedOnTheFloor(LINE_X + 4 - start.getX() - 1);
                    helper.assertTrue(runTicksInLeaves[0] > 0, "it did not run in the leaves");
                    for (int x = LINE_X; x <= LINE_X + 2; x++) {
                        for (int y = FLOOR_Y; y <= TOP_Y; y++) {
                            helper.assertBlockPresent(
                                    Blocks.OAK_LEAVES, new BlockPos(x, y, MIDDLE));
                        }
                    }
                })
                .thenSucceed();
    }

    /** The animal goes through the leaf, so the magma under it is what it stands on. */
    public static void magmaUnderLeavesIsAHazardForAnAnimalThatGoesThroughThem(
            GameTestHelper helper) {
        helper.setBlock(START, Blocks.MAGMA_BLOCK);
        helper.setBlock(START.above(), LEAVES);
        Dinosaur animal =
                GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), START.above(2), 1);
        AABB body = animal.getBoundingBox();
        helper.assertTrue(
                BlockReads.touchesHazard(helper.getLevel(), body, animal.blockFilter()),
                "the magma under the leaves is no hazard");
        helper.assertFalse(
                BlockReads.touchesHazard(helper.getLevel(), body, BlockFilter.VANILLA),
                "a body that stands on the leaves touches the magma");
        helper.succeed();
    }

    // The other animals.

    /**
     * The cow goes round a corner of a fence and not through the leaves in it, and the zombie goes
     * round leaves to a closed door. Both do it once with the rule on and once with it off.
     */
    public static void withTheRuleOnAndOffACowAndAZombieGetTheSamePathNodesAndBothArrive(
            GameTestHelper helper) {
        WorldStateTestEnvironment.require(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        buildFenceCorner(helper);
        buildDoorWall(helper);
        ChunkLoadWatch.guard(helper);
        LeafShapes.count(true);
        TwoVanillaWalks on = new TwoVanillaWalks(helper);
        TwoVanillaWalks off = new TwoVanillaWalks(helper);

        GameTestSequence sequence = helper.startSequence();
        on.addTo(sequence);
        sequence.thenExecute(() -> LeafShapes.switchRule(false));
        off.addTo(sequence);
        sequence.thenExecute(
                        endingSwitches(() -> {
                            helper.assertValueEqual(off.cowPath(), on.cowPath(), "the cow's path");
                            helper.assertValueEqual(
                                    off.zombiePath(), on.zombiePath(), "the zombie's path");
                            helper.assertValueEqual(
                                    LeafShapes.dinosaurQuestions(),
                                    0,
                                    "the leaf shapes that a dinosaur asked for");
                            assertTheSwitchAndTheCountWork(helper);
                        }))
                .thenExecute(LeafGameTests::endSwitches)
                .thenSucceed();
    }

    /**
     * The blast looks at each animal near it, through the leaves too. One cow stands in the open
     * and is hurt, so the blast did happen.
     */
    public static void anExplosionBesideLeavesRunsNoDinosaurBranch(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        Cow behindLeaves =
                helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(LINE_X + 1, FLOOR_Y, 12));
        Cow inTheOpen =
                helper.spawnWithNoFreeWill(EntityTypes.COW, new BlockPos(LINE_X - 3, FLOOR_Y, 12));
        ChunkLoadWatch.guard(helper);
        helper.runBeforeTestEnd(LeafGameTests::endSwitches);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        endingSwitches(() -> {
                            LeafShapes.count(true);
                            Vec3 centre =
                                    helper.absoluteVec(new Vec3(LINE_X - 1, FLOOR_Y + 0.5, 12.5));
                            helper.getLevel()
                                    .explode(
                                            null,
                                            centre.x,
                                            centre.y,
                                            centre.z,
                                            3,
                                            Level.ExplosionInteraction.NONE);
                            helper.assertTrue(
                                    inTheOpen.getHealth() < inTheOpen.getMaxHealth(),
                                    "the blast did not reach the cow in the open");
                            helper.assertTrue(
                                    behindLeaves.getHealth() > inTheOpen.getHealth(),
                                    "the leaves do not shield the cow behind them");
                            helper.assertValueEqual(
                                    LeafShapes.dinosaurQuestions(),
                                    0,
                                    "the leaf shapes that a dinosaur asked for");
                            assertTheSwitchAndTheCountWork(helper);
                        }))
                .thenExecute(LeafGameTests::endSwitches)
                .thenSucceed();
    }

    /** A box in the leaves is free for a Gallimimus with the rule on only, and each look counts. */
    private static void assertTheSwitchAndTheCountWork(GameTestHelper helper) {
        BlockPos leaf = new BlockPos(LINE_X, FLOOR_Y, LAST_ROW);
        helper.setBlock(leaf, LEAVES);
        Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), START, 1);
        AABB inLeaf = new AABB(helper.absolutePos(leaf)).deflate(0.1);
        LeafShapes.switchRule(true);
        helper.assertTrue(
                helper.getLevel().noCollision(animal, inLeaf), "the leaf stops a Gallimimus");
        int questions = LeafShapes.dinosaurQuestions();
        helper.assertTrue(questions > 0, "the question of a Gallimimus does not count");
        LeafShapes.switchRule(false);
        helper.assertFalse(
                helper.getLevel().noCollision(animal, inLeaf), "the switch does not end the rule");
        animal.discard();
    }

    private static void endSwitches() {
        LeafShapes.switchRule(true);
        LeafShapes.count(false);
    }

    /** A step after which a failed test leaves the rule on and the count off. */
    private static Runnable endingSwitches(Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (RuntimeException e) {
                endSwitches();
                throw e;
            }
        };
    }

    // The look.

    /** One column of leaves is between, and the pig is far inside the range of the look. */
    public static void aDinosaurSeesThroughLeavesAndAZombieDoesNot(GameTestHelper helper) {
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, START.north(3));
        checkLook(
                helper,
                BEHIND,
                (raptor, pig) -> {
                    helper.assertTrue(
                            raptor.hasLineOfSight(pig), "leaves stop the look of a dinosaur");
                    helper.assertFalse(
                            zombie.hasLineOfSight(pig), "a zombie sees through the leaves");

                    fillLine(helper, LINE_X, FLOOR_Y, TOP_Y, Blocks.AIR);
                    helper.assertTrue(raptor.hasLineOfSight(pig), "it does not see in the open");
                    helper.assertTrue(zombie.hasLineOfSight(pig), "a zombie does not see there");
                });
    }

    /**
     * The pig is 14 blocks away, so 6 leaf blocks leave it in the range of 35, and 7 do not. The
     * line goes down by a block, so it can cross one leaf block more than there are columns.
     */
    public static void leavesThatUseUpTheSightRangeHideThePrey(GameTestHelper helper) {
        fillLeaves(helper, LOW_FIRST, LOW_FIRST + 3, FLOOR_Y, TOP_Y);
        checkLook(
                helper,
                FAR_BEHIND,
                (raptor, pig) -> {
                    helper.assertTrue(
                            raptor.hasLineOfSight(pig), "4 columns of leaves hide the pig");
                    fillLeaves(helper, LOW_FIRST, LOW_LAST, FLOOR_Y, TOP_Y);
                    helper.assertFalse(
                            raptor.hasLineOfSight(pig), "it sees through 10 columns of leaves");
                });
    }

    public static void aStoneBehindLeavesHidesThePrey(GameTestHelper helper) {
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        checkLook(
                helper,
                BEHIND,
                (raptor, pig) -> {
                    helper.assertTrue(
                            raptor.hasLineOfSight(pig), "leaves stop the look of a dinosaur");
                    fillLine(helper, LINE_X + 1, FLOOR_Y, TOP_Y, Blocks.STONE);
                    helper.assertFalse(raptor.hasLineOfSight(pig), "it sees through a stone");
                });
    }

    /** The pig is not in the world: its place is over the nearest land that is not loaded. */
    public static void aLookOverLandThatIsNotLoadedLoadsNoChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), START, 1);
        Pig pig = new Pig(EntityTypes.PIG, level);
        Vec3 away = placeOverUnloadedLand(helper, raptor.getEyePosition());
        pig.setPos(away);
        ChunkLoadWatch watch = ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(
                                    raptor.hasLineOfSight(pig), "it sees over unloaded land");
                            watch.assertNoLoads();
                        })
                .thenSucceed();
    }

    /**
     * Only the land round two chunks is loaded, and a Velociraptor looks from the middle of the one
     * to a pig over the middle of the other. The line crosses loaded land alone, but two corners of
     * the rectangle round it are not loaded. A look at such a corner sees nothing. Neither animal
     * is in the world.
     */
    public static void aLookPastACornerThatIsNotLoadedSeesThePig(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Dinosaur raptor = GrowthGameTests.create(helper, EntityInit.VELOCIRAPTOR.get());
        Pig pig = new Pig(EntityTypes.PIG, level);
        ChunkPos arena = ChunkPos.containing(helper.absolutePos(START));
        ChunkPos from = new ChunkPos(arena.x(), arena.z() + CHUNKS_FROM_ARENA);
        ChunkPos to = new ChunkPos(from.x() + CHUNKS_APART, from.z() + CHUNKS_APART);
        ChunkPos corner = new ChunkPos(to.x(), from.z());
        int y = helper.absolutePos(START).getY() + SKY_BLOCKS;
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            loadRound(level, from);
                            loadRound(level, to);
                            helper.assertFalse(
                                    level.hasChunk(corner.x(), corner.z()), "the corner is loaded");
                            ChunkLoadWatch watch = ChunkLoadWatch.arm(helper);
                            raptor.setPos(Vec3.atCenterOf(from.getMiddleBlockPosition(y)));
                            pig.setPos(Vec3.atCenterOf(to.getMiddleBlockPosition(y)));
                            helper.assertTrue(
                                    raptor.hasLineOfSight(pig), "it does not see past the corner");
                            pig.setPos(Vec3.atCenterOf(corner.getMiddleBlockPosition(y)));
                            helper.assertFalse(
                                    raptor.hasLineOfSight(pig), "it sees over unloaded land");
                            watch.assertNoLoads();
                        })
                .thenSucceed();
    }

    /**
     * Loads a chunk and the land that vanilla keeps loaded round one that ticks. The runner of the
     * tests lets go of the chunk when the batch ends.
     */
    private static void loadRound(ServerLevel level, ChunkPos chunk) {
        level.setChunkForced(chunk.x(), chunk.z(), true);
        ChunkPos.rangeClosed(chunk, LOADED_BESIDE)
                .forEach(beside -> level.getChunk(beside.x(), beside.z()));
    }

    /** High up, so nothing beside the arena stops the line before that land. */
    static Vec3 placeOverUnloadedLand(GameTestHelper helper, Vec3 eyes) {
        for (int blocks = 16; blocks <= 96; blocks += 16) {
            for (Direction side : Direction.Plane.HORIZONTAL) {
                Vec3 place =
                        eyes.add(side.getStepX() * blocks, SKY_BLOCKS, side.getStepZ() * blocks);
                BlockPos at = BlockPos.containing(place);
                if (!helper.getLevel().hasChunk(at.getX() >> 4, at.getZ() >> 4)) {
                    return place;
                }
            }
        }
        throw helper.assertionException("all land round the arena is loaded");
    }

    /**
     * Runs a check with a Velociraptor at the start and a pig on its row. Neither moves, and no
     * look loads a chunk.
     */
    private static void checkLook(
            GameTestHelper helper, BlockPos pigPos, BiConsumer<Dinosaur, Pig> check) {
        Dinosaur raptor = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), START, 1);
        Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, pigPos);
        ChunkLoadWatch watch = ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        1,
                        () -> {
                            check.accept(raptor, pig);
                            watch.assertNoLoads();
                        })
                .thenSucceed();
    }

    // Hunts.

    /** Only the hunter can go through the leaves, and it finds the cow behind them by itself. */
    public static void aHungryVelociraptorHuntsACowBehindABush(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, BEHIND);
        Dinosaur raptor = spawnHunter(helper, EntityInit.VELOCIRAPTOR.get());
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeHungry(raptor))
                .thenWaitUntil(() -> assertBitten(helper, raptor, cow))
                .thenSucceed();
    }

    /**
     * The hunter stands under the lower half of an oak with a trunk of 5 logs, with its eyes in the
     * leaves. It cannot walk, so it bites from there or not at all.
     */
    public static void aTyrannosaurusUnderAnOakBitesAPlayerTwoBlocksAway(GameTestHelper helper) {
        ChunkLoadWatch.guard(helper);
        LandPathGameTests.setMorning(helper);
        buildLowOak(helper, START.north(2));
        Dinosaur hunter = spawnHunter(helper, EntityInit.TYRANNOSAURUS_REX.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runBeforeTestEnd(player::discard);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            hunter.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
                            BlockPos eyes = BlockPos.containing(hunter.getEyePosition());
                            helper.assertTrue(
                                    helper.getLevel().getBlockState(eyes).is(Blocks.OAK_LEAVES),
                                    "the eyes of the hunter are not in the leaves");
                            Vec3 beside = helper.absoluteVec(Vec3.atBottomCenterOf(START.east(2)));
                            player.snapTo(beside.x, beside.y, beside.z, 0F, 0F);
                            helper.getLevel().addFreshEntity(player);
                            BrainUtil.setTargetOfEntity(hunter, player);
                        })
                .thenWaitUntil(() -> assertBitten(helper, hunter, player))
                // Vanilla's clean-up of a test leaves players in the world.
                .thenExecute(player::discard)
                .thenSucceed();
    }

    /**
     * Vanilla moves the goal of a walk out of a solid block, and leaves are solid for it. On top of
     * the leaves a dinosaur finds no floor, so no path got to the cow. A goal in the floor under
     * the leaves goes up into them, and not over them.
     */
    public static void aVelociraptorReachesACowInLowLeaves(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fillLeaves(helper, LINE_X - 1, LINE_X + 1, FLOOR_Y, FLOOR_Y);
        BlockPos inLeaves = new BlockPos(LINE_X, FLOOR_Y, MIDDLE);
        Cow cow = helper.spawnWithNoFreeWill(EntityTypes.COW, inLeaves);
        cow.setNoAi(true);
        Dinosaur raptor = spawnHunter(helper, EntityInit.VELOCIRAPTOR.get());
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            assertGoalInLeaves(helper, raptor, inLeaves, inLeaves);
                            assertGoalInLeaves(helper, raptor, inLeaves.below(), inLeaves);
                            makeHungry(raptor);
                            helper.onEachTick(() -> assertHasAWay(helper, raptor, cow));
                        })
                .thenWaitUntil(() -> assertBitten(helper, raptor, cow))
                .thenSucceed();
    }

    private static void makeHungry(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, HUNGRY_SHARE * DinoNeedsUtils.getMaxHunger(animal));
    }

    /** An adult at the start with its own behaviours, which looks to the east. */
    private static Dinosaur spawnHunter(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur hunter = GrowthGameTests.spawn(helper, type, START, 1);
        hunter.setYRot(EAST_YAW);
        hunter.setNoAi(false);
        return hunter;
    }

    private static void assertGoalInLeaves(
            GameTestHelper helper, Dinosaur animal, BlockPos asked, BlockPos expected) {
        Path path = LandPathGameTests.findPath(helper, animal, asked);
        animal.getNavigation().stop();
        // Vanilla's relativePos mirrors a place, so the places in the world are compared.
        helper.assertValueEqual(
                path.getTarget(), helper.absolutePos(expected), "the goal of a walk to " + asked);
        helper.assertTrue(path.canReach(), "no path gets to " + asked);
    }

    /** The time of the first path that does not reach the prey: 10 seconds later a hunt ends. */
    private static void assertHasAWay(GameTestHelper helper, Dinosaur hunter, LivingEntity prey) {
        WalkTarget walk = BrainUtil.getMemory(hunter, MemoryModuleType.WALK_TARGET);
        boolean followsPrey =
                walk != null
                        && walk.getTarget() instanceof EntityTracker tracker
                        && tracker.getEntity() == prey;
        helper.assertFalse(
                followsPrey
                        && BrainUtil.hasMemory(
                                hunter, MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE),
                "the hunter has no way to its prey");
    }

    private static void assertBitten(GameTestHelper helper, Dinosaur hunter, LivingEntity prey) {
        helper.assertTrue(
                prey.getLastHurtByMob() == hunter,
                "the hunter, at " + place(helper, hunter) + ", has not bitten " + prey);
    }

    // Food.

    /**
     * The leaf lies between the body and the feeder, and the test holds the animal where it stands.
     * A stone in the place of the leaf holds the food back (D1115).
     */
    public static void aGallimimusEatsAtAFeederBehindALeaf(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        BlockPos feeder = new BlockPos(LINE_X + 1, FLOOR_Y, MIDDLE);
        Meal.placeFeeder(helper, feeder, Items.WHEAT);
        fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
        Meal meal = new Meal(helper, EntityInit.GALLIMIMUS.get(), feeder.west(2), Direction.EAST);
        // The movement box ends where the leaf begins.
        Vec3 place = Vec3.atBottomCenterOf(feeder.west(2)).add(0.1, 0, 0);
        meal.start();
        helper.onEachTick(() -> meal.animal().setPos(helper.absoluteVec(place)));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(meal::assertKnowsFeeder)
                .thenExecute(() -> {
                    fillLine(helper, LINE_X, FLOOR_Y, TOP_Y, Blocks.STONE);
                    assertInReach(helper, meal, feeder, false);
                    fillLeaves(helper, LINE_X, LINE_X, FLOOR_Y, TOP_Y);
                    assertInReach(helper, meal, feeder, true);
                    meal.makeHungry();
                })
                .thenWaitUntil(meal::assertFed)
                .thenExecute(() -> helper.setBlock(feeder, Blocks.AIR))
                .thenSucceed();
    }

    private static void assertInReach(
            GameTestHelper helper, Meal meal, BlockPos feeder, boolean isInReach) {
        BlockState between = helper.getBlockState(new BlockPos(LINE_X, FLOOR_Y, MIDDLE));
        helper.assertValueEqual(
                EatFromMeatFeeder.inReach(meal.animal(), helper.absolutePos(feeder)),
                isInReach,
                "the food is in reach behind " + between.getBlock());
    }

    // The animals.

    /** One adult on its way, with its highest and its last height. */
    private static final class Walk {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final WalkVerdict verdict;
        private double highest = Double.NEGATIVE_INFINITY;

        /** Build the scene first: from now on no chunk may load. */
        Walk(GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos start) {
            this.helper = helper;
            this.animal = LandPathGameTests.walker(helper, type, start, 1);
            this.verdict = WalkVerdict.of(helper, sideWalls());
            this.verdict.watch(this.animal);
            helper.onEachTick(
                    () -> this.highest = Math.max(this.highest, place(helper, this.animal).y));
            ChunkLoadWatch.guard(helper);
        }

        Dinosaur animal() {
            return this.animal;
        }

        double highest() {
            return this.highest;
        }

        /** Sends the animal to a goal, and returns its path, which gets there. */
        Path start(BlockPos goal, double speedModifier) {
            Path path = LandPathGameTests.findPath(this.helper, this.animal, goal);
            this.helper.assertTrue(path.canReach(), "there is no way to " + goal);
            this.animal.getNavigation().moveTo(path, speedModifier);
            return path;
        }

        void assertIsBehind(double x) {
            Vec3 place = place(this.helper, this.animal);
            this.helper.assertTrue(place.x > x, "the animal is only at " + place);
        }

        /** Checks that it walked at least so far, and always at the height of the floor. */
        void assertStayedOnTheFloor(double leastBlocks) {
            this.assertHeights(FLOOR_Y, FLOOR_Y);
            double walked = this.verdict.walkedBlocks(this.animal);
            this.helper.assertTrue(walked >= leastBlocks, "it walked only " + walked + " blocks");
        }

        void assertHeights(double highestAllowed, double now) {
            this.helper.assertTrue(
                    this.highest <= highestAllowed + TOLERANCE,
                    "it came to the height " + this.highest);
            GrowthGameTests.assertNear(
                    this.helper,
                    place(this.helper, this.animal).y,
                    now,
                    TOLERANCE,
                    "the height of the feet");
        }
    }

    /** One walk of the cow and one of the zombie, at the same time. */
    private static final class TwoVanillaWalks {
        private final GameTestHelper helper;
        private final List<Mob> mobs = new ArrayList<>(2);
        private List<BlockPos> cowPath = List.of();
        private List<BlockPos> zombiePath = List.of();

        TwoVanillaWalks(GameTestHelper helper) {
            this.helper = helper;
        }

        List<BlockPos> cowPath() {
            return this.cowPath;
        }

        List<BlockPos> zombiePath() {
            return this.zombiePath;
        }

        /** Adds the walk of both to a test: they spawn, plan, arrive and go. */
        void addTo(GameTestSequence sequence) {
            sequence.thenExecute(endingSwitches(this::spawn))
                    .thenExecuteAfter(LandPathGameTests.STAND_TICKS, endingSwitches(this::start))
                    .thenWaitUntil(() -> {
                        this.assertArrived(this.mobs.get(0), COW_GOAL);
                        this.assertArrived(this.mobs.get(1), BEFORE_DOOR);
                    })
                    .thenExecute(() -> this.mobs.forEach(Mob::discard));
        }

        private void spawn() {
            this.mobs.add(this.helper.spawnWithNoFreeWill(EntityTypes.COW, COW_START));
            Zombie zombie = this.helper.spawnWithNoFreeWill(EntityTypes.ZOMBIE, ZOMBIE_START);
            // The sun burns a zombie with nothing on its head.
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.CARVED_PUMPKIN));
            this.mobs.add(zombie);
        }

        private void start() {
            this.cowPath = this.walkTo(this.mobs.get(0), COW_GOAL);
            this.zombiePath = this.walkTo(this.mobs.get(1), BEFORE_DOOR);
        }

        private List<BlockPos> walkTo(Mob mob, BlockPos goal) {
            Path path = mob.getNavigation().createPath(this.helper.absolutePos(goal), 0);
            this.helper.assertTrue(
                    path != null && path.canReach(), mob.getType() + " has no way to " + goal);
            List<BlockPos> places = new ArrayList<>(path.getNodeCount());
            for (int i = 0; i < path.getNodeCount(); i++) {
                BlockPos node = path.getNode(i).asBlockPos();
                places.add(node);
                this.helper.assertFalse(
                        this.helper.getLevel().getBlockState(node).is(Blocks.OAK_LEAVES),
                        mob.getType() + " plans its way through the leaves");
            }
            mob.getNavigation().moveTo(path, 1);
            return places;
        }

        private void assertArrived(Mob mob, BlockPos goal) {
            Vec3 way = place(this.helper, mob).subtract(Vec3.atBottomCenterOf(goal));
            this.helper.assertTrue(mob.isAlive(), mob.getType() + " died");
            this.helper.assertTrue(
                    way.horizontalDistance() < ARRIVAL_BLOCKS,
                    mob.getType() + " is " + way + " from its goal");
        }
    }

    private static Vec3 place(GameTestHelper helper, Mob mob) {
        return helper.relativeVec(mob.position());
    }

    /** Sends an animal straight at a place, with no path. */
    private static void goStraight(GameTestHelper helper, Mob mob, BlockPos goal) {
        Vec3 there = helper.absoluteVec(Vec3.atBottomCenterOf(goal));
        mob.getMoveControl().setWantedPosition(there.x, there.y, there.z, 1);
    }

    private static double frontOf(GameTestHelper helper, Mob mob) {
        AABB body = mob.getBoundingBox();
        return helper.relativeVec(new Vec3(body.maxX, body.minY, body.minZ)).x;
    }

    private static void assertBeforeTheLine(GameTestHelper helper, Mob mob) {
        double front = frontOf(helper, mob);
        helper.assertTrue(front <= LINE_X + TOLERANCE, "it is in the leaves, at x " + front);
    }

    /** It came to the leaves, so they stopped it, and not something before them. */
    private static void assertAtTheLine(GameTestHelper helper, Mob mob, double blocksBefore) {
        double front = frontOf(helper, mob);
        helper.assertTrue(front >= LINE_X - blocksBefore, "it came only to x " + front);
    }

    private static void assertOnTheFloor(GameTestHelper helper, Path path) {
        int floor = helper.absolutePos(START).getY();
        for (int i = 0; i < path.getNodeCount(); i++) {
            helper.assertValueEqual(path.getNode(i).y, floor, "the height of path node " + i);
        }
    }

    // The scenes.

    /** The trunk and the two wide rows of leaves of an oak, up to the highest row of a test. */
    private static void buildLowOak(GameTestHelper helper, BlockPos foot) {
        for (BlockPos pos :
                BlockPos.betweenClosed(
                        foot.offset(-2, TOP_Y - 1 - foot.getY(), -2),
                        foot.offset(2, TOP_Y - foot.getY(), 2))) {
            helper.setBlock(pos, LEAVES);
        }
        for (int y = foot.getY(); y <= TOP_Y; y++) {
            helper.setBlock(foot.atY(y), Blocks.OAK_LOG);
        }
    }

    private static void fillLeaves(
            GameTestHelper helper, int firstX, int lastX, int firstY, int lastY) {
        for (int x = firstX; x <= lastX; x++) {
            for (int y = firstY; y <= lastY; y++) {
                LandPathGameTests.fillLine(helper, x, y, LEAVES);
            }
        }
    }

    private static void fillLine(GameTestHelper helper, int x, int firstY, int lastY, Block block) {
        for (int y = firstY; y <= lastY; y++) {
            LandPathGameTests.fillLine(helper, x, y, block.defaultBlockState());
        }
    }

    /**
     * A fence from the side of the arena, with a corner to the east at its end. Leaves 2 blocks
     * high stand in it on the straight line from the cow to its goal.
     */
    private static void buildFenceCorner(GameTestHelper helper) {
        int fenceX = 10;
        int cornerZ = 5;
        for (int z = 1; z <= cornerZ; z++) {
            helper.setBlock(new BlockPos(fenceX, FLOOR_Y, z), Blocks.OAK_FENCE);
        }
        for (int x = fenceX; x <= COW_GOAL.getX(); x++) {
            helper.setBlock(new BlockPos(x, FLOOR_Y, cornerZ), Blocks.OAK_FENCE);
        }
        helper.setBlock(new BlockPos(fenceX, FLOOR_Y, COW_START.getZ()), LEAVES);
        helper.setBlock(new BlockPos(fenceX, FLOOR_Y + 1, COW_START.getZ()), LEAVES);
    }

    /** A stone wall with a closed door in it, and leaves on the straight line to the door. */
    private static void buildDoorWall(GameTestHelper helper) {
        for (int z = 12; z <= 20; z++) {
            helper.setBlock(new BlockPos(DOOR.getX(), FLOOR_Y, z), Blocks.STONE);
            helper.setBlock(new BlockPos(DOOR.getX(), FLOOR_Y + 1, z), Blocks.STONE);
        }
        BlockState lower =
                Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.EAST);
        int flags = Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE;
        BlockPos door = helper.absolutePos(DOOR);
        helper.getLevel().setBlock(door, lower, flags);
        helper.getLevel()
                .setBlock(
                        door.above(), lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), flags);
        for (int z = 14; z <= 17; z++) {
            helper.setBlock(new BlockPos(11, FLOOR_Y, z), LEAVES);
            helper.setBlock(new BlockPos(11, FLOOR_Y + 1, z), LEAVES);
        }
    }

    /** The two walls of the arena along the way: an animal that walks touches neither. */
    private static List<AABB> sideWalls() {
        return List.of(
                new AABB(0, FLOOR_Y, 0, 24, TOP_Y + 1, 1),
                new AABB(0, FLOOR_Y, 23, 24, TOP_Y + 1, 24));
    }

    /** A species record with another leaf rule. */
    private static SpeciesData withLeaves(SpeciesData data, LeafRule leaves) {
        SpeciesData.Movement movement = data.movement();
        SpeciesData.Movement changed =
                new SpeciesData.Movement(
                        movement.walkSpeed(),
                        movement.runSpeed(),
                        movement.turnRateDegPerTick(),
                        movement.hatchlingTurnRateDegPerTick(),
                        movement.twoBlockJump(),
                        movement.turnRadiusBlocks(),
                        movement.adultStepHeightBlocks(),
                        movement.pathNodeCap(),
                        leaves,
                        movement.breaksLogsOnCharge(),
                        movement.pace(),
                        movement.heights(),
                        movement.gait(),
                        movement.options());
        return new SpeciesData(
                data.entityType(),
                data.clade(),
                data.stats(),
                data.group(),
                data.breeding(),
                data.growth(),
                data.behaviour(),
                data.diet(),
                data.fossil(),
                changed,
                data.look(),
                data.carriedOver(),
                data.body(),
                data.mouth(),
                data.bodyProfile());
    }
}
