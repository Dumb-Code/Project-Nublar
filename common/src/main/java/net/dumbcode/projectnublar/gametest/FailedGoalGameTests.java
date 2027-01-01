package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.stream.Stream;
import net.dumbcode.projectnublar.block.entity.DinosaurFeederBlockEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.FailedGoals;
import net.dumbcode.projectnublar.entity.dinosaur.ai.SearchCount;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.util.OrderProgress.Answer;
import net.dumbcode.projectnublar.gametest.machine.ServerConfigTestEnvironment;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests of the way of an animal to its food and its water (F1.15): a hunter goes back to a
 * feeder, and a goal that an animal cannot get to hides no other one ({@link FailedGoals}).
 */
public final class FailedGoalGameTests {
    private static final int FLOOR_Y = LandPathGameTests.FLOOR_Y;
    private static final int ROW = LandPathGameTests.MIDDLE_ROW;

    /** The walk to a feeder 10 blocks away, the first piece, and as much again. */
    private static final int MEAL_TICKS = 400;

    /** The walk to a fence, and then the first hunt, drink or meal on the near side of it. */
    private static final int NEXT_GOAL_TICKS = 800;

    /** The same with a pond 15 blocks away. */
    private static final int FAR_POND_TICKS = 1_200;

    /** Two scans of a sensor. */
    private static final int SCAN_TICKS = 40;

    /** How long a hunter must keep its prey beside a feeder. */
    private static final int FIGHT_TICKS = 60;

    /**
     * The first path to a prey on a pillar, the three tries up to "no way", of which the free run
     * takes up to 60 ticks, 200 ticks with no way to it, and some room.
     */
    private static final int GIVE_UP_TICKS = 330;

    private static final int PILLAR_BLOCKS = 6;

    /** How long an animal knows who hit it, the time of vanilla. The cow counts as prey so long. */
    private static final int KNOWS_ATTACKER_TICKS = 100;

    /** The start of the midday sleep of a Velociraptor, and a time after its end. */
    private static final int SLEEP_START = 6_000;

    private static final int AFTER_SLEEP = 8_600;

    /** A long part of its sleep. */
    private static final int SLEEP_TICKS = 700;

    /** A walk of this time counted as failed before, however well it went. */
    private static final int LONG_WALK_TICKS = 700;

    /** The beef goes away from a raptor that is so near, in blocks. It cannot eat from there. */
    private static final double SHY_BLOCKS = 6;

    /** When the fence round a pond goes, after the walk to the pond failed. */
    private static final int FENCE_TICKS = 300;

    /** Resistance IV: a bite takes a fifth, so the prey lives to the end of the test. */
    private static final int PREY_RESISTANCE = 3;

    private static final String PATH_BUDGET_KEY = "ai.path_budget_per_tick";

    private FailedGoalGameTests() {
        throw new AssertionError("No FailedGoalGameTests instances");
    }

    // Feeders and the hunt.

    /** It hunts and sees no prey. Before, it never walked to a feeder that it found then. */
    public static void aHunterGoesToAFeederFilledLater(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur raptor = raptor(helper, floor(5, ROW));
        long[] openTime = new long[1];
        blocks.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeHungry(raptor))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(raptor, MemoryModuleTypeInit.HUNTING.get()),
                                "the raptor does not hunt"))
                .thenExecute(() -> {
                    blocks.openFeeder(floor(15, ROW), Items.BEEF);
                    openTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHasEaten(helper, raptor))
                .thenExecute(() -> assertInTime(helper, openTime[0], MEAL_TICKS, "it ate"))
                .thenSucceed();
    }

    /** The open feeder comes when the hunter has its prey, and it learns of the feeder. */
    public static void aFightGoesOnBesideAFeeder(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur raptor = raptor(helper, floor(8, ROW));
        Cow cow = toughCow(helper, floor(16, ROW));
        blocks.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeHungry(raptor))
                .thenWaitUntil(() -> assertHunts(helper, raptor, cow))
                .thenExecute(() -> blocks.openFeeder(floor(12, 6), Items.BEEF))
                .thenExecuteFor(FIGHT_TICKS, () -> assertHunts(helper, raptor, cow))
                .thenExecute(() -> {
                    assertKnowsFeeder(helper, raptor, floor(12, 6));
                    helper.assertTrue(cow.getLastHurtByMob() == raptor, "it has not bitten");
                })
                .thenSucceed();
    }

    /** The wheat feeder is the nearer one. */
    public static void aWheatFeederDoesNotHideAMeatFeeder(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur raptor = raptor(helper, floor(5, ROW));
        blocks.openFeeder(floor(9, ROW), Items.WHEAT).openFeeder(floor(17, ROW), Items.BEEF);
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsFeeder(helper, raptor, floor(17, ROW)))
                .thenExecuteFor(SCAN_TICKS, () -> assertKnowsFeeder(helper, raptor, floor(17, ROW)))
                .thenSucceed();
    }

    /** The feeder with its lid shut is the nearer one. It counts when the open one is gone. */
    public static void anOpenFeederWinsOverAShutOne(GameTestHelper helper) {
        PlacedBlocks shut = arena(helper).meatFeeder(floor(9, ROW));
        PlacedBlocks open = new PlacedBlocks(helper).openFeeder(floor(17, ROW), Items.BEEF);
        Dinosaur raptor = raptor(helper, floor(5, ROW));
        shut.startSequence()
                .thenWaitUntil(() -> assertKnowsFeeder(helper, raptor, floor(17, ROW)))
                .thenExecuteFor(SCAN_TICKS, () -> assertKnowsFeeder(helper, raptor, floor(17, ROW)))
                .thenExecute(open::remove)
                .thenWaitUntil(() -> assertKnowsFeeder(helper, raptor, floor(9, ROW)))
                .thenSucceed();
    }

    /** The feeder stops the hunt only until the raptor has been at the fence. */
    public static void aFeederBehindAFenceDoesNotStopTheHunt(GameTestHelper helper) {
        BlockPos feeder = floor(16, ROW);
        PlacedBlocks blocks = arena(helper).openFeeder(feeder, Items.BEEF).fencePen(feeder, 3);
        Dinosaur raptor = raptor(helper, floor(8, ROW));
        Cow cow = toughCow(helper, floor(4, 5));
        long[] hungryTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsFeeder(helper, raptor, feeder))
                .thenExecute(() -> {
                    makeHungry(raptor);
                    hungryTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHunts(helper, raptor, cow))
                .thenExecute(() -> {
                    assertInTime(helper, hungryTime[0], NEXT_GOAL_TICKS, "it hunted");
                    helper.assertTrue(
                            raptor.failedGoals()
                                    .isFailedFeeder(helper.absolutePos(feeder), now(helper)),
                            "it hunts though it has not tried the feeder");
                })
                .thenSucceed();
    }

    /** The beef lies 5 blocks from the raptor, and the cow is in its sight. */
    public static void meatBehindAFenceDoesNotStopTheHunt(GameTestHelper helper) {
        BlockPos place = floor(15, ROW);
        PlacedBlocks blocks = arena(helper).fencePen(place, 3);
        ItemEntity beef = helper.spawnItem(Items.BEEF, Vec3.atBottomCenterOf(place));
        beef.setDeltaMovement(Vec3.ZERO);
        Dinosaur raptor = raptor(helper, floor(10, ROW));
        Cow cow = toughCow(helper, floor(4, ROW));
        long[] hungryTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertSees(helper, raptor, beef))
                .thenExecute(() -> {
                    makeHungry(raptor);
                    hungryTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHunts(helper, raptor, cow))
                .thenExecute(() -> {
                    assertInTime(helper, hungryTime[0], NEXT_GOAL_TICKS, "it hunted");
                    helper.assertTrue(
                            raptor.failedGoals().isFailedItem(beef, now(helper)),
                            "it hunts though it has not tried the beef");
                    beef.discard();
                })
                .thenSucceed();
    }

    /**
     * Each time the raptor comes near, the beef goes to the other side of the arena, as on a
     * stream. So the raptor walks for a long time and gets on. Then something breaks its walk off.
     * That is no failure: it goes on to the beef and eats it.
     */
    public static void aLongWalkFailsNoGoal(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Vec3 west = Vec3.atBottomCenterOf(floor(4, ROW));
        Vec3 east = Vec3.atBottomCenterOf(floor(20, ROW));
        ItemEntity beef = helper.spawnItem(Items.BEEF, east);
        beef.setDeltaMovement(Vec3.ZERO);
        Dinosaur raptor = raptor(helper, floor(12, ROW));
        int[] walkTicks = new int[1];
        boolean[] isShy = {true};
        helper.onEachTick(() -> {
            helper.assertFalse(
                    raptor.failedGoals().isFailedItem(beef, now(helper)), "it gave the beef up");
            walkTicks[0] += ChaseWalk.follows(raptor, beef) ? 1 : 0;
            if (isShy[0] && beef.distanceToSqr(raptor) < SHY_BLOCKS * SHY_BLOCKS) {
                boolean isEast = beef.distanceToSqr(helper.absoluteVec(east)) < 1;
                beef.setPos(helper.absoluteVec(isEast ? west : east));
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() -> assertSees(helper, raptor, beef))
                .thenExecute(() -> makeHungry(raptor))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                walkTicks[0] >= LONG_WALK_TICKS,
                                "it walked only " + walkTicks[0] + " ticks"))
                .thenExecute(() -> {
                    isShy[0] = false;
                    BrainUtil.clearMemory(raptor, MemoryModuleType.WALK_TARGET);
                })
                .thenWaitUntil(() -> assertHasEaten(helper, raptor))
                .thenSucceed();
    }

    /** It sees a cow too, and it is hungry in its whole sleep. */
    public static void aHungryRaptorEatsAtItsFeederAfterItsSleep(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).openFeeder(floor(14, ROW), Items.BEEF);
        helper.setTime(SLEEP_START);
        Dinosaur raptor = raptor(helper, floor(7, ROW));
        Cow cow = toughCow(helper, floor(4, 6));
        helper.onEachTick(() ->
                helper.assertFalse(
                        BrainUtil.getTargetOfEntity(raptor) == cow, "it hunts beside its feeder"));
        long[] wakeTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(raptor.isResting(), "the raptor does not sleep"))
                .thenExecute(() -> makeHungry(raptor))
                .thenExecuteFor(
                        SLEEP_TICKS, () -> helper.assertTrue(raptor.isResting(), "it woke up"))
                .thenExecute(() -> {
                    helper.setTime(AFTER_SLEEP);
                    wakeTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHasEaten(helper, raptor))
                .thenExecute(() -> assertInTime(helper, wakeTime[0], MEAL_TICKS, "it ate"))
                .thenSucceed();
    }

    /** The cow stands on a pillar. The walk to the pond must not start the ten seconds anew. */
    public static void aThirstyHunterGivesUpPreyThatItCannotGetTo(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).water(6, ROW);
        Dinosaur raptor = raptor(helper, floor(9, ROW));
        Cow cow = cowOnAPillar(helper);
        long[] thirstyTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsWater(helper, raptor, pond(helper, 6)))
                .thenExecute(() -> makeHungry(raptor))
                .thenWaitUntil(() -> assertHunts(helper, raptor, cow))
                .thenExecute(() -> {
                    makeThirsty(raptor);
                    thirstyTime[0] = helper.getTick();
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.getTargetOfEntity(raptor) == null,
                                "the raptor still hunts the cow"))
                .thenExecute(() -> {
                    helper.assertTrue(cow.isAlive(), "the cow is dead");
                    assertInTime(helper, thirstyTime[0], GIVE_UP_TICKS, "it gave up");
                })
                .thenSucceed();
    }

    /**
     * The cow stands on a pillar. When the raptor has given it up, it looks for other prey, and
     * takes the first that comes. Before, it took the same cow again within a second.
     */
    public static void aHunterTakesOtherPreyThanTheOneWithNoWay(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur raptor = raptor(helper, floor(9, ROW));
        Cow highCow = cowOnAPillar(helper);
        Cow[] lowCow = new Cow[1];
        givesUp(helper, blocks, raptor, highCow)
                .thenExecuteFor(SCAN_TICKS, () -> assertHuntsNothing(helper, raptor))
                .thenExecute(() -> lowCow[0] = toughCow(helper, floor(4, ROW)))
                .thenWaitUntil(() -> {
                    helper.assertFalse(
                            BrainUtil.getTargetOfEntity(raptor) == highCow, "it hunts it again");
                    assertHunts(helper, raptor, lowCow[0]);
                })
                .thenSucceed();
    }

    /**
     * The cow on the pillar hits the raptor that gave it up: the raptor fights it again. It gave up
     * at the foot of the pillar, from where it cannot see the cow, so it is put back to its first
     * place for the hit.
     */
    public static void preyWithNoWayThatHitsItsHunterIsFought(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        Dinosaur raptor = raptor(helper, floor(9, ROW));
        Vec3 start = raptor.position();
        Cow cow = cowOnAPillar(helper);
        long[] hitTime = new long[1];
        givesUp(helper, blocks, raptor, cow)
                .thenExecuteFor(SCAN_TICKS, () -> assertHuntsNothing(helper, raptor))
                .thenExecute(() -> {
                    raptor.setPos(start);
                    raptor.hurtServer(helper.getLevel(), raptor.damageSources().mobAttack(cow), 1);
                    hitTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHunts(helper, raptor, cow))
                .thenExecute(
                        () -> assertInTime(helper, hitTime[0], KNOWS_ATTACKER_TICKS, "it fought"))
                .thenSucceed();
    }

    /** The steps in which a hungry raptor hunts a cow and gives it up, because it has no way. */
    private static PlacedBlocks.Steps givesUp(
            GameTestHelper helper, PlacedBlocks blocks, Dinosaur raptor, Cow cow) {
        return blocks.startSequence()
                .thenExecuteAfter(GrowthGameTests.SETTLE_TICKS, () -> makeHungry(raptor))
                .thenWaitUntil(() -> assertHunts(helper, raptor, cow))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.failedGoals().isFailedPrey(cow, now(helper)),
                                "the raptor has not given up the cow"));
    }

    private static Cow cowOnAPillar(GameTestHelper helper) {
        BlockPos pillar = floor(14, ROW);
        for (int up = 0; up < PILLAR_BLOCKS; up++) {
            helper.setBlock(pillar.above(up), Blocks.STONE);
        }
        return toughCow(helper, pillar.above(PILLAR_BLOCKS));
    }

    /** The feeders are 3 blocks apart. The nearer one stands in a pen, and its fence is between. */
    public static void twoFeedersOnBothSidesOfAFence(GameTestHelper helper) {
        BlockPos penned = floor(12, ROW);
        BlockPos free = floor(12, ROW + 3);
        PlacedBlocks blocks =
                arena(helper)
                        .openFeeder(penned, Items.BEEF)
                        .openFeeder(free, Items.BEEF)
                        .fencePen(penned, 1);
        Dinosaur raptor = raptor(helper, floor(6, ROW));
        long[] hungryTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsFeeder(helper, raptor, penned))
                .thenExecute(() -> {
                    makeHungry(raptor);
                    hungryTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHasEaten(helper, raptor))
                .thenExecute(() -> {
                    assertInTime(helper, hungryTime[0], NEXT_GOAL_TICKS, "it ate");
                    helper.assertValueEqual(meatIn(helper, penned), 64, "the beef in the pen");
                    helper.assertTrue(meatIn(helper, free) < 64, "the free feeder is full");
                })
                .thenSucceed();
    }

    // Water.

    /** The nearest water is in a pen, 5 blocks away, and a pond is 15 blocks away. */
    public static void theNextWaterIsFound(GameTestHelper helper) {
        drinksAtTheFreePond(helper, 3, 8, 3, 18, FAR_POND_TICKS);
    }

    /** The raptor stands between a pond behind a fence, 4 blocks away, and one 6 blocks away. */
    public static void twoPondsOnBothSidesOfAFence(GameTestHelper helper) {
        drinksAtTheFreePond(helper, 10, 14, 2, 4, NEXT_GOAL_TICKS);
    }

    private static void drinksAtTheFreePond(
            GameTestHelper helper, int raptorX, int pennedX, int penRadius, int freeX, int ticks) {
        PlacedBlocks blocks =
                arena(helper)
                        .water(pennedX, ROW)
                        .water(freeX, ROW)
                        .fencePen(floor(pennedX, ROW), penRadius);
        Dinosaur raptor = raptor(helper, floor(raptorX, ROW));
        BlockPos penned = pond(helper, pennedX);
        long[] thirstyTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsWater(helper, raptor, penned))
                .thenExecute(() -> {
                    makeThirsty(raptor);
                    thirstyTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHasDrunk(helper, raptor))
                .thenExecute(() -> {
                    assertInTime(helper, thirstyTime[0], ticks, "it drank");
                    helper.assertTrue(
                            raptor.distanceToSqr(Vec3.atCenterOf(pond(helper, freeX))) < 9,
                            "it did not drink at the free pond");
                })
                .thenSucceed();
    }

    /** Water under the ground is the nearest one. Before, the raptor stood over it and died. */
    public static void waterUnderTheGroundDoesNotHoldAThirstyAnimal(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).buriedWater(10, ROW).water(4, ROW);
        Dinosaur raptor = raptor(helper, floor(10, ROW));
        BlockPos buried = helper.absolutePos(floor(10, ROW).below(3));
        long[] thirstyTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsWater(helper, raptor, buried))
                .thenExecute(() -> {
                    makeThirsty(raptor);
                    thirstyTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHasDrunk(helper, raptor))
                .thenExecute(() -> {
                    assertInTime(helper, thirstyTime[0], NEXT_GOAL_TICKS, "it drank");
                    helper.assertTrue(
                            raptor.distanceToSqr(Vec3.atCenterOf(pond(helper, 4))) < 9,
                            "it did not drink at the pond");
                })
                .thenSucceed();
    }

    /** It is hungry too, and there is no way to the only food. That fails the food alone. */
    public static void aThirstyAnimalWithPennedMeatDrinksAtTheFreePond(GameTestHelper helper) {
        BlockPos place = floor(15, ROW);
        PlacedBlocks blocks = arena(helper).water(4, ROW).fencePen(place, 3);
        ItemEntity beef = helper.spawnItem(Items.BEEF, Vec3.atBottomCenterOf(place));
        beef.setDeltaMovement(Vec3.ZERO);
        Dinosaur raptor = raptor(helper, floor(10, ROW));
        BlockPos water = pond(helper, 4);
        helper.onEachTick(() ->
                helper.assertFalse(
                        raptor.failedGoals().isFailedWater(water, now(helper)),
                        "it gave up the free pond"));
        long[] needTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> {
                    assertKnowsWater(helper, raptor, water);
                    assertSees(helper, raptor, beef);
                })
                .thenExecute(() -> {
                    makeHungry(raptor);
                    makeThirsty(raptor);
                    needTime[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertHasDrunk(helper, raptor))
                .thenExecute(() -> assertInTime(helper, needTime[0], NEXT_GOAL_TICKS, "it drank"))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.failedGoals().isFailedItem(beef, now(helper)),
                                "it has not given up the penned beef"))
                .thenExecute(() -> {
                    helper.assertFalse(
                            looksAt(raptor, beef.blockPosition()), "it still looks at the beef");
                    beef.discard();
                })
                .thenSucceed();
    }

    /** The fence goes in the middle of the time for which the raptor keeps the failure. */
    public static void aFailedGoalIsTriedAgainLater(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper).water(15, ROW);
        PlacedBlocks fence = new PlacedBlocks(helper).fencePen(floor(15, ROW), 3);
        Dinosaur raptor = raptor(helper, floor(9, ROW));
        BlockPos water = pond(helper, 15);
        long[] failTime = new long[1];
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsWater(helper, raptor, water))
                .thenExecute(() -> makeThirsty(raptor))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.failedGoals().isFailedWater(water, now(helper)),
                                "the walk to the water has not failed"))
                .thenExecute(() -> {
                    helper.assertFalse(looksAt(raptor, water), "it still looks at the water");
                    failTime[0] = helper.getTick();
                    // No stroll into the pond.
                    raptor.linger().stayFor(now(helper), FailedGoals.KEEP_TICKS);
                })
                .thenExecuteAfter(FENCE_TICKS, fence::remove)
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                BrainUtil.hasMemory(raptor, MemoryModuleTypeInit.IS_DRINKING.get()),
                                "the raptor does not drink"))
                .thenExecute(() -> {
                    long ticks = helper.getTick() - failTime[0];
                    helper.assertTrue(
                            ticks > FailedGoals.KEEP_TICKS, "it drank after " + ticks + " ticks");
                })
                .thenSucceed();
    }

    /**
     * The pond stands behind a fence. The raptor gives it up when its order ends with "no way", and
     * not before. It gives up nothing else: not the free pond, and no feeder in that place.
     */
    public static void onlyNoWayMarksItsKindAndTarget(GameTestHelper helper) {
        PlacedBlocks blocks =
                arena(helper).water(15, ROW).water(21, ROW).fencePen(floor(15, ROW), 3);
        Dinosaur raptor = raptor(helper, floor(10, ROW));
        BlockPos penned = pond(helper, 15);
        boolean[] hadNoWay = new boolean[1];
        helper.onEachTick(() -> {
            FailedGoals failed = raptor.failedGoals();
            hadNoWay[0] |= raptor.orderProgress().answer() == Answer.NO_WAY;
            helper.assertTrue(
                    hadNoWay[0] || !failed.isFailedWater(penned, now(helper)),
                    "it gave the pond up before its order ended");
            helper.assertFalse(
                    failed.isFailedWater(pond(helper, 21), now(helper)),
                    "it gave up the free pond");
            helper.assertFalse(
                    failed.isFailedFeeder(penned, now(helper)), "it gave up a feeder there");
        });
        blocks.startSequence()
                .thenWaitUntil(() -> assertKnowsWater(helper, raptor, penned))
                .thenExecute(() -> makeThirsty(raptor))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                raptor.failedGoals().isFailedWater(penned, now(helper)),
                                "it has not given up the pond"))
                .thenWaitUntil(() -> assertHasDrunk(helper, raptor))
                .thenSucceed();
    }

    /**
     * One search runs in each tick, and eight animals ask for their walk in the same tick. The ones
     * that wait for their turn do not take the pond for one that they cannot get to.
     */
    public static void aRefusedSearchFailsNoGoal(GameTestHelper helper) {
        PlacedBlocks blocks = arena(helper);
        for (int x = 5; x <= 19; x++) {
            blocks.water(x, ROW);
        }
        List<Dinosaur> animals =
                Stream.of(5, 9, 14, 18)
                        .flatMap(x -> Stream.of(floor(x, ROW - 7), floor(x, ROW + 7)))
                        .map(pos -> awake(helper, EntityInit.GALLIMIMUS.get(), pos))
                        .toList();
        var oneSearch = new ServerConfigTestEnvironment(PATH_BUDGET_KEY, "1");
        Object before = oneSearch.setup(helper.getLevel());
        TestCleanup budget =
                TestCleanup.atEnd(helper, () -> oneSearch.teardown(helper.getLevel(), before));
        TestCleanup.countSearches(helper);
        boolean[] hasDrunk = new boolean[animals.size()];
        helper.onEachTick(() -> {
            for (int x = 5; x <= 19; x++) {
                BlockPos water = pond(helper, x);
                for (Dinosaur animal : animals) {
                    helper.assertFalse(
                            animal.failedGoals().isFailedWater(water, now(helper)),
                            "an animal gave up the water at x " + water.getX());
                }
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() ->
                        animals.forEach(animal ->
                                helper.assertTrue(
                                        knownWater(animal) != null, "an animal knows no water")))
                .thenExecute(() -> animals.forEach(FailedGoalGameTests::makeThirsty))
                .thenWaitUntil(() -> {
                    for (int i = 0; i < hasDrunk.length; i++) {
                        hasDrunk[i] |= isAboveHalf(animals.get(i));
                    }
                    for (int i = 0; i < hasDrunk.length; i++) {
                        helper.assertTrue(hasDrunk[i], "animal " + i + " has not drunk");
                    }
                })
                .thenExecute(() ->
                        helper.assertTrue(
                                SearchCount.searches().stream()
                                        .anyMatch(search ->
                                                search.outcome() == SearchCount.Outcome.REFUSED),
                                "nobody had to wait"))
                // Now: the next test can have a budget of its own, and would keep this one.
                .thenExecute(budget::close)
                .thenSucceed();
    }

    // The scene.

    /** An arena in the morning, with no animal of another test. */
    private static PlacedBlocks arena(GameTestHelper helper) {
        LandPathGameTests.setMorning(helper);
        return new PlacedBlocks(helper);
    }

    private static BlockPos floor(int x, int z) {
        return new BlockPos(x, FLOOR_Y, z);
    }

    /** The place of a water block in the floor of the middle row, in the world. */
    private static BlockPos pond(GameTestHelper helper, int x) {
        return helper.absolutePos(floor(x, ROW).below());
    }

    private static Dinosaur raptor(GameTestHelper helper, BlockPos pos) {
        return awake(helper, EntityInit.VELOCIRAPTOR.get(), pos);
    }

    /** An adult that is not hungry and not thirsty, and that does not stroll off. */
    private static Dinosaur awake(
            GameTestHelper helper, EntityType<? extends Dinosaur> type, BlockPos pos) {
        Dinosaur animal = GrowthGameTests.spawn(helper, type, pos, 1);
        animal.setNoAi(false);
        animal.linger().stayFor(animal.level().getGameTime(), FailedGoals.KEEP_TICKS);
        return animal;
    }

    private static Cow toughCow(GameTestHelper helper, BlockPos pos) {
        Cow cow = helper.spawn(EntityTypes.COW, pos);
        cow.setNoAi(true);
        cow.addEffect(
                new MobEffectInstance(
                        MobEffects.RESISTANCE,
                        MobEffectInstance.INFINITE_DURATION,
                        PREY_RESISTANCE));
        return cow;
    }

    private static void makeHungry(Dinosaur animal) {
        DinoNeedsUtils.setCurrentHunger(animal, DinoNeedsUtils.getMaxHunger(animal) / 2);
        DinoNeedsUtils.updateHungryFlag(animal);
    }

    private static void makeThirsty(Dinosaur animal) {
        DinoNeedsUtils.setCurrentThirst(animal, DinoNeedsUtils.getMaxThirst(animal) / 2);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    private static boolean looksAt(Dinosaur animal, BlockPos place) {
        return BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET)
                        instanceof BlockPosTracker look
                && look.currentBlockPosition().equals(place);
    }

    private static boolean isAboveHalf(Dinosaur animal) {
        return DinoNeedsUtils.getCurrentThirst(animal) > DinoNeedsUtils.getMaxThirst(animal) / 2;
    }

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    private static int meatIn(GameTestHelper helper, BlockPos feeder) {
        return helper.getBlockEntity(feeder, DinosaurFeederBlockEntity.class).getItem(0).getCount();
    }

    private static @Nullable BlockPos knownWater(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
    }

    private static void assertKnowsWater(GameTestHelper helper, Dinosaur animal, BlockPos water) {
        BlockPos known = knownWater(animal);
        helper.assertTrue(water.equals(known), "it knows the water " + known + ", not " + water);
    }

    private static void assertKnowsFeeder(GameTestHelper helper, Dinosaur animal, BlockPos pos) {
        BlockPos known = BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_FEEDER.get());
        BlockPos feeder = helper.absolutePos(pos);
        helper.assertTrue(feeder.equals(known), "it knows the feeder " + known + ", not " + feeder);
    }

    private static void assertSees(GameTestHelper helper, Dinosaur animal, ItemEntity food) {
        helper.assertTrue(
                BrainUtil.getMemory(animal, MemoryModuleType.NEAREST_VISIBLE_WANTED_ITEM) == food,
                "the raptor does not see the beef");
    }

    private static void assertHunts(GameTestHelper helper, Dinosaur hunter, Cow cow) {
        helper.assertTrue(BrainUtil.getTargetOfEntity(hunter) == cow, "the cow is not the target");
    }

    private static void assertHuntsNothing(GameTestHelper helper, Dinosaur hunter) {
        helper.assertTrue(BrainUtil.getTargetOfEntity(hunter) == null, "the raptor hunts again");
    }

    private static void assertHasEaten(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(
                DinoNeedsUtils.getCurrentHunger(animal) > DinoNeedsUtils.getMaxHunger(animal) / 2,
                "it has not eaten, it is at " + LandPathGameTests.relative(helper, animal));
    }

    private static void assertHasDrunk(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(
                isAboveHalf(animal),
                "it has not drunk, it is at " + LandPathGameTests.relative(helper, animal));
    }

    private static void assertInTime(
            GameTestHelper helper, long since, int mostTicks, String event) {
        long ticks = helper.getTick() - since;
        helper.assertTrue(ticks <= mostTicks, event + " only after " + ticks + " ticks");
    }
}
