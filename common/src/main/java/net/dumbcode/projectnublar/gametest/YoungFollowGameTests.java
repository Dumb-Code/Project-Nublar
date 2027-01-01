package net.dumbcode.projectnublar.gametest;

import java.util.function.Consumer;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.LabHatchling;
import net.dumbcode.projectnublar.entity.dinosaur.YoungGuard;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.MoveOperation;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of a young animal and the adult that it follows (F2.2): which adult it takes, how long
 * it keeps it, and how a parent walks for its young. Run a test with {@code /test run
 * projectnublar:<name>}, where the name is the method name in lower case.
 *
 * <p>The set-up is that of {@link BabyGameTests}: each test has an environment of its own, which
 * puts the day time back. Adults have no AI unless a test says so: the test moves them.
 */
public final class YoungFollowGameTests {
    private static final int FLOOR_Y = BabyGameTests.FLOOR_Y;
    private static final int MIDDLE_ROW = LandPathGameTests.MIDDLE_ROW;

    /** Ticks in which a young that may walk has started, and one that may not has not. */
    private static final int STAY_TICKS = 100;

    /** Ticks for 12 blocks at the step of {@link BabyGameTests#stepEast}. */
    private static final int TWELVE_BLOCKS_TICKS = 240;

    /** The ticks in which a young goes the last blocks to an adult that stands. */
    private static final int ARRIVE_TICKS = 100;

    /** An adult looks for its young once in 20 ticks; 2 more, because it ticks beside the test. */
    private static final int LOOK_TICKS = 22;

    /** Farther than the 16 blocks at which the walk to an adult ends. */
    private static final double FAR_BLOCKS = 20;

    /** The east side of the pen from which a parent jumps. */
    private static final int FENCE_X = 12;

    /** A fence of so many blocks is higher than any animal jumps. */
    private static final int HIGH_FENCE = 5;

    /** The first column of the ridge over which a parent steps. */
    private static final int RIDGE_X = 22;

    /** The rows of the lane with the ridge: from its middle a whole circle fits to each side. */
    private static final int FIRST_ROW = 42;

    private static final int LAST_ROW = 70;

    private static final int RIDGE_ROW = (FIRST_ROW + LAST_ROW) / 2;

    /** The height of the walls of a lane: nobody steps up there, also not from a ridge. */
    private static final int LANE_WALL = 6;

    private YoungFollowGameTests() {
        throw new AssertionError("No YoungFollowGameTests instances");
    }

    // Which adult it takes.

    /** The parent walks 12 blocks. At first an adult that is no parent is nearer to the baby. */
    public static void aBabyBelowAQuarterStillFollowsItsParentAsBefore(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur parent = BabyGameTests.parentAt(helper, type, BabyGameTests.at(8.5, 12.5));
        Dinosaur other = BabyGameTests.still(helper, type, 1, BabyGameTests.at(4.5, 9.5));
        Dinosaur baby = BabyGameTests.calfOf(helper, parent, 0, BabyGameTests.at(3.5, 12.5));
        double startX = baby.getX();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        TWELVE_BLOCKS_TICKS,
                        () -> {
                            BabyGameTests.stepEast(parent);
                            helper.assertFalse(
                                    BabyGameTests.follows(baby, other), "it follows no parent");
                        })
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            BabyGameTests.assertDistance(helper, baby, parent, 2, 4);
                            BabyGameTests.assertWalked(helper, baby, startX, 10);
                        })
                .thenSucceed();
    }

    /** It follows an adult that is no parent of it, until its parent comes to 8 blocks from it. */
    public static void aYoungChangesToItsParentWhenThatIsInReach(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        Dinosaur parent =
                BabyGameTests.parentAt(helper, type, BabyGameTests.at(3.5 + FAR_BLOCKS, 12.5));
        Dinosaur other = BabyGameTests.still(helper, type, 1, BabyGameTests.at(9.5, 12.5));
        Dinosaur baby = BabyGameTests.calfOf(helper, parent, 0, BabyGameTests.at(3.5, 12.5));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, baby, other))
                .thenExecute(() -> parent.setPos(baby.position().add(0, 0, 8)))
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, baby, parent))
                .thenSucceed();
    }

    /** Its parent stands in a closed wall 8 blocks away, and a stranger in sight 6 blocks away. */
    public static void aParentBehindAWallWinsOverAStrangerInSight(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BabyGameTests.placeRing(helper, new BlockPos(11, FLOOR_Y, 12), Blocks.STONE);
        Dinosaur parent = BabyGameTests.parentAt(helper, type, BabyGameTests.at(11.5, 12.5));
        Dinosaur stranger = BabyGameTests.still(helper, type, 1, BabyGameTests.at(3.5, 18.5));
        Dinosaur baby = BabyGameTests.calfOf(helper, parent, 0, BabyGameTests.at(3.5, 12.5));
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> {
            BabyGameTests.assertDoesNotFollow(helper, baby, stranger);
            helper.assertFalse(baby.hasLineOfSight(parent), "it sees its parent");
        });
        // It runs to the wall in 23 ticks, so its walk is looked for from the first one on.
        helper.startSequence()
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, baby, parent))
                .thenIdle(STAY_TICKS)
                .thenSucceed();
    }

    /**
     * It has no parent. The nearest animal is a Dilophosaurus, and the second Velociraptor is
     * farther away than the one that walks off. It leaves the 8 blocks round its hatch place.
     */
    public static void aLabHatchlingFollowsTheNearestAdultOfItsSpecies(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BabyGameTests.still(helper, EntityInit.DILOPHOSAURUS.get(), 1, BabyGameTests.at(4.5, 15.5));
        BabyGameTests.still(helper, type, 1, BabyGameTests.at(4.5, 2.5));
        Dinosaur nearest = BabyGameTests.still(helper, type, 1, BabyGameTests.at(9.5, 12.5));
        Dinosaur hatchling = BabyGameTests.walker(helper, type, 0, BabyGameTests.at(4.5, 12.5));
        LabHatchling.onHatch(hatchling);
        double startX = hatchling.getX();
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(TWELVE_BLOCKS_TICKS, () -> BabyGameTests.stepEast(nearest))
                .thenExecuteAfter(
                        ARRIVE_TICKS,
                        () -> {
                            BabyGameTests.assertDistance(helper, hatchling, nearest, 2, 4);
                            BabyGameTests.assertWalked(helper, hatchling, startX, 10);
                        })
                .thenSucceed();
    }

    /** One adult stands behind a wall and then 5 blocks above it; it follows it from the floor. */
    public static void aYoungTakesNoAdultBehindAWallOrFiveBlocksAbove(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.VELOCIRAPTOR.get();
        BlockPos ring = new BlockPos(11, FLOOR_Y, 12);
        BabyGameTests.placeRing(helper, ring, Blocks.STONE);
        Dinosaur adult = BabyGameTests.still(helper, type, 1, BabyGameTests.at(11.5, 12.5));
        Dinosaur young = BabyGameTests.walker(helper, type, 0.3, BabyGameTests.at(4.5, 12.5));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenExecuteFor(
                        STAY_TICKS, () -> BabyGameTests.assertDoesNotFollow(helper, young, adult))
                .thenExecute(() -> {
                    BabyGameTests.placeRing(helper, ring, Blocks.AIR);
                    adult.setPos(adult.position().add(0, 5, 0));
                })
                .thenExecuteFor(
                        STAY_TICKS, () -> BabyGameTests.assertDoesNotFollow(helper, young, adult))
                .thenExecute(() -> adult.setPos(adult.position().add(0, -5, 0)))
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, young, adult))
                .thenSucceed();
    }

    // How long it keeps its adult.

    /** Its walk ends, and it still has its adult. When the adult comes back, it follows again. */
    public static void aYoungTwentyBlocksBehindKeepsItsAdult(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur adult = BabyGameTests.still(helper, type, 1, BabyGameTests.at(10.5, 12.5));
        Dinosaur young = BabyGameTests.walker(helper, type, 0.4, BabyGameTests.at(5.5, 12.5));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(() -> LoneAnimalGameTests.assertAdult(helper, young, adult))
                .thenExecute(() -> move(adult, FAR_BLOCKS))
                .thenIdle(BabyGameTests.SETTLE_TICKS)
                .thenExecuteFor(
                        STAY_TICKS,
                        () -> {
                            BabyGameTests.assertDoesNotFollow(helper, young, adult);
                            LoneAnimalGameTests.assertAdult(helper, young, adult);
                        })
                .thenExecute(() -> move(adult, 4 - FAR_BLOCKS))
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, young, adult))
                .thenSucceed();
    }

    /** The second adult is gone while the first one is far away. Then that one comes back. */
    public static void aYoungTakesAnotherAdultWhenItsOwnIsOutOfReach(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur first = BabyGameTests.still(helper, type, 1, BabyGameTests.at(10.5, 12.5));
        Dinosaur young = BabyGameTests.walker(helper, type, 0.4, BabyGameTests.at(5.5, 12.5));
        Dinosaur[] second = new Dinosaur[1];
        helper.startSequence()
                .thenWaitUntil(() -> LoneAnimalGameTests.assertAdult(helper, young, first))
                .thenExecute(() -> {
                    move(first, FAR_BLOCKS);
                    second[0] = BabyGameTests.still(helper, type, 1, BabyGameTests.at(12.5, 12.5));
                })
                .thenWaitUntil(() -> BabyGameTests.assertFollows(helper, young, second[0]))
                .thenExecute(() -> {
                    LoneAnimalGameTests.assertAdult(helper, young, second[0]);
                    second[0].discard();
                    LoneAnimalGameTests.assertAdult(helper, young, null);
                    move(first, -FAR_BLOCKS);
                })
                .thenWaitUntil(() -> LoneAnimalGameTests.assertAdult(helper, young, first))
                .thenSucceed();
    }

    /**
     * It gets smaller again at the end: only a bond that is still there could give it an adult in
     * no time.
     */
    public static void theBondOfAYoungEndsWhenItIsMoreThanHalfGrown(GameTestHelper helper) {
        BabyGameTests.prepare(helper);
        EntityType<? extends Dinosaur> type = EntityInit.TRICERATOPS.get();
        Dinosaur adult = BabyGameTests.still(helper, type, 1, BabyGameTests.at(13.5, 12.5));
        Dinosaur young = BabyGameTests.walker(helper, type, 0.4, BabyGameTests.at(8.5, 12.5));
        helper.startSequence()
                .thenWaitUntil(() -> LoneAnimalGameTests.assertAdult(helper, young, adult))
                .thenExecute(() -> {
                    young.setGrowthFraction(0.6);
                    LoneAnimalGameTests.assertAdult(helper, young, null);
                })
                // A walk that has begun goes on for up to 60 ticks before it looks again.
                .thenExecuteAfter(
                        STAY_TICKS,
                        () -> {
                            young.setGrowthFraction(0.4);
                            LoneAnimalGameTests.assertAdult(helper, young, null);
                        })
                .thenSucceed();
    }

    // How its parent walks.

    /**
     * Both start in a small pen of oak fence with a gap on one side. The adult can jump out, but
     * its young cannot, so its strolls lead through the gap.
     */
    public static void aLoneGallimimusWithAYoungWandersRoundAnOakFenceAndNotOverIt(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        placeFenceRing(helper, 7, 15, 7, 15);
        for (int z = 10; z <= 12; z++) {
            helper.setBlock(new BlockPos(7, FLOOR_Y, z), Blocks.AIR);
        }
        Family family =
                new Family(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        BabyGameTests.at(13, 11),
                        BabyGameTests.at(12, 13));
        ChunkLoadWatch.guard(helper);
        helper.onEachTick(() -> family.assertDoesNotJump());
        helper.startSequence()
                .thenWaitUntil(family::assertTogether)
                .thenWaitUntil(() -> {
                    Vec3 place = LandPathGameTests.relative(helper, family.adult);
                    boolean isInside = place.x > 7 && place.x < 16 && place.z > 7 && place.z < 16;
                    helper.assertFalse(isInside, "it is still in the pen at " + place);
                })
                .thenExecute(family::end)
                .thenSucceed();
    }

    /**
     * The pen is closed, and the water lies 18 blocks from it. So the adult is more than 16 blocks
     * from its young when it drinks, and it still comes back over the fence.
     */
    public static void aGallimimusJumpsAFenceToDrinkAndGoesBackToItsYoung(GameTestHelper helper) {
        drinkBeyondAFence(helper, young -> {});
    }

    /**
     * As above, but the middle of the young lies in the block of the fence: it leans on it. No
     * adult can stand in that block, so its parent goes to the free block beside it.
     */
    public static void aLoneParentThatJumpedAFenceToDrinkComesBackToAYoungThatLeansOnIt(
            GameTestHelper helper) {
        drinkBeyondAFence(helper, young -> hold(helper, young, FENCE_X + 0.07, 12.2));
    }

    /**
     * An adult jumps out of a closed pen to drink, and comes back to its young.
     *
     * @param whenItHasDrunk what the test does with the young before the way back
     */
    private static void drinkBeyondAFence(
            GameTestHelper helper, Consumer<Dinosaur> whenItHasDrunk) {
        LandPathGameTests.setMorning(helper);
        placeFenceRing(helper, 2, FENCE_X, 6, 18);
        SwimLake pool = SwimLake.pit(helper, 30, 30, MIDDLE_ROW, MIDDLE_ROW, 1);
        Family family =
                new Family(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        BabyGameTests.at(10.5, 12.5),
                        BabyGameTests.at(6.5, 12.5));
        ChunkLoadWatch.guard(helper);
        double[] farthest = new double[1];
        long[] drankAt = new long[1];
        int[] jumps = new int[1];
        boolean[] isInJump = new boolean[1];
        helper.onEachTick(() -> {
            jumps[0] += family.jumps() && !isInJump[0] ? 1 : 0;
            isInJump[0] = family.jumps();
        });
        helper.startSequence()
                .thenWaitUntil(family::assertTogether)
                .thenExecute(() -> BabyGameTests.makeThirsty(family.adult))
                .thenWaitUntil(() -> helper.assertTrue(family.drinks(), "it does not drink"))
                .thenWaitUntil(() -> {
                    farthest[0] = Math.max(farthest[0], family.adult.distanceTo(family.young));
                    helper.assertFalse(family.drinks(), "it still drinks");
                })
                .thenExecute(() -> {
                    helper.assertTrue(jumps[0] > 0, "it did not jump out of the pen");
                    helper.assertTrue(
                            farthest[0] > 16, "it was only " + farthest[0] + " blocks away");
                    jumps[0] = 0;
                    drankAt[0] = helper.getTick();
                    whenItHasDrunk.accept(family.young);
                })
                .thenWaitUntil(() -> family.assertIsWestOf(FENCE_X, 4.5))
                .thenExecute(() -> {
                    helper.assertTrue(jumps[0] > 0, "it did not jump back into the pen");
                    // 24 blocks at 0.13 blocks per tick and up to 40 ticks before each walk.
                    long ticks = helper.getTick() - drankAt[0];
                    helper.assertTrue(ticks < 400, "it came back only after " + ticks + " ticks");
                    pool.end(family.adult, family.young);
                })
                .thenSucceed();
    }

    /**
     * The same scene, read in each tick. The parent sets out at its next look after the drink, with
     * no other walk before, and its young stands where it is until the parent has jumped. If it
     * went to its parent too, the two would walk to and fro on both sides of the fence.
     */
    public static void aYoungWaitsWhileItsParentComesBackToItOverAFence(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        placeFenceRing(helper, 2, FENCE_X, 6, 18);
        SwimLake pool = SwimLake.pit(helper, 30, 30, MIDDLE_ROW, MIDDLE_ROW, 1);
        Family family =
                new Family(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        BabyGameTests.at(10.5, 12.5),
                        BabyGameTests.at(6.5, 12.5));
        ChunkLoadWatch.guard(helper);
        boolean[] isComingBack = new boolean[1];
        helper.onEachTick(() -> {
            if (isComingBack[0]) {
                BabyGameTests.assertDoesNotFollow(helper, family.young, family.adult);
            }
        });
        helper.startSequence()
                .thenWaitUntil(family::assertTogether)
                .thenExecute(() -> BabyGameTests.makeThirsty(family.adult))
                .thenWaitUntil(() -> helper.assertTrue(family.drinks(), "it does not drink"))
                .thenWaitUntil(() -> helper.assertFalse(family.drinks(), "it still drinks"))
                .thenExecuteFor(LOOK_TICKS, family::assertHasNoOtherWalk)
                .thenExecute(() -> {
                    helper.assertTrue(family.goesBack(), "it does not go back");
                    isComingBack[0] = true;
                })
                .thenWaitUntil(() -> helper.assertTrue(family.jumps(), "it does not jump back"))
                .thenExecute(() -> pool.end(family.adult, family.young))
                .thenSucceed();
    }

    /**
     * The fence of the pen grows while the adult drinks outside of it, so there is no way back to
     * its young. It gives the way up, may stroll, and tries again when a failed goal counts again.
     */
    public static void anAdultWithNoWayBackToItsYoungTriesAgainLater(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        placeFenceRing(helper, 2, FENCE_X, 6, 18);
        SwimLake pool = SwimLake.pit(helper, 30, 30, MIDDLE_ROW, MIDDLE_ROW, 1);
        Family family =
                new Family(
                        helper,
                        EntityInit.GALLIMIMUS.get(),
                        BabyGameTests.at(10.5, 12.5),
                        BabyGameTests.at(6.5, 12.5));
        YoungGuard guard = family.adult.youngGuard();
        helper.startSequence()
                .thenWaitUntil(family::assertTogether)
                .thenExecute(() -> BabyGameTests.makeThirsty(family.adult))
                .thenWaitUntil(() -> helper.assertTrue(family.drinks(), "it does not drink"))
                .thenExecute(() -> {
                    for (int up = 1; up < HIGH_FENCE; up++) {
                        placeFenceRing(helper, up, 2, FENCE_X, 6, 18);
                    }
                })
                .thenWaitUntil(() -> helper.assertTrue(family.goesBack(), "it does not go back"))
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                family.adult.orderProgress().answer(),
                                Answer.NO_WAY,
                                "the answer to its way back"))
                .thenIdle(2)
                .thenExecuteFor(
                        FailedGoals.KEEP_TICKS - 10,
                        () -> {
                            helper.assertFalse(family.goesBack(), "it tries the way again");
                            helper.assertTrue(
                                    guard.mayStroll(helper.getLevel().getGameTime()),
                                    "it may not stroll");
                        })
                .thenWaitUntil(() -> helper.assertTrue(family.goesBack(), "it left its young"))
                .thenExecute(() -> pool.end(family.adult, family.young))
                .thenSucceed();
    }

    /**
     * A ridge of 2 blocks lies across a closed lane, with the water behind it. The adult steps over
     * it, and its young cannot. The young stands at the foot of the ridge, so there is no room for
     * the wide adult over its block: its parent comes to a place beside it, and does not stop on
     * top of the ridge. On both sides of the ridge the lane has room for its half circle. In open
     * ground a search would end before it finds the way over the ridge.
     */
    public static void aLoneBrachiosaurusThatSteppedOverABankToDrinkComesBackToItsYoungBelowIt(
            GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        SwimLake pool = SwimLake.pit(helper, 36, 36, RIDGE_ROW, RIDGE_ROW, 1);
        placeLane(pool);
        pool.fill(
                new BlockPos(RIDGE_X, FLOOR_Y, FIRST_ROW),
                new BlockPos(RIDGE_X + 2, FLOOR_Y + 1, LAST_ROW),
                Blocks.STONE);
        Family family =
                new Family(
                        helper,
                        EntityInit.BRACHIOSAURUS.get(),
                        BabyGameTests.at(17.5, RIDGE_ROW + 0.5),
                        BabyGameTests.at(14.5, RIDGE_ROW + 0.5));
        ChunkLoadWatch.guard(helper);
        helper.startSequence()
                .thenWaitUntil(family::assertTogether)
                .thenExecute(() -> BabyGameTests.makeThirsty(family.adult))
                .thenWaitUntil(() -> helper.assertTrue(family.drinks(), "it does not drink"))
                .thenExecute(() -> {
                    double x = LandPathGameTests.relative(helper, family.adult).x;
                    helper.assertTrue(x > RIDGE_X + 3, "it drinks at x " + x);
                    hold(helper, family.young, RIDGE_X - 0.7, RIDGE_ROW + 0.5);
                })
                .thenWaitUntil(() -> helper.assertFalse(family.drinks(), "it still drinks"))
                .thenWaitUntil(() -> family.assertIsWestOf(RIDGE_X, 6))
                .thenExecute(() -> pool.end(family.adult, family.young))
                .thenSucceed();
    }

    // The set-up and the checks.

    /** Sets a closed ring of oak fence on the floor. */
    private static void placeFenceRing(
            GameTestHelper helper, int firstX, int lastX, int firstZ, int lastZ) {
        placeFenceRing(helper, 0, firstX, lastX, firstZ, lastZ);
    }

    /** Sets the ring so many blocks above the floor. */
    private static void placeFenceRing(
            GameTestHelper helper, int up, int firstX, int lastX, int firstZ, int lastZ) {
        for (int x = firstX; x <= lastX; x++) {
            for (int z = firstZ; z <= lastZ; z++) {
                if (x == firstX || x == lastX || z == firstZ || z == lastZ) {
                    helper.setBlock(new BlockPos(x, FLOOR_Y + up, z), Blocks.OAK_FENCE);
                }
            }
        }
    }

    /** Builds the lane with the ridge on the field, closed at both ends. */
    private static void placeLane(SwimLake blocks) {
        int top = FLOOR_Y + LANE_WALL - 1;
        int before = FIRST_ROW - 1;
        int behind = LAST_ROW + 1;
        blocks.fill(new BlockPos(4, FLOOR_Y, before), new BlockPos(49, top, before), Blocks.STONE);
        blocks.fill(new BlockPos(4, FLOOR_Y, behind), new BlockPos(49, top, behind), Blocks.STONE);
        blocks.fill(new BlockPos(4, FLOOR_Y, before), new BlockPos(4, top, behind), Blocks.STONE);
        blocks.fill(new BlockPos(49, FLOOR_Y, before), new BlockPos(49, top, behind), Blocks.STONE);
    }

    /** Puts a young at a place on the floor and keeps it there. */
    private static void hold(GameTestHelper helper, Dinosaur young, double x, double z) {
        young.setNoAi(true);
        young.setPos(helper.absoluteVec(new Vec3(x, FLOOR_Y, z)));
    }

    /** Puts an animal that many blocks farther east. */
    private static void move(Dinosaur animal, double blocks) {
        animal.setPos(animal.position().add(blocks, 0, 0));
    }

    /** An adult with all its behaviours, and its young. Neither gets tired. */
    private static final class Family {
        private final GameTestHelper helper;
        private final Dinosaur adult;
        private final Dinosaur young;

        Family(
                GameTestHelper helper,
                EntityType<? extends Dinosaur> type,
                Vec3 place,
                Vec3 youngPlace) {
            this.helper = helper;
            this.adult = BabyGameTests.parentAt(helper, type, place);
            this.adult.setNoAi(false);
            this.young = BabyGameTests.calfOf(helper, this.adult, 0.3, youngPlace);
            helper.onEachTick(() -> {
                keepFresh(this.adult);
                keepFresh(this.young);
            });
        }

        private static void keepFresh(Dinosaur animal) {
            DinoNeedsUtils.setCurrentStamina(animal, DinoNeedsUtils.getMaxStamina(animal));
        }

        /** Fails until the young has taken its parent. */
        void assertTogether() {
            LoneAnimalGameTests.assertAdult(this.helper, this.young, this.adult);
        }

        boolean drinks() {
            return BrainUtil.hasMemory(this.adult, MemoryModuleTypeInit.IS_DRINKING.get());
        }

        /** Fails until the adult stands on the floor west of a column and near its young. */
        void assertIsWestOf(int x, double mostBlocks) {
            Vec3 place = LandPathGameTests.relative(this.helper, this.adult);
            double away = this.adult.distanceTo(this.young);
            this.helper.assertTrue(
                    place.x < x && place.y < FLOOR_Y + 1 && away <= mostBlocks,
                    "it is at " + place + ", " + away + " blocks from its young");
        }

        /** Whether the adult is on its way back to its young. */
        boolean goesBack() {
            return ChaseWalk.follows(this.adult, this.young);
        }

        /** Fails while the adult walks anywhere but to its young. */
        void assertHasNoOtherWalk() {
            boolean walks = BrainUtil.hasMemory(this.adult, MemoryModuleType.WALK_TARGET);
            this.helper.assertTrue(!walks || this.goesBack(), "it walks to another place first");
        }

        boolean jumps() {
            return this.adult.ownMoveControl().moveOperation() == MoveOperation.JUMP;
        }

        void assertDoesNotJump() {
            this.helper.assertFalse(
                    this.jumps(),
                    "it jumps at " + LandPathGameTests.relative(this.helper, this.adult));
        }

        void end() {
            this.adult.discard();
            this.young.discard();
        }
    }
}
