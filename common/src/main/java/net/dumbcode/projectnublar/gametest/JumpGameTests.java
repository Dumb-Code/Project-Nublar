package net.dumbcode.projectnublar.gametest;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.dumbcode.projectnublar.block.ElectricFencePostBlock;
import net.dumbcode.projectnublar.entity.dinosaur.BodyMass;
import net.dumbcode.projectnublar.entity.dinosaur.DinoMoveControl;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the two-block jump (F2.1, D754). Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>Each route is walked: a test looks at where the animal is, and {@link Jumps} counts the jumps
 * that started. A ledge or a fence goes from one side of the arena to the other, so there is no way
 * round it. In most tests the animal has no behaviours and goes only where the test sends it. The
 * tests of a meal and of the paddock run the animal's own brain.
 */
public final class JumpGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int MIDDLE = LandPathGameTests.MIDDLE_ROW;
    private static final int LAST = 22;

    /** The column of a fence, and the first column of a ledge. */
    private static final int LINE_X = LandPathGameTests.BANK_X;

    private static final BlockPos START = LandPathGameTests.START;

    /** The goal behind a fence, and on a ledge. */
    private static final BlockPos BEHIND = new BlockPos(LINE_X + 6, FLOOR_Y, MIDDLE);

    private static final BlockPos ON_LEDGE = BEHIND.above(2);

    /** The growth of an animal of 0.7 of its adult size. */
    static final double SEVEN_TENTHS = 0.6691;

    private static final double TOLERANCE = 0.01;

    /**
     * The height of the feet after each tick of a jump onto a 2-block ledge: vanilla's free flight
     * from a launch speed of 0.583.
     */
    private static final double[] FLIGHT = {
        0.583, 1.075, 1.480, 1.798, 2.031, 2.181, 2.250, 2.239, 2.150, 2.0
    };

    /** The ticks of {@link #FLIGHT} before the feet are above the ledge. */
    private static final int RISE_TICKS = 5;

    /** The paddock: the lines of its fence, on each axis. */
    private static final int PEN_FIRST = 8;

    private static final int PEN_LAST = 15;
    private static final BlockPos FIRST_POST = new BlockPos(PEN_FIRST, FLOOR_Y, PEN_FIRST);
    private static final BlockPos IN_PEN = new BlockPos(11, FLOOR_Y, 11);
    private static final BlockPos OUTSIDE = new BlockPos(20, FLOOR_Y, 11);
    private static final int LEVEL_PEN_TICKS = 800;

    /** The top of a Low Security fence above the ground, in blocks. */
    private static final double LOW_FENCE_TOP = 2.76;

    /** How often an animal in the paddock wants to go out again. */
    private static final int WANT_TICKS = 100;

    private JumpGameTests() {
        throw new AssertionError("No JumpGameTests instances");
    }

    // Ledges.

    public static void anAdultVelociraptorReachesFoodOnATwoBlockLedgeWithNoRamp(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        setLedge(helper, LINE_X, 2);
        Meal.placeFeeder(helper, ON_LEDGE, Items.BEEF);
        eatsAfterAJump(helper, helper.startSequence(), EntityInit.VELOCIRAPTOR.get())
                .thenExecute(() -> helper.setBlock(ON_LEDGE, Blocks.AIR))
                .thenSucceed();
    }

    /** The ledge is free, but the head of a jumper would hit the roof before it. */
    public static void aLedgeUnderALowRoofGivesNoLaunch(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            assertWay(helper, raptor, ON_LEDGE);
                            fill(
                                    helper,
                                    1,
                                    LINE_X - 1,
                                    FLOOR_Y + 3,
                                    Blocks.STONE.defaultBlockState());
                        })
                .thenExecuteAfter(
                        LandPathGameTests.NO_WAY_TICKS,
                        () -> {
                            jumps.assertCount(0);
                            helper.assertTrue(
                                    place(helper, raptor).x < LINE_X, "it is on the ledge");
                            assertNoWay(helper, raptor, ON_LEDGE);
                            fill(
                                    helper,
                                    1,
                                    LINE_X - 1,
                                    FLOOR_Y + 3,
                                    Blocks.AIR.defaultBlockState());
                            assertWay(helper, raptor, ON_LEDGE);
                        })
                .thenWaitUntil(() -> assertAt(helper, raptor, ON_LEDGE))
                .thenExecute(() -> jumps.assertCount(1))
                .thenSucceed();
    }

    /** The place of the body after each tick, against numbers worked out by hand. */
    public static void theFlightFollowsThePlanBoxesWithinAHundredthOfABlock(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, ON_LEDGE))
                .thenWaitUntil(() -> assertAt(helper, raptor, ON_LEDGE))
                .thenExecute(() -> {
                    jumps.assertCount(1);
                    List<Vec3> flight = jumps.flight();
                    helper.assertValueEqual(
                            flight.size(), FLIGHT.length + 1, "places of the flight");
                    Vec3 start = flight.getFirst();
                    Vec3 end = new Vec3(LINE_X + 0.5, FLOOR_Y + 2, Math.floor(start.z) + 0.5);
                    for (int tick = 1; tick < flight.size(); tick++) {
                        double share = Math.max(0, (tick - RISE_TICKS) / 5.0);
                        Vec3 plan =
                                new Vec3(
                                        start.x + (end.x - start.x) * share,
                                        FLOOR_Y + FLIGHT[tick - 1],
                                        start.z + (end.z - start.z) * share);
                        helper.assertTrue(
                                flight.get(tick).closerThan(plan, TOLERANCE),
                                "after tick "
                                        + tick
                                        + " it is at "
                                        + flight.get(tick)
                                        + " and not at "
                                        + plan);
                    }
                })
                .thenSucceed();
    }

    /**
     * Its walk ends while it is in the air, so it stands where the jump ends. Before, it took up
     * the speed of the flight again and walked on.
     */
    public static void aJumpWhoseWalkHasEndedEndsInAStand(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        Vec3[] landing = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, ON_LEDGE))
                .thenWaitUntil(jumps::assertJumping)
                .thenExecute(() -> raptor.getNavigation().stop())
                .thenWaitUntil(() -> {
                    jumps.assertNotJumping();
                    landing[0] = place(helper, raptor);
                    helper.assertTrue(landing[0].x > LINE_X, "it landed at " + landing[0]);
                })
                .thenExecuteFor(
                        5,
                        () -> {
                            double blocks = place(helper, raptor).distanceTo(landing[0]);
                            helper.assertTrue(
                                    raptor.zza <= 0 && blocks < 0.02,
                                    "it goes on for " + blocks + " blocks after its landing");
                        })
                .thenSucceed();
    }

    public static void aGallimimusHatchlingDoesNotJumpATwoBlockRise(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        staysBefore(helper, 0, ON_LEDGE);
    }

    /** Three ledges, each one block deep, so the next take-off is where the jump before ended. */
    public static void atMostOneJumpPerTenTicks(GameTestHelper helper) {
        jumpsUpThreeLedges(helper, 10);
    }

    /** The same with a gap of 60 ticks in the config, more than the 10 ticks of a flight. */
    public static void aLongJumpGapInTheConfigHoldsTheNextJump(GameTestHelper helper) {
        jumpsUpThreeLedges(helper, 60);
    }

    private static void jumpsUpThreeLedges(GameTestHelper helper, int gapTicks) {
        for (int i = 0; i < 3; i++) {
            for (int up = 0; up < 2; up++) {
                fill(
                        helper,
                        LINE_X + i,
                        LAST,
                        FLOOR_Y + 2 * i + up,
                        Blocks.STONE.defaultBlockState());
            }
        }
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        BlockPos top = BEHIND.above(6);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, top))
                .thenWaitUntil(() -> assertAt(helper, raptor, top))
                .thenExecute(() -> {
                    jumps.assertCount(3);
                    for (int i = 1; i < jumps.starts.size(); i++) {
                        long gap = jumps.starts.get(i) - jumps.starts.get(i - 1);
                        helper.assertTrue(gap >= gapTicks, "a jump after " + gap + " ticks");
                    }
                })
                .thenSucceed();
    }

    // Vanilla fences.

    public static void anAdultVelociraptorAndAnAdultGallimimusJumpAnOakFenceToReachFood(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        fill(helper, LINE_X, LINE_X, FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState());
        GameTestSequence sequence = helper.startSequence();
        sequence.thenExecute(() -> Meal.placeFeeder(helper, BEHIND, Items.BEEF));
        eatsAfterAJump(helper, sequence, EntityInit.VELOCIRAPTOR.get());
        sequence.thenExecute(() -> {
            helper.setBlock(BEHIND, Blocks.AIR);
            Meal.placeFeeder(helper, BEHIND, Items.WHEAT);
        });
        eatsAfterAJump(helper, sequence, EntityInit.GALLIMIMUS.get())
                .thenExecute(() -> helper.setBlock(BEHIND, Blocks.AIR))
                .thenSucceed();
    }

    /**
     * The ground on both sides of the gap is 4 blocks higher than in it, so nobody goes down. Over
     * the gap leads a wall 5 blocks long and one wide, with its top 1.5 above the ground. There is
     * no place to land behind its first block, so the only way is along its top.
     */
    public static void aVelociraptorJumpsOntoAWallAndWalksAlongItToItsGoal(GameTestHelper helper) {
        int ground = FLOOR_Y + 4;
        int lastWall = LINE_X + 4;
        for (int up = 0; up < 4; up++) {
            fill(helper, 1, LINE_X - 1, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
            fill(helper, lastWall + 1, LAST, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
        }
        // The wall is above the arena, which vanilla does not clear.
        helper.runBeforeTestEnd(() -> setWall(helper, ground, lastWall, Blocks.AIR));
        setWall(helper, ground, lastWall, Blocks.COBBLESTONE_WALL);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), START.above(4), 1);
        Jumps jumps = new Jumps(helper, raptor);
        Set<Integer> columnsOnWall = new HashSet<>();
        helper.onEachTick(() -> {
            Vec3 place = place(helper, raptor);
            if (raptor.onGround() && Math.abs(place.y - (ground + 1.5)) < TOLERANCE) {
                columnsOnWall.add((int) Math.floor(place.x));
            }
        });
        BlockPos goal = BEHIND.above(4);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, goal))
                .thenWaitUntil(() -> assertAt(helper, raptor, goal))
                .thenExecute(() -> {
                    jumps.assertCount(1);
                    helper.assertTrue(
                            columnsOnWall.containsAll(List.of(12, 13, 14, 15, 16)),
                            "it was on the wall at x " + columnsOnWall);
                })
                .thenSucceed();
    }

    private static void setWall(GameTestHelper helper, int y, int lastX, Block block) {
        for (int x = LINE_X; x <= lastX; x++) {
            helper.setBlock(new BlockPos(x, y, MIDDLE), block);
        }
    }

    public static void aGallimimusAtSizeRatioSevenTenthsDoesNotJumpAnOakFence(
            GameTestHelper helper) {
        fill(helper, LINE_X, LINE_X, FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState());
        staysBefore(helper, SEVEN_TENTHS, BEHIND);
    }

    /**
     * The ground goes up and down by a block, and a wall 2 high beside the only place to jump
     * leaves 2 columns free. Four adults jump there one after the other, each to a goal of its own:
     * nobody jumps onto one that stands behind the fence. Right before the fence the ground is
     * level: no trunk can turn into the line of the jump between two steps.
     */
    public static void fourAnimalsJumpAtOneNarrowPlaceOnUnevenGround(GameTestHelper helper) {
        fill(helper, START.getX() - 1, START.getX() - 1, FLOOR_Y, Blocks.STONE.defaultBlockState());
        for (int x = LINE_X + 1; x <= LAST; x += 3) {
            fill(helper, x, x, FLOOR_Y, Blocks.STONE.defaultBlockState());
        }
        for (int up = 0; up < 4; up++) {
            fill(helper, LINE_X, LINE_X, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
        }
        for (int z = MIDDLE; z <= MIDDLE + 1; z++) {
            for (int up = 0; up < 4; up++) {
                BlockState state =
                        up == 0
                                ? Blocks.OAK_FENCE.defaultBlockState()
                                : Blocks.AIR.defaultBlockState();
                helper.setBlock(new BlockPos(LINE_X, FLOOR_Y + up, z), state);
            }
        }
        List<Dinosaur> animals = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            EntityType<? extends Dinosaur> type =
                    i % 2 == 0 ? EntityInit.VELOCIRAPTOR.get() : EntityInit.GALLIMIMUS.get();
            animals.add(walker(helper, type, new BlockPos(3, FLOOR_Y, MIDDLE - 5 + 3 * i), 1));
        }
        List<Jumps> jumps = animals.stream().map(animal -> new Jumps(helper, animal)).toList();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            for (int i = 0; i < animals.size(); i++) {
                                BlockPos goal = BEHIND.offset(0, 0, 4 * i - 6);
                                assertWay(helper, animals.get(i), goal);
                            }
                        })
                .thenWaitUntil(() -> {
                    for (Dinosaur animal : animals) {
                        double x = place(helper, animal).x;
                        helper.assertTrue(x > LINE_X + 1, animal + " is still at x " + x);
                    }
                })
                .thenExecute(() -> jumps.forEach(Jumps::assertJumped))
                .thenSucceed();
    }

    /** The step down ends where the jump starts, and there is one column to jump through. */
    public static void aVelociraptorThatStepsDownToItsTakeOffPlaceJumpsFromThere(
            GameTestHelper helper) {
        fill(helper, 1, LINE_X - 2, FLOOR_Y, Blocks.STONE.defaultBlockState());
        setNarrowFence(helper);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), START.above(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, BEHIND))
                .thenWaitUntil(() -> assertAt(helper, raptor, BEHIND))
                .thenExecute(() -> jumps.assertCount(1))
                .thenSucceed();
    }

    /**
     * The ground goes up by a block at two places before the fence, and there is one column to jump
     * through. The animal comes from beside it, takes the steps at a slant and straight on, and
     * turns into its line behind them.
     */
    public static void aVelociraptorJumpsFromTheTopOfASteppedSlope(GameTestHelper helper) {
        fill(helper, LINE_X - 5, LAST, FLOOR_Y, Blocks.STONE.defaultBlockState());
        fill(helper, LINE_X - 3, LAST, FLOOR_Y + 1, Blocks.STONE.defaultBlockState());
        setNarrowFence(helper, FLOOR_Y + 2);
        BlockPos beside = new BlockPos(START.getX(), FLOOR_Y, MIDDLE - 4);
        BlockPos goal = BEHIND.above(2);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), beside, 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, goal))
                .thenWaitUntil(() -> assertAt(helper, raptor, goal))
                .thenExecute(() -> jumps.assertCount(1))
                .thenSucceed();
    }

    /** The water behind the fence is 1 block deep, so the animal wades there. */
    public static void aJumpThatLandsInWaterEndsItsOperationInThatTick(GameTestHelper helper) {
        fill(helper, LINE_X, LINE_X, FLOOR_Y, Blocks.OAK_FENCE.defaultBlockState());
        WaterPathGameTests.fillWater(helper, LINE_X + 1, LAST, 1, LAST, 1);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        BlockPos goal = BEHIND.below();
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, goal))
                .thenWaitUntil(
                        () -> helper.assertTrue(jumps.starts.size() == 1, "it does not jump"))
                .thenWaitUntil(jumps::assertEnded)
                .thenExecute(() -> {
                    List<Vec3> flight = jumps.flight();
                    double last = flight.getLast().y;
                    double before = flight.get(flight.size() - 2).y;
                    helper.assertTrue(
                            before >= FLOOR_Y && last < FLOOR_Y && last > FLOOR_Y - 1,
                            "the jump ended at " + last + " after " + before);
                })
                .thenWaitUntil(() -> assertAt(helper, raptor, goal))
                .thenExecute(() -> WaterPathGameTests.end(helper, raptor))
                .thenSucceed();
    }

    /**
     * The water comes when the feet are 0.58 blocks up, round the top of the animal. The next step
     * brings the feet to 1.075 with the body in the water, and the jump would go on to 2.25.
     */
    public static void aJumpEndsInTheTickInWhichTheBodyRisesIntoWater(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        BlockPos overHead = new BlockPos(LINE_X - 1, FLOOR_Y + 2, MIDDLE);
        helper.runBeforeTestEnd(() -> setStill(helper, overHead, Blocks.AIR));
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, ON_LEDGE))
                .thenWaitUntil(jumps::assertJumping)
                .thenExecute(() -> setStill(helper, overHead, Blocks.WATER))
                .thenExecuteAfter(
                        1,
                        () -> {
                            jumps.assertNotJumping();
                            double feet = place(helper, raptor).y - FLOOR_Y;
                            helper.assertTrue(
                                    Math.abs(feet - 1.075) < TOLERANCE, "it stopped at " + feet);
                        })
                .thenSucceed();
    }

    /** The body stays 0.16 blocks away from the water on both sides of its way. */
    public static void aJumpBesideWaterGoesOn(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        helper.runBeforeTestEnd(() -> setWaterBesideTheJump(helper, Blocks.AIR));
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, ON_LEDGE))
                .thenWaitUntil(jumps::assertJumping)
                .thenExecute(() -> setWaterBesideTheJump(helper, Blocks.WATER))
                .thenWaitUntil(jumps::assertNotJumping)
                .thenExecute(() -> {
                    double feet = place(helper, raptor).y - FLOOR_Y;
                    helper.assertTrue(Math.abs(feet - 2) < TOLERANCE, "it landed at " + feet);
                })
                .thenSucceed();
    }

    /** From the ground to two blocks over the ledge, at the take-off place and at the landing. */
    private static void setWaterBesideTheJump(GameTestHelper helper, Block block) {
        for (int z : new int[] {MIDDLE - 1, MIDDLE + 1}) {
            for (int up = 0; up < 5; up++) {
                setStill(helper, new BlockPos(LINE_X - 1, FLOOR_Y + up, z), block);
                if (up >= 2) {
                    setStill(helper, new BlockPos(LINE_X, FLOOR_Y + up, z), block);
                }
            }
        }
    }

    /** Sets a block with no update, so water does not flow. */
    private static void setStill(GameTestHelper helper, BlockPos pos, Block block) {
        int flags =
                Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ALL_SIDEEFFECTS;
        helper.getLevel().setBlock(helper.absolutePos(pos), block.defaultBlockState(), flags);
    }

    // Jumps that fail or cannot start.

    /** The push moves the body 0.3 blocks to the side. The animal then finds its way up again. */
    public static void aJumpEndsWhenTheBodyIsPushedOffItsPlan(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, ON_LEDGE))
                .thenWaitUntil(jumps::assertJumping)
                .thenExecute(() -> raptor.setPos(raptor.position().add(0, 0, 0.3)))
                .thenExecuteAfter(1, jumps::assertNotJumping)
                .thenWaitUntil(() -> assertAt(helper, raptor, ON_LEDGE))
                .thenSucceed();
    }

    /**
     * There is one place to jump from, and the first two jumps are stopped right after the launch.
     * The test sends the animal on its way again and again.
     */
    public static void anAnimalWaitsAHundredTicksAfterAJumpThatFailed(GameTestHelper helper) {
        setNarrowFence(helper);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        BlockPos takeOff = new BlockPos(LINE_X - 1, FLOOR_Y, MIDDLE);
        helper.onEachTick(() -> {
            if (jumps.isInFlight && jumps.starts.size() < 3) {
                raptor.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(takeOff)));
            } else if (raptor.onGround() && raptor.getNavigation().isDone()) {
                LandPathGameTests.findPath(helper, raptor, BEHIND);
            }
        });
        helper.startSequence()
                .thenWaitUntil(() -> assertAt(helper, raptor, BEHIND))
                .thenExecute(() -> {
                    jumps.assertCount(3);
                    for (int i = 1; i < 3; i++) {
                        long gap = jumps.starts.get(i) - jumps.starts.get(i - 1);
                        helper.assertTrue(gap >= 100 && gap < 150, "again after " + gap);
                    }
                })
                .thenSucceed();
    }

    /** The cobweb stands at the one place to jump from. */
    public static void aVelociraptorMakesNoJumpOutOfACobweb(GameTestHelper helper) {
        setNarrowFence(helper);
        BlockPos takeOff = new BlockPos(LINE_X - 1, FLOOR_Y, MIDDLE);
        helper.setBlock(takeOff, Blocks.COBWEB);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertNoWay(helper, raptor, BEHIND))
                .thenExecuteAfter(
                        LandPathGameTests.NO_WAY_TICKS,
                        () -> {
                            jumps.assertCount(0);
                            helper.setBlock(takeOff, Blocks.AIR);
                        })
                // The game still slows the first move after a cobweb.
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, BEHIND))
                .thenWaitUntil(() -> assertAt(helper, raptor, BEHIND))
                .thenExecute(() -> jumps.assertCount(1))
                .thenSucceed();
    }

    /**
     * With a target an animal walks down more than 3 blocks, but its jumps still go down at most 3.
     * The ground before the fence is 4 blocks higher than behind it, and then 3.
     */
    public static void aHunterMakesNoJumpDownFourBlocks(GameTestHelper helper) {
        for (int up = 0; up < 4; up++) {
            fill(helper, 1, LINE_X, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
        }
        fill(helper, LINE_X, LINE_X, FLOOR_Y + 4, Blocks.OAK_FENCE.defaultBlockState());
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), START.above(4), 1);
        Pig prey = helper.spawn(EntityTypes.PIG, new BlockPos(3, FLOOR_Y + 4, 3));
        prey.setNoAi(true);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            BrainUtil.setTargetOfEntity(raptor, prey);
                            helper.assertTrue(raptor.getMaxFallDistance() > 3, "it does not hunt");
                            Path deep = LandPathGameTests.findPath(helper, raptor, BEHIND);
                            helper.assertTrue(
                                    findJumps(deep).stream().allMatch(way -> way.getY() >= -3),
                                    "the jumps " + findJumps(deep));
                            fill(
                                    helper,
                                    LINE_X + 1,
                                    LAST,
                                    FLOOR_Y,
                                    Blocks.STONE.defaultBlockState());
                            Path path = assertWay(helper, raptor, BEHIND.above());
                            helper.assertTrue(
                                    findJumps(path).stream().anyMatch(way -> way.getY() == -3),
                                    "the jumps " + findJumps(path));
                        })
                .thenWaitUntil(() -> assertAt(helper, raptor, BEHIND.above()))
                .thenSucceed();
    }

    public static void anAnimalPlansAPathInTheTickAfterItsJump(GameTestHelper helper) {
        setLedge(helper, LINE_X, 2);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, raptor, ON_LEDGE))
                .thenWaitUntil(jumps::assertJumping)
                .thenWaitUntil(jumps::assertNotJumping)
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(raptor.onGround(), "it has no ground");
                            LandPathGameTests.findPath(helper, raptor, START);
                        })
                .thenSucceed();
    }

    // The paddock.

    /**
     * Its brain walks to the goal of the test and out of the paddock, with one jump over the fence
     * and with no shock. It takes no random walks, because one of those can lead over the fence in
     * another place.
     */
    public static void aGallimimusJumpsOutFromTheMoundWithThePowerOn(GameTestHelper helper) {
        Paddock paddock = new Paddock(helper);
        paddock.setMound();
        paddock.power();
        BabyGameTests.stopStrolls(paddock.animal);
        failWhenHurt(helper, paddock.animal);
        helper.startSequence()
                .thenWaitUntil(() -> paddock.assertPower(true))
                .thenExecute(paddock::assertInside)
                .thenWaitUntil(() -> {
                    paddock.wantOut();
                    helper.assertTrue(
                            place(helper, paddock.animal).x > PEN_LAST + 1, "it is still inside");
                })
                .thenExecute(() -> {
                    paddock.assertPower(true);
                    paddock.jumps.assertCount(1);
                    double z = paddock.jumps.flight().getFirst().z;
                    helper.assertTrue(z > IN_PEN.getZ() - 1 && z < IN_PEN.getZ() + 3, "z " + z);
                    // It is still in the air here, right past the wires.
                    double y = paddock.jumps.flight().getLast().y;
                    helper.assertTrue(
                            y > FLOOR_Y + LOW_FENCE_TOP, "it is not over the fence, but at y " + y);
                    paddock.end();
                })
                .thenSucceed();
    }

    /** The fence has no power, but its top is 2.77 blocks above the ground. */
    public static void onLevelGroundItMakesNoJumpAtALowSecurityFence(GameTestHelper helper) {
        Paddock paddock = new Paddock(helper);
        helper.startSequence()
                .thenExecuteAfter(LandPathGameTests.STAND_TICKS, () -> paddock.assertPower(false))
                .thenExecuteFor(LEVEL_PEN_TICKS, paddock::tickInside)
                .thenExecute(() -> {
                    paddock.jumps.assertCount(0);
                    helper.assertTrue(paddock.wasAtFence, "it was never at the fence");
                    paddock.end();
                })
                .thenSucceed();
    }

    /** A Gallimimus in a square of Low Security fence that wants to go to a place outside. */
    private static final class Paddock {
        private static final List<BlockPos> POSTS =
                List.of(
                        FIRST_POST,
                        new BlockPos(PEN_LAST, FLOOR_Y, PEN_FIRST),
                        new BlockPos(PEN_LAST, FLOOR_Y, PEN_LAST),
                        new BlockPos(PEN_FIRST, FLOOR_Y, PEN_LAST));

        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final Jumps jumps;
        private int ticks;
        private boolean wasAtFence;

        Paddock(GameTestHelper helper) {
            this.helper = helper;
            LandPathGameTests.setMorning(helper);
            List<BlockPos> closed = new ArrayList<>(POSTS);
            closed.add(FIRST_POST);
            placeFence(helper, BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST.get(), closed);
            this.animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), IN_PEN, 1);
            this.animal.setNoAi(false);
            MoveMetrics.noStandingTurn(helper, this.animal);
            this.jumps = new Jumps(helper, this.animal);
        }

        /** Two by two blocks beside the fence on the side of the goal, one block high. */
        void setMound() {
            for (int x = PEN_LAST - 2; x < PEN_LAST; x++) {
                for (int z = IN_PEN.getZ(); z <= IN_PEN.getZ() + 1; z++) {
                    this.helper.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.STONE);
                }
            }
        }

        void power() {
            this.helper.setBlock(FIRST_POST.west(), BlockInit.CREATIVE_GENERATOR.get());
        }

        /** The power is as asked, and the wires close the side of the goal in all three rows. */
        void assertPower(boolean isPowered) {
            for (BlockPos post : POSTS) {
                this.helper.assertValueEqual(
                        this.helper
                                .getBlockState(post)
                                .getValue(ElectricFencePostBlock.POWERED_PROPERTY),
                        isPowered,
                        "the power of a post");
            }
            for (int z = PEN_FIRST + 1; z < PEN_LAST; z++) {
                for (int up = 0; up < 3; up++) {
                    BlockPos wire = new BlockPos(PEN_LAST, FLOOR_Y + up, z);
                    this.helper.assertTrue(
                            this.helper.getBlockState(wire).is(BlockInit.ELECTRIC_FENCE.get()),
                            "no wire at " + wire);
                }
            }
        }

        /** Its brain walks to the goal again and again. It is never hungry, so no need is at 0. */
        void wantOut() {
            if (this.ticks++ % WANT_TICKS == 0) {
                DinoNeedsUtils.setCurrentHunger(
                        this.animal, DinoNeedsUtils.getMaxHunger(this.animal));
                WalkTarget goal = new WalkTarget(this.helper.absolutePos(OUTSIDE), 1, 1);
                BrainUtil.setMemory(this.animal, MemoryModuleType.WALK_TARGET, goal);
            }
        }

        void tickInside() {
            this.wantOut();
            this.assertInside();
            Vec3 place = place(this.helper, this.animal);
            this.wasAtFence |= place.x > PEN_LAST - 1.5;
        }

        void assertInside() {
            Vec3 place = place(this.helper, this.animal);
            this.helper.assertTrue(this.animal.isAlive(), "it died");
            this.helper.assertTrue(
                    place.x > PEN_FIRST
                            && place.x < PEN_LAST + 0.5
                            && place.z > PEN_FIRST
                            && place.z < PEN_LAST + 0.5,
                    "it is at " + place);
        }

        void end() {
            this.animal.discard();
        }
    }

    // Many searches.

    /**
     * 100 searches in one tick over ground with many ledges and fences. Each jump of a path goes up
     * at most 2 blocks and down at most 3.
     */
    public static void oneHundredGallimimusPlanTheirJumpsOverRoughGround(GameTestHelper helper) {
        for (int x = 1; x <= LAST; x++) {
            for (int z = 1; z <= LAST; z++) {
                int height = (x / 3 * 7 + z / 3 * 5) % 4;
                for (int up = 0; up < height; up++) {
                    helper.setBlock(new BlockPos(x, FLOOR_Y + up, z), Blocks.STONE);
                }
                if (height == 0 && (x + z) % 3 == 0) {
                    helper.setBlock(new BlockPos(x, FLOOR_Y, z), Blocks.OAK_FENCE);
                }
            }
        }
        List<Dinosaur> herd = new ArrayList<>();
        int jumps = 0;
        for (int i = 0; i < 100; i++) {
            BlockPos start = new BlockPos(2 + i % 10, FLOOR_Y + 3, 2 + 2 * (i / 10));
            Dinosaur animal = GrowthGameTests.spawn(helper, EntityInit.GALLIMIMUS.get(), start, 1);
            animal.setOnGround(true);
            herd.add(animal);
            BlockPos goal = new BlockPos(LAST - i % 7, FLOOR_Y, LAST - i % 5);
            for (BlockPos way : findJumps(LandPathGameTests.findPath(helper, animal, goal))) {
                boolean isStraight = way.getX() == 0 || way.getZ() == 0;
                helper.assertTrue(
                        isStraight && way.getY() <= 2 && way.getY() >= -3, "a jump of " + way);
                jumps++;
            }
        }
        herd.forEach(Dinosaur::discard);
        helper.assertTrue(jumps > 0, "no path has a jump");
        helper.succeed();
    }

    /** The ways of a path that go over more than one column. */
    private static List<BlockPos> findJumps(Path path) {
        List<BlockPos> jumps = new ArrayList<>();
        for (int i = 1; i < path.getNodeCount(); i++) {
            BlockPos way = path.getNodePos(i).subtract(path.getNodePos(i - 1));
            if (Math.max(Math.abs(way.getX()), Math.abs(way.getZ())) > 1) {
                jumps.add(way);
            }
        }
        return jumps;
    }

    // Animals.

    /** Counts the jumps of an animal and notes where it is in the last one. */
    static final class Jumps {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final List<Long> starts = new ArrayList<>();
        private final List<Vec3> flight = new ArrayList<>();
        private boolean isInFlight;
        private @Nullable Vec3 last;

        Jumps(GameTestHelper helper, Dinosaur animal) {
            this.helper = helper;
            this.animal = animal;
            helper.onEachTick(this::tick);
        }

        private void tick() {
            boolean isJump = this.isJumping();
            Vec3 now = place(this.helper, this.animal);
            if (isJump && !this.isInFlight) {
                this.starts.add(this.helper.getTick());
                this.flight.clear();
                this.flight.add(this.last);
            }
            if (isJump || this.isInFlight) {
                this.flight.add(now);
            }
            this.isInFlight = isJump;
            this.last = now;
        }

        /** The place before the launch and after each tick of the last jump. */
        List<Vec3> flight() {
            return List.copyOf(this.flight);
        }

        void assertCount(int count) {
            this.helper.assertValueEqual(this.starts.size(), count, "the number of jumps");
        }

        void assertJumped() {
            this.helper.assertTrue(!this.starts.isEmpty(), this.animal + " made no jump");
        }

        void assertJumping() {
            this.helper.assertTrue(this.isJumping(), "it does not jump");
        }

        void assertNotJumping() {
            this.helper.assertFalse(this.isJumping(), "it still jumps");
        }

        private boolean isJumping() {
            DinoMoveControl control = this.animal.ownMoveControl();
            return control.moveOperation() == MoveOperation.JUMP;
        }

        void assertEnded() {
            this.helper.assertFalse(this.isInFlight, "it is in the air");
        }
    }

    /** Fails in the tick in which something hurts the animal, such as a wire with power. */
    static void failWhenHurt(GameTestHelper helper, Dinosaur animal) {
        helper.onEachTick(() -> helper.assertTrue(animal.hurtTime == 0, animal + " takes a shock"));
    }

    private static Dinosaur walker(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, double fraction) {
        return walker(helper, type, START, fraction);
    }

    private static Dinosaur walker(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            BlockPos start,
            double fraction) {
        Dinosaur animal = LandPathGameTests.walker(helper, type, start, fraction);
        MoveMetrics.noStandingTurn(helper, animal);
        return animal;
    }

    /** A hungry adult with its own brain walks to the feeder, eats, and goes. */
    private static GameTestSequence eatsAfterAJump(
            GameTestHelper helper, GameTestSequence sequence, EntityType<? extends Dinosaur> type) {
        Meal meal = new Meal(helper, type, START);
        List<Jumps> jumps = new ArrayList<>();
        return sequence.thenExecute(
                        () -> {
                            meal.start();
                            MoveMetrics.noStandingTurn(helper, meal.animal());
                            jumps.add(new Jumps(helper, meal.animal()));
                        })
                .thenWaitUntil(meal::assertKnowsFeeder)
                .thenExecute(meal::makeHungry)
                .thenWaitUntil(meal::assertEatsAfterOneWalk)
                .thenWaitUntil(meal::assertFed)
                .thenExecute(() -> {
                    jumps.getFirst().assertCount(1);
                    meal.end();
                });
    }

    /** A Gallimimus of a growth finds no way, walks as far as it can and does not jump. */
    private static void staysBefore(GameTestHelper helper, double fraction, BlockPos goal) {
        Dinosaur animal = walker(helper, EntityInit.GALLIMIMUS.get(), fraction);
        Jumps jumps = new Jumps(helper, animal);
        if (fraction > 0) {
            double ratio = BodyMass.sizeRatio(animal);
            helper.assertTrue(Math.abs(ratio - 0.7) < 0.005, "the size ratio is " + ratio);
        }
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertNoWay(helper, animal, goal))
                .thenExecuteAfter(
                        2 * LandPathGameTests.NO_WAY_TICKS,
                        () -> {
                            jumps.assertCount(0);
                            double x = place(helper, animal).x;
                            helper.assertTrue(
                                    x < LINE_X + 0.5 && x > LINE_X - 3, "it is at x " + x);
                        })
                .thenSucceed();
    }

    static Path assertWay(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Path path = LandPathGameTests.findPath(helper, animal, goal);
        helper.assertTrue(path.canReach(), animal + " has no way to " + goal);
        return path;
    }

    static void assertNoWay(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Path path = LandPathGameTests.findPath(helper, animal, goal);
        helper.assertFalse(path.canReach(), animal + " has a way to " + goal);
    }

    static void assertAt(GameTestHelper helper, Dinosaur animal, BlockPos goal) {
        Vec3 place = place(helper, animal);
        helper.assertTrue(
                Math.abs(place.x - goal.getX() - 0.5) < 1.5
                        && Math.abs(place.z - goal.getZ() - 0.5) < 1.5
                        && Math.abs(place.y - goal.getY()) < TOLERANCE
                        && animal.onGround(),
                animal + " is at " + place);
    }

    static Vec3 place(GameTestHelper helper, Dinosaur animal) {
        return LandPathGameTests.relative(helper, animal);
    }

    // Blocks.

    private static void setLedge(GameTestHelper helper, int firstX, int height) {
        for (int up = 0; up < height; up++) {
            fill(helper, firstX, LAST, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
        }
    }

    /**
     * A mate stands right behind the one place to jump over. The animal waits before the fence for
     * 3 seconds, and jumps as soon as the mate is gone.
     */
    public static void aJumpWaitsUntilItsLandingIsFree(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        setNarrowFence(helper);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        BlockPos landing = new BlockPos(LINE_X + 1, FLOOR_Y, MIDDLE);
        Dinosaur mate = walker(helper, EntityInit.VELOCIRAPTOR.get(), landing, 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            mate.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(landing)));
                            assertWay(helper, raptor, BEHIND);
                        })
                .thenWaitUntil(() -> {
                    double x = place(helper, raptor).x;
                    helper.assertTrue(x > LINE_X - 1, "it is only at x " + x);
                })
                .thenExecuteFor(60, () -> jumps.assertCount(0))
                .thenExecute(mate::discard)
                .thenExecuteAfter(10, () -> jumps.assertCount(1))
                .thenWaitUntil(() -> assertAt(helper, raptor, BEHIND))
                .thenExecute(() -> jumps.assertCount(1))
                .thenSucceed();
    }

    /**
     * The mate stands at the goal itself, and that is where the jump lands. The animal waits before
     * the fence: there it is not at its goal. When the mate is gone it jumps, and arrives.
     */
    public static void beforeTheFenceItIsNotAtItsGoalBehindIt(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        setNarrowFence(helper);
        Dinosaur raptor = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        BlockPos landing = new BlockPos(LINE_X + 1, FLOOR_Y, MIDDLE);
        Dinosaur mate = walker(helper, EntityInit.VELOCIRAPTOR.get(), landing, 1);
        Jumps jumps = new Jumps(helper, raptor);
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            mate.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(landing)));
                            assertWay(helper, raptor, landing);
                        })
                .thenWaitUntil(() -> {
                    double x = place(helper, raptor).x;
                    helper.assertTrue(x > LINE_X - 1, "it is only at x " + x);
                })
                .thenExecuteFor(
                        60,
                        () -> {
                            jumps.assertCount(0);
                            helper.assertTrue(
                                    raptor.orderProgress().isRunning(),
                                    "its walk is over: " + raptor.orderProgress().answer());
                        })
                .thenExecute(mate::discard)
                .thenExecuteAfter(10, () -> jumps.assertCount(1))
                .thenWaitUntil(() -> assertAt(helper, raptor, landing))
                .thenSucceed();
    }

    /**
     * Behind the fence lies a dead end 2 blocks wide. The animal could not turn round there, and it
     * cannot go back over the fence: so it does not jump in. When its walls are gone it does.
     */
    public static void nobodyJumpsIntoADeadEndThatItCannotLeave(GameTestHelper helper) {
        WalkScenes.removeLeftoverDinosaurs(helper);
        setDeadEnd(helper, Blocks.STONE);
        BlockPos end = new BlockPos(LAST - 2, FLOOR_Y, MIDDLE);
        Dinosaur first = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
        Jumps none = new Jumps(helper, first);
        Dinosaur[] second = new Dinosaur[1];
        Jumps[] one = new Jumps[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, first, end))
                .thenExecuteFor(LandPathGameTests.NO_WAY_TICKS, () -> none.assertCount(0))
                .thenExecute(() -> {
                    first.discard();
                    setDeadEnd(helper, Blocks.AIR);
                    second[0] = walker(helper, EntityInit.VELOCIRAPTOR.get(), 1);
                    one[0] = new Jumps(helper, second[0]);
                })
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS, () -> assertWay(helper, second[0], end))
                .thenWaitUntil(() -> assertAt(helper, second[0], end))
                .thenExecute(() -> one[0].assertCount(1))
                .thenSucceed();
    }

    /** Fills the ground behind an oak fence 2 blocks wide, but for a lane from it to the end. */
    private static void setDeadEnd(GameTestHelper helper, Block walls) {
        for (int up = 0; up < 4; up++) {
            fill(helper, LINE_X, LINE_X, FLOOR_Y + up, Blocks.STONE.defaultBlockState());
            fill(helper, LINE_X + 1, LAST, FLOOR_Y + up, walls.defaultBlockState());
            for (int z = MIDDLE; z <= MIDDLE + 1; z++) {
                Block mouth = up == 0 ? Blocks.OAK_FENCE : Blocks.AIR;
                helper.setBlock(new BlockPos(LINE_X, FLOOR_Y + up, z), mouth);
                for (int x = LINE_X + 1; x < LAST; x++) {
                    helper.setBlock(new BlockPos(x, FLOOR_Y + up, z), Blocks.AIR);
                }
            }
        }
    }

    /** Sets a wall 4 high with an oak fence in the middle column, the one place to jump over. */
    private static void setNarrowFence(GameTestHelper helper) {
        setNarrowFence(helper, FLOOR_Y);
    }

    private static void setNarrowFence(GameTestHelper helper, int y) {
        for (int up = 0; up < 4; up++) {
            fill(helper, LINE_X, LINE_X, y + up, Blocks.STONE.defaultBlockState());
            BlockState gap = (up == 0 ? Blocks.OAK_FENCE : Blocks.AIR).defaultBlockState();
            helper.setBlock(new BlockPos(LINE_X, y + up, MIDDLE), gap);
        }
    }

    /**
     * Sets a post at each place and strings the wires from each to the next, as a player does. A
     * place that comes again closes a pen.
     */
    static void placeFence(GameTestHelper helper, Block postBlock, List<BlockPos> posts) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setItemInHand(
                InteractionHand.MAIN_HAND, new ItemStack(ItemInit.WIRE_SPOOL.get(), 64));
        posts.stream().distinct().forEach(post -> helper.setBlock(post, postBlock));
        for (BlockPos post : posts) {
            BlockPos place = helper.absolutePos(post);
            BlockHitResult hit =
                    new BlockHitResult(Vec3.atCenterOf(place), Direction.NORTH, place, false);
            helper.getLevel()
                    .getBlockState(place)
                    .useItemOn(
                            player.getMainHandItem(),
                            helper.getLevel(),
                            player,
                            InteractionHand.MAIN_HAND,
                            hit);
        }
    }

    /** Sets one layer from one side wall of the arena to the other. */
    static void fill(GameTestHelper helper, int firstX, int lastX, int y, BlockState state) {
        for (int x = firstX; x <= lastX; x++) {
            LandPathGameTests.fillLine(helper, x, y, state);
        }
    }
}
