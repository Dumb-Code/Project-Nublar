package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social.BodyFit;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.EatFromMeatFeeder;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the path search on land (F2.1): the step rule, the goal tolerance, open doors and
 * the drop limits. Run a test with {@code /test run projectnublar:<name>}, where the name is the
 * method name in lower case.
 *
 * <p>Each route is walked: a test looks at where the animal is, not only at the planned path. In
 * the tests of rises, gaps and doors the animal has no behaviours, so only the walk that the test
 * asks for moves it. "Food" is the place that the walk goes to. The tests of the drop limits and of
 * meals run the animal's own brain.
 *
 * <p>The arena is 24 x 24 blocks with walls 4 high. A bank or a wall of a test goes from one side
 * of the arena to the other, so there is no way round it.
 */
public final class LandPathGameTests {
    /** First walkable layer of the arena. */
    static final int FLOOR_Y = 1;

    /** The rows of blocks between the two side walls of the arena. */
    private static final int FIRST_ROW = 1;

    private static final int LAST_ROW = 22;

    static final int MIDDLE_ROW = 12;

    /** Where a walk towards higher x starts. */
    static final BlockPos START = new BlockPos(6, FLOOR_Y, MIDDLE_ROW);

    /** The first column of a bank, a wall or a rise. */
    static final int BANK_X = 12;

    /** Ticks for a new animal to stand on the ground: it plans no path in the air. */
    static final int STAND_TICKS = 5;

    /**
     * Ticks in which an animal with no way to its goal has walked as far as it can. The slowest, a
     * Triceratops hatchling, needs 121 to the bank.
     */
    static final int NO_WAY_TICKS = 130;

    /**
     * Ticks in which a Velociraptor hatchling comes to a door from 2 blocks before it. The look at
     * its aim ends with them: an animal that a door holds for 60 ticks looks for another way
     * ({@code StuckLadder}), and the first of them can lie a little before the door closes.
     */
    private static final int TO_DOOR_TICKS = 40;

    /** The way of a hungry animal to its food. */
    private static final int MEAL_WALK_BLOCKS = 8;

    /** The day time at which no species sleeps. */
    private static final int MORNING = 1_000;

    private static final double TOLERANCE = 1.0E-3;

    /**
     * The middle of the free part of the doorway, in z: the panel fills 3/16 of the block on the
     * side of the lower z.
     */
    private static final double FREE_MIDDLE = MIDDLE_ROW + 19.0 / 32.0;

    /**
     * The edge tests: a block of stone with this many free blocks between it and the arena walls.
     */
    private static final int EDGE_FIRST_X = 5;

    private static final int EDGE_LAST_X = 10;
    private static final int EDGE_FIRST_Z = 8;
    private static final int EDGE_LAST_Z = 15;

    /** The way of prey that runs along the foot of the edge. */
    private static final int EDGE_RUN_BLOCKS = EDGE_LAST_Z - EDGE_FIRST_Z + 1;

    /** The run of prey, in blocks per tick: a tenth slower than a hunter on a straight lane. */
    static final double PREY_STEP = 0.28;

    /** 4 blocks from the foot of the edge. */
    private static final BlockPos BELOW_EDGE = new BlockPos(EDGE_LAST_X + 5, FLOOR_Y, MIDDLE_ROW);

    /** The time that an animal has on top of an edge, or to get down from it. */
    private static final int EDGE_TICKS = 200;

    private LandPathGameTests() {
        throw new AssertionError("No LandPathGameTests instances");
    }

    // The step rule.

    /** Rises of 0.5 and of 1.0, both within the step of 1.0. */
    public static void aTriceratopsHatchlingWalksOntoABottomSlabAndUpAOneBlockRise(
            GameTestHelper helper) {
        fillLine(helper, 9, FLOOR_Y, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        fillBank(helper, 1);
        Dinosaur hatchling = walker(helper, EntityInit.TRICERATOPS.get(), START, 0);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> walkTo(helper, hatchling, new BlockPos(9, FLOOR_Y + 1, MIDDLE_ROW)))
                .thenWaitUntil(() -> assertHeight(helper, hatchling, 1.5))
                .thenExecute(() ->
                        walkTo(
                                helper,
                                hatchling,
                                new BlockPos(BANK_X + 2, FLOOR_Y + 1, MIDDLE_ROW)))
                .thenWaitUntil(() -> assertStandsAt(helper, hatchling, BANK_X + 2, 2))
                .thenSucceed();
    }

    /**
     * Rises of 1.0625 and of 1.125: vanilla plans both, and the body can step neither. Without the
     * layer it goes up.
     */
    public static void aTriceratopsHatchlingFindsNoPathUpABlockWithACarpetOrTwoSnowLayers(
            GameTestHelper helper) {
        fillBank(helper, 1);
        BlockState snow = Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2);
        BlockPos goal = new BlockPos(BANK_X + 3, FLOOR_Y + 1, MIDDLE_ROW);
        Dinosaur hatchling = walker(helper, EntityInit.TRICERATOPS.get(), START, 0);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            BlockState carpet = Blocks.MOSS_CARPET.defaultBlockState();
                            fillLine(helper, BANK_X, FLOOR_Y + 1, carpet);
                            assertNoWay(helper, hatchling, goal);
                        })
                .thenExecuteAfter(
                        NO_WAY_TICKS,
                        () -> {
                            assertBelowBank(helper, hatchling);
                            fillLine(helper, BANK_X, FLOOR_Y + 1, snow);
                            assertNoWay(helper, hatchling, goal);
                        })
                .thenExecuteAfter(
                        NO_WAY_TICKS,
                        () -> {
                            assertBelowBank(helper, hatchling);
                            fillLine(helper, BANK_X, FLOOR_Y + 1, Blocks.AIR.defaultBlockState());
                            walkTo(helper, hatchling, goal);
                        })
                .thenWaitUntil(() -> assertHeight(helper, hatchling, 2))
                .thenSucceed();
    }

    /** Two blocks and a slab, with the step height of the adult. */
    public static void anAdultBrachiosaurusReachesFoodOnATwoAndAHalfBlockBank(
            GameTestHelper helper) {
        fillSlabBank(helper);
        Dinosaur brachiosaurus = walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1);
        GrowthGameTests.assertNear(helper, brachiosaurus.maxUpStep(), 2.5, 0, "the step height");
        reachesFoodOnTheSlabBank(helper, brachiosaurus);
    }

    /** A step of 2.5 needs three cells of rise, and vanilla tries two. */
    public static void anAnimalWithAStepOfTwoAndAHalfReachesATwoAndAHalfBlockBank(
            GameTestHelper helper) {
        fillSlabBank(helper);
        reachesFoodOnTheSlabBank(helper, brachiosaurusWithAStepOfTwoAndAHalf(helper));
    }

    private static void reachesFoodOnTheSlabBank(GameTestHelper helper, Dinosaur animal) {
        BlockPos goal = new BlockPos(BANK_X + 5, FLOOR_Y + 3, MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walkTo(helper, animal, goal))
                .thenWaitUntil(() -> {
                    helper.assertTrue(animal.getNavigation().isDone(), "the animal still walks");
                    assertHeight(helper, animal, 3.5);
                })
                .thenSucceed();
    }

    /** The search tries three cells of rise for a step of 2.5, and then refuses a rise of 3. */
    public static void anAnimalWithAStepOfTwoAndAHalfDoesNotReachFoodOnAThreeBlockBank(
            GameTestHelper helper) {
        fillBank(helper, 3);
        Dinosaur animal = brachiosaurusWithAStepOfTwoAndAHalf(helper);
        BlockPos goal = new BlockPos(BANK_X + 5, FLOOR_Y + 3, MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> assertNoWay(helper, animal, goal))
                .thenExecuteAfter(NO_WAY_TICKS, () -> assertBelowBank(helper, animal))
                .thenSucceed();
    }

    private static Dinosaur brachiosaurusWithAStepOfTwoAndAHalf(GameTestHelper helper) {
        Dinosaur animal = walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1);
        animal.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(2.5);
        return animal;
    }

    /**
     * Vanilla tries no rise from a place with a block just above the body. The box by which the
     * young Triceratops walks is 2.1 blocks high, so it covers three cells, and the block lies in
     * the fourth. It is above the last column before the rise only: the column of the rise itself
     * is free.
     */
    public static void aColumnUnderAnOverhangGivesNoRise(GameTestHelper helper) {
        fillBank(helper, 1);
        fillLine(helper, BANK_X - 2, FLOOR_Y + 3, Blocks.STONE.defaultBlockState());
        BlockPos goal = new BlockPos(BANK_X + 3, FLOOR_Y + 1, MIDDLE_ROW);
        Dinosaur young = walker(helper, EntityInit.TRICERATOPS.get(), START, 0.7);
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            Path path = assertNoWay(helper, young, goal);
                            for (int i = 0; i < path.getNodeCount(); i++) {
                                helper.assertValueEqual(
                                        path.getNode(i).y,
                                        helper.absolutePos(START).getY(),
                                        "the height of path node " + i);
                            }
                        })
                .thenExecuteAfter(
                        NO_WAY_TICKS,
                        () -> {
                            assertBelowBank(helper, young);
                            fillLine(
                                    helper,
                                    BANK_X - 2,
                                    FLOOR_Y + 3,
                                    Blocks.AIR.defaultBlockState());
                            walkTo(helper, young, goal);
                        })
                .thenWaitUntil(() -> assertHeight(helper, young, 2))
                .thenSucceed();
    }

    /**
     * The step is 2.5 blocks, and the back of the animal, the top of the box by which it walks, is
     * at 6.74 before it. The beam lies over its back only, 2.26 blocks above it and then 3.26, so
     * it is not over the way on the bank. The game lifts the whole box before it moves over the
     * bank. The neck is not in that box, so the beam does not hold it.
     */
    public static void aBrachiosaurusDoesNotGoUpABankWithABeamCloseOverItsBack(
            GameTestHelper helper) {
        fillSlabBank(helper);
        BlockState stone = Blocks.STONE.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        // Both rows are above the arena, which vanilla does not clear.
        helper.runBeforeTestEnd(() -> {
            fillLine(helper, BANK_X - 3, 9, air);
            fillLine(helper, BANK_X - 3, 10, air);
        });
        fillLine(helper, BANK_X - 3, 9, stone);
        Dinosaur brachiosaurus = walker(helper, EntityInit.BRACHIOSAURUS.get(), START, 1);
        BlockPos goal = new BlockPos(BANK_X + 5, FLOOR_Y + 3, MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> assertNoWay(helper, brachiosaurus, goal))
                .thenExecuteAfter(
                        NO_WAY_TICKS,
                        () -> {
                            assertBelowBank(helper, brachiosaurus);
                            fillLine(helper, BANK_X - 3, 9, air);
                            fillLine(helper, BANK_X - 3, 10, stone);
                            walkTo(helper, brachiosaurus, goal);
                        })
                .thenWaitUntil(() -> {
                    helper.assertTrue(
                            brachiosaurus.getNavigation().isDone(), "the animal still walks");
                    assertHeight(helper, brachiosaurus, 3.5);
                })
                .thenExecute(() -> fillLine(helper, BANK_X - 3, 10, air))
                .thenSucceed();
    }

    /** The fence stands on the rise, so its top is 2.5 above the ground. */
    public static void aTyrannosaurusFindsNoPathOverAOneBlockRiseToppedByAnOakFence(
            GameTestHelper helper) {
        fillLine(helper, BANK_X, FLOOR_Y, Blocks.STONE.defaultBlockState());
        fillLine(helper, BANK_X, FLOOR_Y + 1, Blocks.OAK_FENCE.defaultBlockState());
        staysBeforeTheBank(helper, walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), START, 1));
    }

    /**
     * The strip of fence stands one block lower than the floor, so its top is half a block above
     * the floor (D387). A slab on the floor is as high, and a stone on the fence hides it: the
     * hatchling goes over both.
     */
    public static void aTriceratopsHatchlingDoesNotStepOntoASunkFence(GameTestHelper helper) {
        BlockState stone = Blocks.STONE.defaultBlockState();
        helper.runBeforeTestEnd(() -> fillLine(helper, BANK_X, FLOOR_Y - 1, stone));
        fillLine(helper, BANK_X, FLOOR_Y - 1, Blocks.OAK_FENCE.defaultBlockState());
        Dinosaur hatchling = walker(helper, EntityInit.TRICERATOPS.get(), START, 0);
        BlockPos goal = new BlockPos(BANK_X + 3, FLOOR_Y, MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> assertNoWay(helper, hatchling, goal))
                .thenExecuteAfter(
                        NO_WAY_TICKS,
                        () -> {
                            assertBelowBank(helper, hatchling);
                            fillLine(helper, BANK_X, FLOOR_Y, stone);
                            walkTo(helper, hatchling, goal);

                            fillLine(helper, BANK_X, FLOOR_Y - 1, stone);
                            fillLine(
                                    helper,
                                    BANK_X,
                                    FLOOR_Y,
                                    Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
                            walkTo(helper, hatchling, goal);
                        })
                .thenWaitUntil(() -> assertStandsAt(helper, hatchling, BANK_X + 3, FLOOR_Y))
                .thenSucceed();
    }

    /** A row of cauldrons, which are hollow: vanilla takes them for a rise of 1.0 (D387). */
    public static void aStepOntoABlockWithAGapIsNotTaken(GameTestHelper helper) {
        fillLine(helper, BANK_X, FLOOR_Y, Blocks.CAULDRON.defaultBlockState());
        staysBeforeTheBank(helper, walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), START, 1));
    }

    private static void staysBeforeTheBank(GameTestHelper helper, Dinosaur animal) {
        BlockPos goal = new BlockPos(BANK_X + 5, FLOOR_Y, MIDDLE_ROW);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> assertNoWay(helper, animal, goal))
                .thenExecuteAfter(NO_WAY_TICKS, () -> assertBelowBank(helper, animal))
                .thenSucceed();
    }

    /** The one test of fences for the step rule, the reverse and the jump. */
    public static void anOakFenceAStoneWallAClosedGateAndAnElectricPostAreFenceLikeAndStoneIsNot(
            GameTestHelper helper) {
        List<Block> fences =
                List.of(
                        Blocks.OAK_FENCE,
                        Blocks.COBBLESTONE_WALL,
                        Blocks.OAK_FENCE_GATE,
                        BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(),
                        BlockInit.HIGH_SECURITY_ELECTRIC_FENCE_POST.get(),
                        BlockInit.ELECTRIC_FENCE.get());
        for (Block fence : fences) {
            helper.assertTrue(isFenceLike(helper, fence), fence + " is not fence-like");
        }
        helper.assertFalse(isFenceLike(helper, Blocks.STONE), "stone is fence-like");
        helper.assertFalse(isFenceLike(helper, Blocks.AIR), "air is fence-like");
        helper.succeed();
    }

    /**
     * Puts the block in the world with no block update, so that a post stays without its column.
     */
    private static boolean isFenceLike(GameTestHelper helper, Block block) {
        BlockPos pos = helper.absolutePos(START);
        helper.getLevel().setBlock(pos, block.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
        try {
            return BodyFit.isFenceLike(helper.getLevel(), pos);
        } finally {
            helper.getLevel()
                    .setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_KNOWN_SHAPE);
        }
    }

    // Gaps and the goal tolerance.

    /** The body is 1.56 wide. It asks for a way again and again for 400 ticks, and finds none. */
    public static void anAdultTyrannosaurusDoesNotPathThroughAOneWideGap(GameTestHelper helper) {
        for (int up = 0; up < 5; up++) {
            fillLine(helper, BANK_X, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
            helper.setBlock(new BlockPos(BANK_X, FLOOR_Y + up, MIDDLE_ROW), Blocks.AIR);
        }
        BlockPos food = new BlockPos(BANK_X + 5, FLOOR_Y, MIDDLE_ROW);
        Dinosaur tyrannosaurus = walker(helper, EntityInit.TYRANNOSAURUS_REX.get(), START, 1);
        GameTestSequence sequence = helper.startSequence().thenIdle(STAND_TICKS);
        for (int tick = 0; tick < 400; tick += 20) {
            sequence.thenExecuteAfter(
                    20,
                    () -> {
                        assertBelowBank(helper, tyrannosaurus);
                        assertNoWay(helper, tyrannosaurus, food);
                    });
        }
        sequence.thenExecute(
                        () -> {
                            for (int up = 0; up < 5; up++) {
                                BlockPos gap = new BlockPos(BANK_X, FLOOR_Y + up, MIDDLE_ROW);
                                helper.setBlock(gap.north(), Blocks.AIR);
                                helper.setBlock(gap.south(), Blocks.AIR);
                            }
                            walkTo(helper, tyrannosaurus, food);
                        })
                .thenWaitUntil(() -> {
                    helper.assertTrue(
                            relative(helper, tyrannosaurus).x > BANK_X + 3,
                            "the animal is not behind the wall");
                })
                .thenExecute(() -> {
                    // The top row is above the arena, which vanilla does not clear.
                    fillLine(helper, BANK_X, FLOOR_Y + 4, Blocks.AIR.defaultBlockState());
                })
                .thenSucceed();
    }

    /**
     * The end of a passage 3 blocks wide, with the feeder in a niche in the middle of its end wall.
     * The animal fills the passage, so its path node, the corner of its footprint, is one block
     * beside the spot in front of the feeder. The feeder walk asks for a way to that spot with no
     * tolerance. The body stands within a block of the feeder when the meal starts, although it
     * could eat from 2.5 blocks away: the meal does not cut the walk short.
     *
     * <p>The animal starts with its face to the feeder, as one that walked into the passage. It has
     * no room to turn round there: with its back to the feeder it would walk backward to it, and
     * the time of one walk ends before it is there.
     */
    public static void anAdultBrachiosaurusReachesAFeederInAOneWideAlcove(GameTestHelper helper) {
        setMorning(helper);
        BlockPos feeder = new BlockPos(MIDDLE_ROW, FLOOR_Y, 6);
        for (int up = 0; up < 4; up++) {
            for (int side = -2; side <= 2; side++) {
                helper.setBlock(feeder.offset(side, up, 0), Blocks.STONE);
            }
            for (int back = 1; back <= 12; back++) {
                helper.setBlock(feeder.offset(-2, up, back), Blocks.STONE);
                helper.setBlock(feeder.offset(2, up, back), Blocks.STONE);
            }
        }
        Meal.placeFeeder(helper, feeder, Items.WHEAT);
        Meal meal =
                new Meal(helper, EntityInit.BRACHIOSAURUS.get(), feeder.south(9), Direction.NORTH);
        GameTestSequence sequence = helper.startSequence();
        meal.walkToFeeder(sequence);
        sequence.thenExecute(
                        () -> {
                            double feederFace = helper.absolutePos(feeder.south()).getZ();
                            double gap = meal.animal().getBoundingBox().minZ - feederFace;
                            helper.assertTrue(
                                    gap >= 0 && gap <= 1, "the gap to the feeder is " + gap);
                            helper.assertTrue(
                                    EatFromMeatFeeder.inReach(
                                            meal.animal(), helper.absolutePos(feeder)),
                                    "the feeder is out of eating reach");
                        })
                .thenWaitUntil(meal::assertFed)
                .thenExecute(() -> helper.setBlock(feeder, Blocks.AIR))
                .thenSucceed();
    }

    // Meals: the walk must end in eating reach.

    public static void aTyrannosaurusEatsAtAnOpenFeederOnTwoSides(GameTestHelper helper) {
        eatsAtAnOpenFeederOnTwoSides(helper, EntityInit.TYRANNOSAURUS_REX.get(), Items.BEEF);
    }

    public static void aTriceratopsEatsAtAnOpenFeederOnTwoSides(GameTestHelper helper) {
        eatsAtAnOpenFeederOnTwoSides(helper, EntityInit.TRICERATOPS.get(), Items.WHEAT);
    }

    public static void aBrachiosaurusEatsAtAnOpenFeederOnTwoSides(GameTestHelper helper) {
        eatsAtAnOpenFeederOnTwoSides(helper, EntityInit.BRACHIOSAURUS.get(), Items.WHEAT);
    }

    /**
     * From the east and from the south: vanilla measures the way to the goal from the corner of the
     * body with the lowest x and z, so on these sides the body stops the farthest away. The hatch
     * is open and the animal knows the feeder before it is hungry; else a meat eater goes hunting.
     */
    private static void eatsAtAnOpenFeederOnTwoSides(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, Item food) {
        setMorning(helper);
        BlockPos pos = new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW);
        Meal.placeFeeder(helper, pos, food);
        GameTestSequence sequence = helper.startSequence();
        for (Direction side : List.of(Direction.EAST, Direction.SOUTH)) {
            Meal meal = new Meal(helper, type, pos.relative(side, MEAL_WALK_BLOCKS));
            meal.walkToFeeder(sequence);
            sequence.thenWaitUntil(meal::assertFed).thenExecute(meal::end);
        }
        sequence.thenExecute(() -> helper.setBlock(pos, Blocks.AIR)).thenSucceed();
    }

    /**
     * The walk to an item ends when the feet are two blocks from the item's block. The item lies at
     * the far side of its block and straight ahead, so the feet stay more than 2.5 blocks away. The
     * time limit is too short for a second chance: a stroll that ends nearer to the item.
     */
    public static void aTriceratopsEatsAnItemAfterAStraightWalk(GameTestHelper helper) {
        setMorning(helper);
        BlockPos block = new BlockPos(MIDDLE_ROW, FLOOR_Y, MIDDLE_ROW);
        Vec3 place = Vec3.atBottomCenterOf(block).subtract(0.45, 0, 0);
        ItemEntity item = helper.spawnItem(Items.WHEAT, place);
        item.setDeltaMovement(Vec3.ZERO);
        Meal meal = new Meal(helper, EntityInit.TRICERATOPS.get(), block.east(MEAL_WALK_BLOCKS));
        helper.startSequence()
                .thenExecute(meal::start)
                .thenExecuteAfter(STAND_TICKS, meal::makeHungry)
                .thenWaitUntil(meal::assertFed)
                .thenWaitUntil(() -> helper.assertFalse(item.isAlive(), "the item is still there"))
                .thenExecute(meal::end)
                .thenSucceed();
    }

    // Open doors.

    /** The hatchling goes through the free part of the doorway, beside the panel. */
    public static void aVelociraptorHatchlingWalksThroughAnOpenDoorWithNoOverlapWithThePanel(
            GameTestHelper helper) {
        walksThroughTheDoor(helper, walker(helper, EntityInit.VELOCIRAPTOR.get(), START, 0));
    }

    /**
     * The body of the adult is 0.67 wide, so in the middle of the block its side is 0.02 blocks
     * inside the panel. The free part is 0.81 wide.
     */
    public static void aVelociraptorDoesNotCatchOnTheDoorPanel(GameTestHelper helper) {
        walksThroughTheDoor(helper, walker(helper, EntityInit.VELOCIRAPTOR.get(), START, 1));
    }

    private static void walksThroughTheDoor(GameTestHelper helper, Dinosaur animal) {
        BlockPos door = placeDoorWall(helper, true);
        List<Double> crossings = new ArrayList<>();
        helper.onEachTick(() -> {
            assertClearOfDoor(helper, animal, door);
            Vec3 place = relative(helper, animal);
            if (Math.abs(place.x - (BANK_X + 0.5)) < 0.5) {
                crossings.add(place.z);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walkTo(helper, animal, door.east(4)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                relative(helper, animal).x > BANK_X + 2,
                                "the animal is not behind the door"))
                .thenExecute(() -> {
                    helper.assertFalse(crossings.isEmpty(), "no tick in the doorway");
                    for (double crossing : crossings) {
                        GrowthGameTests.assertNear(
                                helper, crossing, FREE_MIDDLE, 0.1, "z in the doorway");
                    }
                })
                .thenSucceed();
    }

    /**
     * The door closes with no block update, so vanilla does not plan again. The animal must walk to
     * the middle of the path node again, because its navigation reads the door in each tick. Later
     * it stands at its last place, where an animal keeps its heading, so its aim may lie a little
     * beside the middle. The aim at the door would lie 0.094 beside it, so less than half of that
     * tells the two apart.
     */
    public static void aDoorThatClosesTwoBlocksAheadDropsTheAim(GameTestHelper helper) {
        BlockPos door = placeDoorWall(helper, true);
        Dinosaur hatchling = walker(helper, EntityInit.VELOCIRAPTOR.get(), START, 0);
        helper.onEachTick(() -> assertClearOfDoor(helper, hatchling, door));
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> walkTo(helper, hatchling, door.east(4)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                relative(helper, hatchling).x > BANK_X + 0.5 - 2,
                                "the animal is not 2 blocks before the door"))
                .thenExecute(() -> {
                    assertAimsAt(helper, hatchling, FREE_MIDDLE);
                    setDoor(helper, door, false, Block.UPDATE_KNOWN_SHAPE);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    hatchling.getNavigation().isInProgress(), "the path is gone");
                            assertAimsAt(helper, hatchling, MIDDLE_ROW + 0.5);
                        })
                .thenExecuteFor(
                        TO_DOOR_TICKS,
                        () -> assertAimsAt(helper, hatchling, MIDDLE_ROW + 0.5, 0.04))
                .thenExecute(() -> {
                    helper.assertTrue(
                            relative(helper, hatchling).x > BANK_X - 1,
                            "the animal has not come to the door");
                    assertBelowBank(helper, hatchling);
                })
                .thenSucceed();
    }

    /** Dinosaurs open no door. */
    public static void aClosedDoorGivesNoPath(GameTestHelper helper) {
        BlockPos door = placeDoorWall(helper, false);
        Dinosaur hatchling = walker(helper, EntityInit.VELOCIRAPTOR.get(), START, 0);
        helper.startSequence()
                .thenExecuteAfter(STAND_TICKS, () -> assertNoWay(helper, hatchling, door.east(4)))
                .thenExecuteAfter(NO_WAY_TICKS, () -> assertBelowBank(helper, hatchling))
                .thenSucceed();
    }

    // The drop limits.

    /** A fall of 6 costs 3 points, whatever the armour is. */
    public static void aHunterGoesDownASixBlockEdge(GameTestHelper helper) {
        setMorning(helper);
        placeEdge(helper, 6, Blocks.STONE.defaultBlockState());
        GameTestSequence sequence = helper.startSequence();
        goesDownSixBlocks(helper, sequence, EntityInit.VELOCIRAPTOR.get(), 32);
        goesDownSixBlocks(helper, sequence, EntityInit.DILOPHOSAURUS.get(), 37);
        goesDownSixBlocks(helper, sequence, EntityInit.TYRANNOSAURUS_REX.get(), 152);
        sequence.thenExecute(() -> placeEdge(helper, 6, Blocks.AIR.defaultBlockState()))
                .thenSucceed();
    }

    private static void goesDownSixBlocks(
            GameTestHelper helper,
            GameTestSequence sequence,
            EntityType<? extends Dinosaur> type,
            double healthAfter) {
        Hunt hunt = new Hunt(helper, type, 6);
        sequence.thenExecute(hunt::start)
                .thenWaitUntil(() -> {
                    hunt.assertInTime();
                    assertHeight(helper, hunt.hunter(), FLOOR_Y);
                    helper.assertTrue(hunt.hunter().onGround(), "it still falls");
                })
                .thenExecute(() -> {
                    GrowthGameTests.assertNear(
                            helper,
                            hunt.hunter().getHealth(),
                            healthAfter,
                            TOLERANCE,
                            "the health at the landing of " + type);
                    hunt.end();
                });
    }

    /**
     * One block more than the limit: the hunter stays, however healthy it is. It must also not walk
     * over the edge in a turn, so the test looks at its height in each tick.
     */
    public static void aHunterStaysOnASevenBlockEdge(GameTestHelper helper) {
        setMorning(helper);
        placeEdge(helper, 7, Blocks.STONE.defaultBlockState());
        GameTestSequence sequence = helper.startSequence();
        staysOnSevenBlocks(helper, sequence, EntityInit.VELOCIRAPTOR.get());
        staysOnSevenBlocks(helper, sequence, EntityInit.DILOPHOSAURUS.get());
        staysOnSevenBlocks(helper, sequence, EntityInit.TYRANNOSAURUS_REX.get());
        sequence.thenExecute(() -> placeEdge(helper, 7, Blocks.AIR.defaultBlockState()))
                .thenSucceed();
    }

    private static void staysOnSevenBlocks(
            GameTestHelper helper, GameTestSequence sequence, EntityType<? extends Dinosaur> type) {
        Hunt hunt = new Hunt(helper, type, 7);
        sequence.thenExecute(hunt::start)
                .thenExecuteFor(
                        EDGE_TICKS,
                        () -> {
                            assertNoDropOver(helper, hunt.hunter().getNavigation().getPath(), 6);
                            assertHeight(helper, hunt.hunter(), FLOOR_Y + 7);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            hunt.hunter().getTarget() == hunt.prey(), type + " lost its target");
                    GrowthGameTests.assertUnhurt(
                            helper, hunt.hunter(), hunt.hunter().getMaxHealth());
                    hunt.end();
                });
    }

    /**
     * The prey runs to and fro below the edge, so the hunter turns again and again on top of it.
     * The way does not lead down to the prey.
     */
    public static void aHunterStaysOnTheEdgeWhileItsPreyRunsAlongIt(GameTestHelper helper) {
        setMorning(helper);
        placeEdge(helper, 7, Blocks.STONE.defaultBlockState());
        GameTestSequence sequence = helper.startSequence();
        for (EntityType<? extends Dinosaur> type : hunters()) {
            Hunt hunt = new Hunt(helper, type, 7);
            int[] tick = new int[1];
            sequence.thenExecute(hunt::start)
                    .thenExecuteFor(
                            EDGE_TICKS,
                            () -> {
                                double way = (tick[0]++ * PREY_STEP) % (2 * EDGE_RUN_BLOCKS);
                                double z = EDGE_FIRST_Z + Math.min(way, 2 * EDGE_RUN_BLOCKS - way);
                                Vec3 place = new Vec3(EDGE_LAST_X + 2.5, FLOOR_Y, z);
                                hunt.prey().setPos(helper.absoluteVec(place));
                                assertHeight(helper, hunt.hunter(), FLOOR_Y + 7);
                            })
                    .thenExecute(hunt::end);
        }
        sequence.thenExecute(() -> placeEdge(helper, 7, Blocks.AIR.defaultBlockState()))
                .thenSucceed();
    }

    static List<EntityType<? extends Dinosaur>> hunters() {
        return List.of(
                EntityInit.VELOCIRAPTOR.get(),
                EntityInit.DILOPHOSAURUS.get(),
                EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** A calm animal goes down 3 blocks at most, also with a walk target below. */
    public static void aCalmAnimalStaysOnAFourBlockEdge(GameTestHelper helper) {
        setMorning(helper);
        placeEdge(helper, 4, Blocks.STONE.defaultBlockState());
        Dinosaur calm = onEdge(helper, EntityInit.VELOCIRAPTOR.get(), 4);
        helper.onEachTick(() -> wantsToGoBelow(helper, calm));
        helper.startSequence()
                .thenExecuteFor(
                        EDGE_TICKS,
                        () -> assertNoDropOver(helper, calm.getNavigation().getPath(), 3))
                .thenExecute(() -> assertHeight(helper, calm, FLOOR_Y + 4))
                .thenSucceed();
    }

    /** Vanilla's safe fall. */
    public static void aCalmAnimalGoesDownThreeBlocksUnhurt(GameTestHelper helper) {
        setMorning(helper);
        placeEdge(helper, 3, Blocks.STONE.defaultBlockState());
        Dinosaur calm = onEdge(helper, EntityInit.VELOCIRAPTOR.get(), 3);
        helper.onEachTick(() -> wantsToGoBelow(helper, calm));
        helper.startSequence()
                .thenWaitUntil(() -> {
                    assertHeight(helper, calm, FLOOR_Y);
                    helper.assertTrue(calm.onGround(), "it still falls");
                })
                .thenExecuteAfter(STAND_TICKS, () -> GrowthGameTests.assertUnhurt(helper, calm, 35))
                .thenSucceed();
    }

    /** On normal difficulty, for a Velociraptor with 35 health points. */
    public static void theDropLimitFollowsTheHealthOfTheHunter(GameTestHelper helper) {
        Dinosaur hunter = GrowthGameTests.spawn(helper, EntityInit.VELOCIRAPTOR.get(), START, 1);
        helper.assertValueEqual(hunter.getMaxFallDistance(), 3, "the limit with no target");
        BrainUtil.setTargetOfEntity(hunter, spawnPrey(helper));
        float[] health = {35, 17, 16, 11};
        int[] limits = {6, 4, 3, 3};
        for (int i = 0; i < health.length; i++) {
            hunter.setHealth(health[i]);
            helper.assertValueEqual(
                    hunter.getMaxFallDistance(), limits[i], "the limit at health " + health[i]);
        }
        helper.succeed();
    }

    /** The wound and the search are in one tick, because the animal heals. */
    public static void aWoundedHunterPlansNoPathOverAFourBlockEdge(GameTestHelper helper) {
        placeEdge(helper, 4, Blocks.STONE.defaultBlockState());
        Dinosaur hunter = onEdge(helper, EntityInit.VELOCIRAPTOR.get(), 4);
        hunter.removeFreeWill();
        helper.startSequence()
                .thenExecuteAfter(
                        STAND_TICKS,
                        () -> {
                            BrainUtil.setTargetOfEntity(hunter, spawnPrey(helper));
                            BlockPos below = helper.absolutePos(BELOW_EDGE);
                            Path healthy = hunter.getNavigation().createPath(below, 1);
                            helper.assertTrue(
                                    healthy != null && healthy.canReach(),
                                    "a healthy hunter finds no way down 4 blocks");

                            hunter.setHealth(11);
                            Path wounded = hunter.getNavigation().createPath(below, 1);
                            helper.assertTrue(wounded != null, "no path at all");
                            helper.assertFalse(wounded.canReach(), "a wounded hunter goes down");
                            assertNoDropOver(helper, wounded, 3);
                        })
                .thenSucceed();
    }

    /** One hunter on top of an edge and its prey, a pig that stands still, below it. */
    private static final class Hunt {
        private final GameTestHelper helper;
        private final EntityType<? extends Dinosaur> type;
        private final int height;
        private @Nullable Dinosaur hunter;
        private @Nullable Pig prey;
        private long startTick;

        Hunt(GameTestHelper helper, EntityType<? extends Dinosaur> type, int height) {
            this.helper = helper;
            this.type = type;
            this.height = height;
        }

        void start() {
            this.hunter = onEdge(this.helper, this.type, this.height);
            this.prey = spawnPrey(this.helper);
            BrainUtil.setTargetOfEntity(this.hunter, this.prey);
            this.startTick = this.helper.getTick();
        }

        void end() {
            this.hunter.discard();
            this.prey.discard();
        }

        void assertInTime() {
            if (this.helper.getTick() - this.startTick > EDGE_TICKS) {
                this.helper.fail(
                        this.type
                                + " is not down after "
                                + EDGE_TICKS
                                + " ticks, at "
                                + relative(this.helper, this.hunter));
            }
        }

        Dinosaur hunter() {
            return this.hunter;
        }

        Pig prey() {
            return this.prey;
        }
    }

    private static Pig spawnPrey(GameTestHelper helper) {
        Pig pig = helper.spawn(EntityTypes.PIG, BELOW_EDGE);
        pig.setNoAi(true);
        return pig;
    }

    /** An adult with its own brain on top of the edge. */
    private static Dinosaur onEdge(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, int height) {
        BlockPos top = new BlockPos(EDGE_FIRST_X + 2, FLOOR_Y + height, MIDDLE_ROW);
        Dinosaur animal = GrowthGameTests.spawn(helper, type, top, 1);
        animal.setNoAi(false);
        return animal;
    }

    /** Fills the block of the edge tests, or takes it away: its top is above the arena. */
    private static void placeEdge(GameTestHelper helper, int height, BlockState state) {
        for (int x = EDGE_FIRST_X; x <= EDGE_LAST_X; x++) {
            for (int z = EDGE_FIRST_Z; z <= EDGE_LAST_Z; z++) {
                for (int up = 0; up < height; up++) {
                    helper.setBlock(new BlockPos(x, FLOOR_Y + up, z), state);
                }
            }
        }
    }

    private static void wantsToGoBelow(GameTestHelper helper, Dinosaur animal) {
        BlockPos below = helper.absolutePos(BELOW_EDGE);
        BrainUtil.setMemory(animal, MemoryModuleType.WALK_TARGET, new WalkTarget(below, 1, 1));
    }

    private static void assertNoDropOver(GameTestHelper helper, @Nullable Path path, int limit) {
        for (int i = 1; path != null && i < path.getNodeCount(); i++) {
            int drop = path.getNode(i - 1).y - path.getNode(i).y;
            helper.assertTrue(drop <= limit, "the path goes down " + drop + " blocks");
        }
    }

    // Blocks.

    /** Sets a line of blocks from one side wall of the arena to the other. */
    static void fillLine(GameTestHelper helper, int x, int y, BlockState state) {
        for (int z = FIRST_ROW; z <= LAST_ROW; z++) {
            helper.setBlock(new BlockPos(x, y, z), state);
        }
    }

    /** Sets a bank of stone from {@link #BANK_X} to the far wall of the arena. */
    private static void fillBank(GameTestHelper helper, int height) {
        for (int x = BANK_X; x <= LAST_ROW; x++) {
            for (int up = 0; up < height; up++) {
                fillLine(helper, x, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
            }
        }
    }

    /** Sets a bank of two blocks and a bottom slab. */
    private static void fillSlabBank(GameTestHelper helper) {
        fillBank(helper, 2);
        for (int x = BANK_X; x <= LAST_ROW; x++) {
            fillLine(helper, x, FLOOR_Y + 2, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        }
    }

    /**
     * Sets a wall 2 blocks high across the arena with a door in it; returns the place of the door.
     */
    private static BlockPos placeDoorWall(GameTestHelper helper, boolean isOpen) {
        for (int up = 0; up < 2; up++) {
            fillLine(helper, BANK_X, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
        }
        BlockPos door = new BlockPos(BANK_X, FLOOR_Y, MIDDLE_ROW);
        setDoor(helper, door, isOpen, Block.UPDATE_ALL | Block.UPDATE_KNOWN_SHAPE);
        return door;
    }

    /**
     * Sets both halves of a door that faces east; when it is open, its panel is on the north side.
     */
    private static void setDoor(GameTestHelper helper, BlockPos pos, boolean isOpen, int flags) {
        BlockState lower =
                Blocks.OAK_DOOR
                        .defaultBlockState()
                        .setValue(DoorBlock.FACING, Direction.EAST)
                        .setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                        .setValue(DoorBlock.OPEN, isOpen);
        BlockPos place = helper.absolutePos(pos);
        helper.getLevel().setBlock(place, lower, flags);
        BlockState upper = lower.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER);
        helper.getLevel().setBlock(place.above(), upper, flags);
    }

    // Animals.

    /**
     * Sets the clock to the morning, because a sleeping animal does not walk. The clock is the one
     * of the world, so each test that calls this has an environment of its own that puts it back.
     */
    static void setMorning(GameTestHelper helper) {
        HerdGameTests.requireClockChangeAllowed(helper);
        HerdGameTests.removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING);
    }

    /** An animal with no behaviours: it goes only where its navigation is sent. */
    static Dinosaur walker(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos pos,
            double fraction) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, pos, fraction);
        animal.setNoAi(false);
        animal.removeFreeWill();
        return animal;
    }

    /** Sends the animal to a goal and checks that its path gets there. */
    private static void walkTo(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Path path = findPath(helper, animal, goal);
        helper.assertTrue(path.canReach(), "no way to " + goal + ", only to " + end(helper, path));
    }

    /** Sends the animal to a goal and checks that its path does not get there. */
    private static Path assertNoWay(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Path path = findPath(helper, animal, goal);
        helper.assertFalse(path.canReach(), "there is a way to " + goal);
        return path;
    }

    /** Asks for a new path, as a need walk does with a tolerance of 0, and walks on it. */
    static Path findPath(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        animal.getNavigation().stop();
        Path path = animal.getNavigation().createPath(helper.absolutePos(goal), 0);
        helper.assertTrue(path != null, "the animal cannot plan a path now");
        animal.getNavigation().moveTo(path, 1);
        return path;
    }

    private static BlockPos end(GameTestHelper helper, Path path) {
        return helper.relativePos(path.getEndNode().asBlockPos());
    }

    static Vec3 relative(GameTestHelper helper, Dinosaur animal) {
        return helper.relativeVec(animal.position());
    }

    // Checks.

    private static void assertHeight(GameTestHelper helper, Dinosaur animal, double height) {
        GrowthGameTests.assertNear(
                helper, relative(helper, animal).y, height, TOLERANCE, "the height of the feet");
    }

    /**
     * Whether the animal is within one block of the middle of a block in x, at the given height.
     */
    private static void assertStandsAt(
            GameTestHelper helper, Dinosaur animal, int blockX, double height) {
        assertHeight(helper, animal, height);
        GrowthGameTests.assertNear(helper, relative(helper, animal).x, blockX + 0.5, 1, "x");
    }

    /** Whether the animal is on the ground before the bank or the wall, with its whole body. */
    private static void assertBelowBank(GameTestHelper helper, Dinosaur animal) {
        assertHeight(helper, animal, FLOOR_Y);
        AABB body = animal.getBoundingBox();
        double front = helper.relativeVec(new Vec3(body.maxX, body.minY, body.minZ)).x;
        helper.assertTrue(front <= BANK_X + TOLERANCE, "the front of the body is at x " + front);
    }

    private static void assertClearOfDoor(GameTestHelper helper, Dinosaur animal, BlockPos door) {
        AABB body = animal.getBoundingBox().deflate(1.0E-5);
        BlockPos place = helper.absolutePos(door);
        VoxelShape panel =
                helper.getLevel().getBlockState(place).getCollisionShape(helper.getLevel(), place);
        boolean isClear =
                panel.move(place).toAabbs().stream().noneMatch(part -> part.intersects(body));
        helper.assertTrue(isClear, "the body overlaps the door panel");
    }

    /** Checks the line on which the move control walks: the z of the place that it walks to. */
    private static void assertAimsAt(GameTestHelper helper, Dinosaur animal, double z) {
        assertAimsAt(helper, animal, z, TOLERANCE);
    }

    private static void assertAimsAt(
            GameTestHelper helper, Dinosaur animal, double z, double tolerance) {
        MoveControl<?> control = animal.getMoveControl();
        Vec3 wanted =
                helper.relativeVec(
                        new Vec3(control.getWantedX(), control.getWantedY(), control.getWantedZ()));
        GrowthGameTests.assertNear(helper, wanted.z, z, tolerance, "z of the place it walks to");
    }
}
