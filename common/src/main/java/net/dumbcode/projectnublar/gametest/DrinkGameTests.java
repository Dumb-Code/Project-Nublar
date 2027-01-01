package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.WaterMotion.Mode;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.action.ChaseWalk;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Drink;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.At;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.SteppedRaptor;
import net.dumbcode.projectnublar.gametest.BodyRuleGameTests.Stroller;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.behavior.BlockPosTracker;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.behavior.PositionTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;
import org.jetbrains.annotations.Nullable;

/**
 * GameTests for where and how a dinosaur drinks.
 *
 * <p>Where: at water, never at lava (F1.4d). Each species has three tests: lava that replaces the
 * water it found, lava alone, and lava that replaces the water during a drink. Each test ends with
 * a drink of real water, so it cannot pass with an animal that never drinks.
 *
 * <p>The animal stands beside a pool of one block in the arena's floor, held in place, so it is
 * always near enough to drink and never touches the fluid. Its needs change only by a drink: it
 * loads with no hunger or thirst time left in a day that is not new, at a time when no species
 * sleeps. The tests set the world's clock, so they run only on the GameTest server, each in an
 * environment of its own.
 *
 * <p>How (F1.15): in whole rounds of its drink clip, and then it stays for a while. In each of
 * these tests the seven species drink one after the other ({@link #eachSpecies}).
 */
public final class DrinkGameTests {

    /** Ticks in a Minecraft day ({@code Dinosaur.DAY_LENGTH}). */
    private static final long DAY_LENGTH_TICKS = 24_000L;

    private static final int DAY = 3;

    /** The morning of {@link #DAY}: outside the sleep windows of all seven species. */
    static final long MORNING = DAY * DAY_LENGTH_TICKS + 1000L;

    /** The save keys of a dinosaur's day count and need data ({@code Dinosaur}). */
    private static final String DAY_COUNT_KEY = "day_count";

    private static final String THIRST_BAR_KEY = "thirst_bar";
    private static final String HUNGER_TIMES_KEY = "hunger_times";
    private static final String THIRST_TIMES_KEY = "thirst_times";

    /** The pool, in the arena's floor. */
    private static final BlockPos POOL = new BlockPos(13, 0, 12);

    /** A second pool, too far from the animal to drink from, so a thirsty animal walks to it. */
    private static final BlockPos FAR_POOL = new BlockPos(19, 0, 12);

    /** Where the animal stands: on the floor, about one block from the pool's centre. */
    private static final BlockPos BESIDE_POOL = new BlockPos(12, 1, 12);

    /** The thirst bars of the save data, which names no maximum: they are percents. */
    static final float FULL_PERCENT = 100F;

    private static final float THIRSTY_PERCENT = 50F;

    /** A time in which an animal beside its water starts to drink, and its bar changes. */
    private static final int DRINK_TICKS = 100;

    private static final int HALF_DRINK_TICKS = DRINK_TICKS / 2;

    /** Ticks between two scans of the water sensor. */
    private static final int SCAN_TICKS = 20;

    /** Ticks for the animal's brain to have run after a change of the pool. */
    private static final int SETTLE_TICKS = 2;

    /** Thirsty (below 75 %), and one round of the clip of each species fills the rest. */
    private static final float ONE_ROUND_PERCENT = 70F;

    /** One round of no species fills the rest of this bar. */
    private static final float VERY_THIRSTY_PERCENT = 25F;

    // A walk through a pond.
    private static final BlockPos POND_START = new BlockPos(4, 0, 12);
    private static final BlockPos POND_GOAL = new BlockPos(20, 0, 12);

    /** A raptor comes to rest from its stroll in 5 ticks, and its clip starts after 3. */
    private static final int COME_TO_REST_TICKS = 10;

    /** The blend into the clip. */
    private static final int BLEND_TICKS = 10;

    /** The pool of a second animal, which stands 6 blocks beside the first one. */
    private static final BlockPos SECOND_POOL = new BlockPos(13, 0, 18);

    /** The ticks between two runs of a brain that skips the others. */
    private static final int BRAIN_STRIDE = 20;

    /** Three rounds of 142 ticks fill a Triceratops. The last runs of a late brain have room. */
    private static final int THREE_ROUNDS_TICKS = BLEND_TICKS + 3 * 142 + 2 * BRAIN_STRIDE;

    /** The least move of a body in one tick that a client shows as a walk, in blocks. */
    private static final double WALK_BLOCKS = 0.015;

    /** The least time after a drink in which a lone animal strolls again: the longest pause. */
    private static final int STROLL_AGAIN_TICKS = 620;

    private static final int FORWARD_TICKS = 200;

    /** Where a walk of 20 blocks from the pool ends, on the long arena. */
    private static final BlockPos FAR_FROM_POOL = new BlockPos(35, 1, 12);

    private static final double FAR_BLOCKS = 20;

    /** 10.6 blocks from {@link #BESIDE_POOL}. */
    private static final BlockPos TAKEN_AWAY = new BlockPos(5, 1, 4);

    /** 8.5 blocks from the pool, ahead of an animal that came from the west. */
    static final BlockPos BEYOND_POOL = new BlockPos(18, 1, 18);

    /** Where an animal starts that walks to the pool. */
    private static final BlockPos ON_ITS_WAY = new BlockPos(5, 1, 12);

    private static final List<Numbers> SPECIES =
            List.of(
                    new Numbers(EntityInit.TYRANNOSAURUS_REX, 20, 2, 100, 200),
                    new Numbers(EntityInit.VELOCIRAPTOR, 13, 2, 60, 120),
                    new Numbers(EntityInit.DILOPHOSAURUS, 12, 3, 200, 400),
                    new Numbers(EntityInit.TRICERATOPS, 21, 3, 160, 300),
                    new Numbers(EntityInit.BRACHIOSAURUS, 41, 4, 200, 400),
                    new Numbers(EntityInit.GALLIMIMUS, 10, 2, 60, 160),
                    new Numbers(EntityInit.PARASAUROLOPHUS, 21, 3, 100, 220));

    private static final Numbers VELOCIRAPTOR = SPECIES.get(1);

    /** The least ticks for which an animal is on its way before something else comes. */
    static final int WALKED_TICKS = 10;

    /** The clip of a Triceratops has played for some time, and its first round still runs. */
    private static final int MID_ROUND_TICKS = 70;

    /**
     * The numbers of one species.
     *
     * @param type the species
     * @param secondsToFull the clip time that fills an empty bar
     * @param roundsToFull the rounds of the clip that fill an empty bar
     * @param leastStay the least ticks at the water after a drink
     * @param mostStay the most ticks at the water after a drink
     */
    private record Numbers(
            Supplier<? extends EntityType<? extends Dinosaur>> type,
            double secondsToFull,
            int roundsToFull,
            int leastStay,
            int mostStay) {}

    private DrinkGameTests() {
        throw new AssertionError("no instances");
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Brachiosaurus. */
    public static void aBrachiosaurusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.BRACHIOSAURUS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Dilophosaurus. */
    public static void aDilophosaurusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Gallimimus. */
    public static void aGallimimusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.GALLIMIMUS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Parasaurolophus. */
    public static void aParasaurolophusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.PARASAUROLOPHUS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Triceratops. */
    public static void aTriceratopsDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.TRICERATOPS.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Tyrannosaurus. */
    public static void aTyrannosaurusDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** {@link #doesNotDrinkWhereWaterTurnedToLava} for the Velociraptor. */
    public static void aVelociraptorDoesNotDrinkWhereWaterTurnedToLava(GameTestHelper helper) {
        doesNotDrinkWhereWaterTurnedToLava(helper, EntityInit.VELOCIRAPTOR.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Brachiosaurus. */
    public static void aBrachiosaurusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.BRACHIOSAURUS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Dilophosaurus. */
    public static void aDilophosaurusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Gallimimus. */
    public static void aGallimimusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.GALLIMIMUS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Parasaurolophus. */
    public static void aParasaurolophusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.PARASAUROLOPHUS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Triceratops. */
    public static void aTriceratopsNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.TRICERATOPS.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Tyrannosaurus. */
    public static void aTyrannosaurusNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** {@link #neverPicksLavaAsADrinkSpot} for the Velociraptor. */
    public static void aVelociraptorNeverPicksLavaAsADrinkSpot(GameTestHelper helper) {
        neverPicksLavaAsADrinkSpot(helper, EntityInit.VELOCIRAPTOR.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Brachiosaurus. */
    public static void aBrachiosaurusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.BRACHIOSAURUS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Dilophosaurus. */
    public static void aDilophosaurusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.DILOPHOSAURUS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Gallimimus. */
    public static void aGallimimusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.GALLIMIMUS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Parasaurolophus. */
    public static void aParasaurolophusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.PARASAUROLOPHUS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Triceratops. */
    public static void aTriceratopsStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.TRICERATOPS.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Tyrannosaurus. */
    public static void aTyrannosaurusStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.TYRANNOSAURUS_REX.get());
    }

    /** {@link #stopsItsDrinkWhenTheWaterTurnsToLava} for the Velociraptor. */
    public static void aVelociraptorStopsItsDrinkWhenTheWaterTurnsToLava(GameTestHelper helper) {
        stopsItsDrinkWhenTheWaterTurnsToLava(helper, EntityInit.VELOCIRAPTOR.get());
    }

    // How an animal drinks. Each test runs the seven species, one after the other.

    /** One round of the clip fills the bar. */
    public static void theDrinkFlagIsOnForBlendPlusClip(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.standsAtThePool(ONE_ROUND_PERCENT))
                                .thenWaitUntil(drinker::assertHasDrunk)
                                .thenExecute(() -> drinker.assertDrankRounds(1)));
    }

    /**
     * The first sip comes with the last frame of the first round, and it is the share of the clip.
     */
    public static void theBarRisesAtTheRoundEndAndNotBefore(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.standsAtThePool(VERY_THIRSTY_PERCENT))
                                .thenWaitUntil(() ->
                                        helper.assertTrue(
                                                drinker.firstSip > 0,
                                                drinker.name() + " drinks nothing"))
                                .thenExecute(() -> {
                                    drinker.assertNear(
                                            drinker.firstSipTicks,
                                            BLEND_TICKS + drinker.clipTicks,
                                            1,
                                            "the ticks to the first sip");
                                    drinker.assertNear(
                                            drinker.firstSip,
                                            drinker.pointsOf(drinker.clipTicks),
                                            0.01,
                                            "the first sip");
                                }));
    }

    /** The pose of the drink stays on from round to round, so the clip has one blend only. */
    public static void aVeryThirstyAnimalDrinksASecondRound(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.standsAtThePool(0))
                                .thenWaitUntil(drinker::assertHasDrunk)
                                .thenExecute(() ->
                                        drinker.assertDrankRounds(drinker.numbers.roundsToFull)));
    }

    /**
     * A hit stops the drink when half of the clip has played. The water goes only after that, so
     * the animal does not begin a new drink.
     */
    public static void aStoppedDrinkKeepsWhatItDrank(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.standsAtThePool(VERY_THIRSTY_PERCENT))
                                .thenWaitUntil(drinker::assertIsInMidRound)
                                .thenExecute(drinker::isHit)
                                .thenIdle(SETTLE_TICKS)
                                .thenExecute(() -> helper.setBlock(POOL, Blocks.STONE))
                                .thenExecuteFor(2 * SCAN_TICKS, drinker::assertKeepsHalfASip));
    }

    /** The water goes when half of the clip has played. The half round gives nothing. */
    public static void aDrinkWhoseWaterGoesPaysNothing(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.standsAtThePool(VERY_THIRSTY_PERCENT))
                                .thenWaitUntil(drinker::assertIsInMidRound)
                                .thenExecute(() -> helper.setBlock(POOL, Blocks.STONE))
                                .thenIdle(SETTLE_TICKS)
                                .thenExecuteFor(2 * SCAN_TICKS, drinker::assertDrankNothing));
    }

    /**
     * Something takes the animal away when half of the clip has played. The water stays, but the
     * animal is not at it any more in the tick in which it would get its sip.
     */
    public static void anAnimalThatIsTakenAwayFromItsWaterDrinksNoMore(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.standsAtThePool(VERY_THIRSTY_PERCENT))
                                .thenWaitUntil(drinker::assertIsInMidRound)
                                .thenExecute(() -> drinker.isTakenTo(TAKEN_AWAY))
                                .thenExecuteAfter(1, drinker::assertDrankNothing)
                                .thenExecuteFor(2 * SCAN_TICKS, drinker::assertDrankNothing));
    }

    /**
     * When half of the clip has played, something turns the animal round. It stands at its water,
     * with its back to it, and gets nothing for the half round. The curve back in takes longer than
     * the test watches it.
     */
    public static void aStoppedDrinkPaysNothingInATickInWhichItCannotAct(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() ->
                                        drinker.standsWhereTheTestTurnsIt(VERY_THIRSTY_PERCENT))
                                .thenWaitUntil(drinker::assertIsInMidRound)
                                .thenExecute(drinker::turnsAway)
                                .thenExecuteAfter(1, drinker::assertDrankNothing)
                                .thenExecuteFor(2 * SCAN_TICKS, drinker::assertDrankNothing));
    }

    /** It walks to the pool, drinks, stands there for a while and strolls again. */
    public static void itStaysAtTheWater(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.walksToThePool(ONE_ROUND_PERCENT))
                                .thenWaitUntil(() -> {
                                    drinker.assertHasDrunk();
                                    helper.assertTrue(
                                            drinker.standsTicks > 0,
                                            drinker.name() + " does not stroll");
                                })
                                .thenExecute(drinker::assertStayed));
    }

    /** The old drink ended with a walk backward from the water. */
    public static void itDoesNotGoBackward(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.walksToThePool(ONE_ROUND_PERCENT))
                                .thenWaitUntil(() -> {
                                    drinker.assertHasDrunk();
                                    helper.assertTrue(
                                            drinker.ticksAfter >= FORWARD_TICKS,
                                            "it is at the water");
                                })
                                .thenExecute(() ->
                                        helper.assertTrue(
                                                drinker.blocksBack <= 0.05,
                                                drinker.name()
                                                        + " went back "
                                                        + drinker.blocksBack)));
    }

    /** On the long arena. It walks 20 blocks away, and it does not look at the water. */
    public static void itDoesNotTurnBackToItsWater(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.walksToThePool(ONE_ROUND_PERCENT))
                                .thenWaitUntil(drinker::assertHasDrunk)
                                .thenWaitUntil(() -> {
                                    drinker.walksAway();
                                    double away =
                                            Math.sqrt(
                                                    drinker.animal.distanceToSqr(
                                                            drinker.poolCentre()));
                                    helper.assertTrue(
                                            away >= FAR_BLOCKS,
                                            drinker.name() + " is " + away + " away");
                                })
                                .thenExecute(() ->
                                        helper.assertFalse(
                                                drinker.looksBack,
                                                drinker.name() + " looks at its water")));
    }

    /** It stands in water that is one block deep, and it goes nowhere to drink. */
    public static void aWadingAnimalDrinksWhereItStands(GameTestHelper helper) {
        WaterGameTests.Pond pond = WaterGameTests.Pond.pit(helper, 7, 17, 7, 17, 1);
        GameTestSequence steps = helper.startSequence();
        for (Drinker drinker : drinkers(helper, SPECIES)) {
            Vec3[] start = new Vec3[1];
            steps.thenExecute(
                            () -> {
                                drinker.appears(THIRSTY_PERCENT, BESIDE_POOL.below());
                                start[0] = drinker.animal.position();
                            })
                    .thenWaitUntil(drinker::assertHasStarted)
                    .thenExecute(() ->
                            helper.assertValueEqual(
                                    drinker.animal.waterMode(), Mode.WADE, "the water mode"))
                    .thenWaitUntil(drinker::assertHasDrunk)
                    .thenExecute(() -> {
                        double way = drinker.animal.position().distanceTo(start[0]);
                        helper.assertTrue(way < 1, drinker.name() + " went " + way + " blocks");
                        drinker.leaves();
                    });
        }
        steps.thenExecute(pond::end).thenSucceed();
    }

    /** It comes from 8 blocks away, so its body glides for some ticks when its walk ends. */
    public static void theClipStartsOnAStandingBody(GameTestHelper helper) {
        eachSpecies(
                helper,
                (steps, drinker) ->
                        steps.thenExecute(() -> drinker.walksToThePool(ONE_ROUND_PERCENT))
                                .thenWaitUntil(drinker::assertHasStarted)
                                .thenExecute(() -> {
                                    Vec3 start =
                                            helper.absoluteVec(Vec3.atBottomCenterOf(ON_ITS_WAY));
                                    double walked = drinker.animal.position().distanceTo(start);
                                    helper.assertTrue(
                                            walked > 3, drinker.name() + " walked only " + walked);
                                    helper.assertTrue(
                                            drinker.blocksAtStart < WALK_BLOCKS,
                                            drinker.name() + " moved " + drinker.blocksAtStart);
                                }));
    }

    /**
     * Two Triceratops with the same thirst. Their clips begin in one tick, and from then on one
     * brain runs in every 20th tick only. In each of these its bar is as full as the other one, but
     * for the water of 20 ticks.
     */
    public static void aDrinkOnABrainOfEvery20thTickFillsTheBarAsFastAsOnEveryTick(
            GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        PlacedBlocks pools =
                new PlacedBlocks(helper)
                        .water(POOL.getX(), POOL.getZ())
                        .water(SECOND_POOL.getX(), SECOND_POOL.getZ());
        DrivenDrinker onEach = new DrivenDrinker(helper, POOL);
        DrivenDrinker onEvery20th = new DrivenDrinker(helper, SECOND_POOL);
        int[] ticks = new int[1];
        pools.startSequence()
                .thenExecute(() -> {
                    onEach.appears();
                    onEvery20th.appears();
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            onEach.begins();
                            onEvery20th.begins();
                        })
                .thenWaitUntil(() -> {
                    onEach.runBrain();
                    onEvery20th.runBrain();
                    onEach.assertDrinks();
                    onEvery20th.assertDrinks();
                })
                .thenExecuteFor(
                        THREE_ROUNDS_TICKS,
                        () -> {
                            ticks[0]++;
                            onEach.runBrain();
                            if (ticks[0] % BRAIN_STRIDE == 0) {
                                onEvery20th.runBrain();
                                GrowthGameTests.assertNear(
                                        helper,
                                        onEvery20th.bar(),
                                        onEach.bar(),
                                        onEach.pointsOf(BRAIN_STRIDE),
                                        "the bar of the late brain after " + ticks[0] + " ticks");
                            }
                        })
                .thenExecute(() -> {
                    onEach.assertIsFull();
                    onEvery20th.assertIsFull();
                })
                .thenSucceed();
    }

    // A drink ends what is its own.

    /**
     * It walks to the pool and drinks. Meanwhile it gets a walk to another place. That one is still
     * there when the drink is over, and the animal goes.
     */
    public static void theEndOfADrinkKeepsAWalkThatAnotherBehaviourSet(GameTestHelper helper) {
        PlacedBlocks pool = new PlacedBlocks(helper).water(POOL.getX(), POOL.getZ());
        Drinker drinker = drinkers(helper, List.of(VELOCIRAPTOR)).getFirst();
        WalkOfAnother other = new WalkOfAnother(helper, BEYOND_POOL);
        pool.startSequence()
                .thenExecute(() -> {
                    drinker.walksToThePool(ONE_ROUND_PERCENT);
                    other.comesFor(drinker.animal);
                })
                .thenWaitUntil(drinker::assertHasDrunk)
                .thenExecute(other::assertWasKept)
                .thenWaitUntil(() -> other.assertIsWalked(0))
                .thenExecute(drinker::leaves)
                .thenSucceed();
    }

    /**
     * It looks at the pool on its way, and no more after its drink. In the drink of a second animal
     * something else sets a look at the same block, and that one stays.
     */
    public static void aLookAtWaterEndsWithItsWalkAndALookOfAnotherAtTheSameBlockStays(
            GameTestHelper helper) {
        PlacedBlocks pool = new PlacedBlocks(helper).water(POOL.getX(), POOL.getZ());
        List<Drinker> both = drinkers(helper, List.of(VELOCIRAPTOR, VELOCIRAPTOR));
        PlacedBlocks.Steps steps = pool.startSequence();
        for (Drinker drinker : both) {
            boolean isSecond = drinker == both.getLast();
            PositionTracker[] own = new PositionTracker[1];
            int[] lookTicks = new int[1];
            PositionTracker other = new BlockPosTracker(helper.absolutePos(POOL));
            steps.thenExecute(() -> drinker.walksToThePool(ONE_ROUND_PERCENT))
                    .thenWaitUntil(() -> {
                        own[0] = drinker.looksAt();
                        lookTicks[0] += own[0] == null ? 0 : 1;
                        helper.assertTrue(
                                lookTicks[0] >= WALKED_TICKS
                                        && own[0] != null
                                        && own[0].currentBlockPosition()
                                                .equals(other.currentBlockPosition()),
                                "it does not look at the pool on its way");
                    })
                    .thenWaitUntil(drinker::assertIsInMidRound)
                    .thenExecute(() -> {
                        helper.assertTrue(own[0] != other, "the two looks are one object");
                        if (isSecond) {
                            BrainUtil.setMemory(
                                    drinker.animal, MemoryModuleType.LOOK_TARGET, other);
                        }
                    })
                    .thenWaitUntil(drinker::assertHasDrunk)
                    .thenExecute(() -> {
                        helper.assertTrue(
                                drinker.looksAt() == (isSecond ? other : null),
                                "after its drink it looks at " + drinker.looksAt());
                        drinker.leaves();
                    });
        }
        steps.thenSucceed();
    }

    /** What an animal drank counts once, also when its activity is left after the drink. */
    public static void aDrinkThatStopsAfterItsClipBeganGivesItsPartialSipOnce(
            GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        PlacedBlocks pool = new PlacedBlocks(helper).water(POOL.getX(), POOL.getZ());
        DrivenDrinker drinker = new DrivenDrinker(helper, POOL);
        double[] sip = new double[1];
        pool.startSequence()
                .thenExecute(drinker::appears)
                .thenExecuteAfter(SETTLE_TICKS, drinker::begins)
                .thenWaitUntil(() -> {
                    drinker.runBrain();
                    drinker.assertDrinks();
                })
                .thenExecuteFor(MID_ROUND_TICKS, drinker::runBrain)
                .thenExecute(() -> {
                    drinker.assertRoseBy(0, 0);
                    drinker.stops();
                    sip[0] = drinker.pointsOf(MID_ROUND_TICKS - BLEND_TICKS);
                    drinker.assertRoseBy(sip[0], drinker.pointsOf(1));
                    sip[0] = drinker.rise();
                    drinker.assertKnowsItsWater(false);
                    helper.assertFalse(drinker.animal.isDrinking(), "its pose stays");
                    helper.assertFalse(isDrinking(drinker.animal), "its brain still drinks");
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            drinker.leavesItsActivity();
                            drinker.assertRoseBy(sip[0], 0);
                        })
                .thenSucceed();
    }

    /**
     * Two animals come to a stand at their water. One drink stops before its clip: it gives nothing
     * and takes nothing away. The other one stops after that and gives what its animal drank.
     */
    public static void aDrinkThatStopsBeforeItsClipGivesNothing(GameTestHelper helper) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        PlacedBlocks pools =
                new PlacedBlocks(helper)
                        .water(POOL.getX(), POOL.getZ())
                        .water(SECOND_POOL.getX(), SECOND_POOL.getZ());
        DrivenDrinker before = new DrivenDrinker(helper, POOL);
        DrivenDrinker after = new DrivenDrinker(helper, SECOND_POOL);
        pools.startSequence()
                .thenExecute(() -> {
                    before.appears();
                    after.appears();
                })
                .thenExecuteAfter(
                        SETTLE_TICKS,
                        () -> {
                            before.begins();
                            after.begins();
                            before.runBrain();
                            after.runBrain();
                            helper.assertTrue(
                                    isDrinking(before.animal) && !before.animal.isDrinking(),
                                    "its clip plays already");
                            before.stops();
                            helper.assertFalse(isDrinking(before.animal), "its brain still drinks");
                            before.assertKnowsItsWater(true);
                        })
                .thenWaitUntil(() -> {
                    after.runBrain();
                    after.assertDrinks();
                })
                .thenExecuteFor(MID_ROUND_TICKS, after::runBrain)
                .thenExecute(() -> {
                    after.stops();
                    after.assertRoseBy(
                            after.pointsOf(MID_ROUND_TICKS - BLEND_TICKS), after.pointsOf(1));
                    before.assertRoseBy(0, 0);
                    before.leavesItsActivity();
                    before.assertRoseBy(0, 0);
                })
                .thenSucceed();
    }

    /**
     * It walks to the pool and drinks, and half of its clip has played when it gets a prey. In that
     * tick, before its body moves, all of the drink is gone, and its water is paid. In the next
     * tick the library stops the drink itself. That changes nothing more.
     */
    public static void aHuntThatStartsInADrinkLeavesNoDrinkPoseAndNoWalkToTheWaterBeforeTheNextMove(
            GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        PlacedBlocks pool = new PlacedBlocks(helper).water(POOL.getX(), POOL.getZ());
        SteppedRaptor animal =
                SteppedRaptor.spawn(helper, savedNeeds(VERY_THIRSTY_PERCENT), ON_ITS_WAY);
        Mob cow = helper.spawnWithNoFreeWill(EntityTypes.COW, BEYOND_POOL);
        cow.setNoAi(true);
        int[] walkedTicks = new int[1];
        float[] bar = new float[1];
        pool.startSequence()
                .thenWaitUntil(() -> {
                    boolean walks =
                            walksTo(helper, animal, POOL)
                                    && animal.getNavigation().isInProgress()
                                    && animal.ownMoveControl().isWalking();
                    walkedTicks[0] += walks ? 1 : 0;
                    helper.assertTrue(
                            walkedTicks[0] >= WALKED_TICKS,
                            "it walked only " + walkedTicks[0] + " ticks to the water");
                })
                .thenWaitUntil(() -> helper.assertTrue(animal.isDrinking(), "it does not drink"))
                .thenExecute(() -> bar[0] = DinoNeedsUtils.getCurrentThirst(animal))
                .thenExecuteAfter(
                        MID_ROUND_TICKS - 1,
                        () -> {
                            helper.assertTrue(
                                    animal.isDrinking() && walksTo(helper, animal, POOL),
                                    "its drink does not hold its place");
                            helper.assertTrue(
                                    DinoNeedsUtils.getCurrentThirst(animal) == bar[0],
                                    "it has had a sip already");
                            animal.inNextTick(
                                    At.BRAIN, () -> BrainUtil.setTargetOfEntity(animal, cow));
                            animal.inNextTick(
                                    At.MOVE,
                                    () -> {
                                        assertLeftItsDrink(helper, animal);
                                        double points =
                                                DinoNeedsUtils.getMaxThirst(animal)
                                                        / (20 * VELOCIRAPTOR.secondsToFull);
                                        float now = DinoNeedsUtils.getCurrentThirst(animal);
                                        GrowthGameTests.assertNear(
                                                helper,
                                                now - bar[0],
                                                (MID_ROUND_TICKS - BLEND_TICKS) * points,
                                                1.5 * points,
                                                "the water of its broken drink");
                                        bar[0] = now;
                                    });
                        })
                .thenExecuteAfter(1, () -> animal.assertSteps(helper))
                .thenExecuteAfter(1, () -> assertFightsOn(helper, animal, cow, bar[0]))
                .thenSucceed();
    }

    /**
     * It walks through water that is one block deep, and it gets thirsty just before the edge of a
     * block. In the next tick it knows what to do, and in the one after that its drink starts. The
     * step of that tick takes it out of the block at which its drink holds its place. Its walk ends
     * all the same, far from its goal. The walk is one of the core, because a stroll would end when
     * the idle activity is left, one tick before the drink.
     */
    public static void aWaderThatStartsToDrinkBeforeABlockEdgeDoesNotWalkOn(GameTestHelper helper) {
        SteppedRaptor.prepare(helper);
        WaterGameTests.Pond.pit(helper, 3, 21, 9, 15, 1);
        Stroller stroller =
                new Stroller(helper, POND_START, POND_GOAL, BodyRuleGameTests.newOwnerOfCore());
        Dinosaur animal = stroller.animal;
        BlockPos[] block = new BlockPos[1];
        Vec3[] place = new Vec3[1];
        helper.startSequence()
                .thenExecuteAfter(
                        LandPathGameTests.STAND_TICKS,
                        () -> {
                            stroller.strolls();
                            // The sensor keeps the water to which an animal walks. So no scan of
                            // it gives the animal a walk to other water.
                            BrainUtil.setMemory(
                                    animal,
                                    MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                                    helper.absolutePos(POND_GOAL));
                        })
                .thenWaitUntil(() -> {
                    stroller.assertStrolls();
                    stroller.assertIsTwoStepsBeforeABlockEdge();
                })
                .thenExecute(() -> {
                    helper.assertValueEqual(animal.waterMode(), Mode.WADE, "the water mode");
                    block[0] = animal.blockPosition();
                    BabyGameTests.makeThirsty(animal);
                    animal.ladderGates().mark();
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(isDrinking(animal), "it drinks a tick too early");
                            helper.assertValueEqual(
                                    animal.blockPosition(),
                                    block[0],
                                    "the block of its first step");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(isDrinking(animal), "it does not start to drink");
                            helper.assertFalse(
                                    animal.blockPosition().equals(block[0]),
                                    "its step did not cross the edge of its block");
                        })
                .thenExecuteAfter(
                        COME_TO_REST_TICKS,
                        () -> {
                            helper.assertTrue(
                                    animal.getNavigation().getPath() == null,
                                    "it still walks to " + animal.getNavigation().getPath());
                            place[0] = animal.position();
                        })
                .thenExecuteFor(
                        SCAN_TICKS,
                        () -> {
                            helper.assertTrue(animal.isDrinking(), "it does not drink");
                            double way = animal.position().distanceTo(place[0]);
                            helper.assertTrue(
                                    way < WALK_BLOCKS, "it went " + way + " blocks in its drink");
                        })
                .thenSucceed();
    }

    /** At the first line of its move control, in the tick in which its activity was left. */
    private static void assertLeftItsDrink(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(animal.getBrain().isActive(Activity.FIGHT), "its brain is in no fight");
        helper.assertFalse(animal.isDrinking(), "it still has its drinking pose");
        helper.assertFalse(isDrinking(animal), "its brain still drinks");
        helper.assertFalse(
                BrainUtil.hasMemory(animal, MemoryModuleType.WALK_TARGET),
                "it still walks to the water");
        helper.assertTrue(animal.getNavigation().getPath() == null, "it still has a path");
        helper.assertFalse(animal.orderProgress().isRunning(), "its order goes on");
    }

    /** One tick later: the fight has begun its walk, and the drink has stopped. */
    private static void assertFightsOn(
            GameTestHelper helper, Dinosaur animal, Mob prey, float bar) {
        helper.assertTrue(
                DinoNeedsUtils.getCurrentThirst(animal) == bar,
                "its drink was paid again: " + DinoNeedsUtils.getCurrentThirst(animal));
        helper.assertFalse(animal.isDrinking() || isDrinking(animal), "it drinks again");
        helper.assertTrue(
                helper.absolutePos(POOL).equals(foundWater(animal)), "it has forgotten its water");
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        PositionTracker look = BrainUtil.getMemory(animal, MemoryModuleType.LOOK_TARGET);
        helper.assertTrue(ChaseWalk.follows(animal, prey), "it does not walk to its prey");
        helper.assertTrue(
                look instanceof EntityTracker tracker && tracker.getEntity() == prey,
                "it looks at " + look);
        Owner fighter = animal.ledger().ownerOf(Slot.WALK, walk);
        helper.assertTrue(
                fighter != null
                        && fighter.kind() == Kind.FIGHT
                        && animal.ledger().ownerOf(Slot.LOOK, look) == fighter,
                "its walk and its look are not those of the fight");
    }

    /** Runs the steps for one species after the other, each at a new pool. */
    private static void eachSpecies(
            GameTestHelper helper, BiConsumer<GameTestSequence, Drinker> scene) {
        PlacedBlocks pool = new PlacedBlocks(helper).water(POOL.getX(), POOL.getZ());
        GameTestSequence steps = helper.startSequence();
        for (Drinker drinker : drinkers(helper, SPECIES)) {
            steps.thenExecute(() -> helper.setBlock(POOL, Blocks.WATER));
            scene.accept(steps, drinker);
            steps.thenExecute(drinker::leaves);
        }
        steps.thenExecute(pool::remove).thenSucceed();
    }

    private static List<Drinker> drinkers(GameTestHelper helper, List<Numbers> species) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        List<Drinker> drinkers =
                species.stream().map(numbers -> new Drinker(helper, numbers)).toList();
        helper.onEachTick(() -> drinkers.forEach(Drinker::watch));
        return drinkers;
    }

    /**
     * The brain forgets water that turned to lava, in three cases, and the animal then drinks real
     * water.
     *
     * <ul>
     *   <li>Not thirsty, so neither the walk nor the drink reads the spot: the sensor alone forgets
     *       it, and no later scan brings it back.
     *   <li>Beside the spot, and thirsty from the tick in which the water turns to lava: for the
     *       length of a drink the animal neither drinks nor walks there. The next scan forgets the
     *       spot: with no water to go to, no walk and no drink reads it. Before the fix the sensor
     *       kept the spot for good and the drink checked only the distance, so it drank the lava.
     *   <li>Thirsty, on its way to water too far off to drink from: the walk ends.
     * </ul>
     */
    private static void doesNotDrinkWhereWaterTurnedToLava(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = besidePool(helper, type, Blocks.WATER, FULL_PERCENT);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenWaitUntil(() -> checkFound(helper, animal, POOL))
                        .thenExecute(() -> helper.setBlock(POOL, Blocks.LAVA))
                        .thenIdle(SCAN_TICKS + SETTLE_TICKS)
                        .thenExecuteFor(2 * SCAN_TICKS, () -> checkHoldsNoSpot(helper, animal))
                        .thenExecute(() -> helper.setBlock(POOL, Blocks.WATER))
                        .thenWaitUntil(() -> checkFound(helper, animal, POOL))
                        .thenExecute(() -> makeThirstyAsWaterTurnsToLava(helper, animal))
                        .thenExecuteFor(
                                SCAN_TICKS + SETTLE_TICKS,
                                () -> checkLeavesLava(helper, animal, POOL, thirstyBar(animal)))
                        .thenExecuteFor(DRINK_TICKS, () -> checkIgnoresLava(helper, animal, POOL))
                        .thenExecute(() -> helper.setBlock(FAR_POOL, Blocks.WATER))
                        .thenWaitUntil(() -> checkWalksTo(helper, animal, FAR_POOL))
                        .thenExecute(() -> helper.setBlock(FAR_POOL, Blocks.LAVA))
                        .thenIdle(SETTLE_TICKS)
                        .thenExecuteFor(
                                2 * SCAN_TICKS, () -> checkIgnoresLava(helper, animal, FAR_POOL));
        endWithADrinkOfWater(helper, sequence, animal);
    }

    /** Turns the water that the brain holds to lava and makes the animal thirsty, in one tick. */
    private static void makeThirstyAsWaterTurnsToLava(GameTestHelper helper, Dinosaur animal) {
        helper.setBlock(POOL, Blocks.LAVA);
        DinoNeedsUtils.setCurrentThirst(animal, thirstyBar(animal));
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_THIRSTY.get(), true);
    }

    /**
     * A thirsty animal beside lava alone never takes it for water. A guard: the sensor's block test
     * refused lava before the fix too.
     */
    private static void neverPicksLavaAsADrinkSpot(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = besidePool(helper, type, Blocks.LAVA, THIRSTY_PERCENT);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteFor(
                                2 * SCAN_TICKS, () -> checkIgnoresLava(helper, animal, POOL));
        endWithADrinkOfWater(helper, sequence, animal);
    }

    /**
     * Water that turns to lava during a drink ends the drink: the animal stops at once, and its
     * thirst bar does not rise any more, also not for the round that it did not end. It stays
     * thirsty, so it drinks again when the water is back.
     */
    private static void stopsItsDrinkWhenTheWaterTurnsToLava(
            GameTestHelper helper, EntityType<? extends Dinosaur> type) {
        Dinosaur animal = besidePool(helper, type, Blocks.WATER, THIRSTY_PERCENT);
        float[] bar = new float[1];
        GameTestSequence sequence =
                helper.startSequence()
                        .thenWaitUntil(() -> checkDrinks(helper, animal))
                        .thenIdle(HALF_DRINK_TICKS)
                        .thenExecute(() -> checkDrinks(helper, animal))
                        .thenExecute(() -> {
                            helper.setBlock(POOL, Blocks.LAVA);
                            bar[0] = DinoNeedsUtils.getCurrentThirst(animal);
                        })
                        .thenIdle(SETTLE_TICKS)
                        .thenExecuteFor(
                                DRINK_TICKS, () -> checkIgnoresLava(helper, animal, POOL, bar[0]));
        endWithADrinkOfWater(helper, sequence, animal);
    }

    /**
     * Ends a test of lava: the pool becomes water, and the animal drinks until its thirst bar
     * rises. So it was thirsty, near enough and free to drink all the time, and only the lava held
     * it back.
     */
    private static void endWithADrinkOfWater(
            GameTestHelper helper, GameTestSequence sequence, Dinosaur animal) {
        float[] bar = new float[1];
        sequence.thenExecute(
                        () -> {
                            helper.setBlock(POOL, Blocks.WATER);
                            bar[0] = DinoNeedsUtils.getCurrentThirst(animal);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                DinoNeedsUtils.getCurrentThirst(animal) > bar[0],
                                "the animal does not drink the water"))
                .thenSucceed();
    }

    /**
     * Loads a {@code type} with this thirst, in percent, beside a pool of {@code fluid} and holds
     * it there.
     */
    private static Dinosaur besidePool(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            Block fluid,
            float thirstPercent) {
        WalkScenes.requireClockChangeAllowed(helper);
        WalkScenes.removeLeftoverDinosaurs(helper);
        helper.setTime(MORNING);
        // The floor is one block thick; without a bed the fluid runs out below the arena.
        helper.setBlock(POOL.below(), Blocks.STONE);
        helper.setBlock(FAR_POOL.below(), Blocks.STONE);
        helper.setBlock(POOL, fluid);

        Dinosaur animal = load(helper, type, thirstPercent, BESIDE_POOL);
        WalkScenes.face(animal, Direction.EAST.toYRot());
        animal.addEffect(
                new MobEffectInstance(
                        MobEffects.FIRE_RESISTANCE, MobEffectInstance.INFINITE_DURATION));
        MoveMetrics.noStandingTurn(helper, animal);
        Vec3 place = animal.position();
        helper.onEachTick(() -> animal.setPos(place));
        return animal;
    }

    /**
     * Loads an adult whose needs change only by a drink: it has no hunger and thirst time left in a
     * day that is not new. The test sets the clock to {@link #MORNING} first.
     */
    static Dinosaur load(
            GameTestHelper helper,
            EntityType<? extends Dinosaur> type,
            float thirstPercent,
            BlockPos pos) {
        return WalkScenes.loadDinosaur(helper, type, savedNeeds(thirstPercent), pos);
    }

    /** The save data of {@link #load}. It names no hunger, so the bar is full after a tick. */
    static CompoundTag savedNeeds(float thirstPercent) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(DAY_COUNT_KEY, DAY);
        tag.putFloat(THIRST_BAR_KEY, thirstPercent);
        DinosaurSaveGameTests.putTimes(tag, HUNGER_TIMES_KEY, List.of());
        DinosaurSaveGameTests.putTimes(tag, THIRST_TIMES_KEY, List.of());
        return tag;
    }

    /** {@link #checkIgnoresLava} for an animal that has drunk nothing yet. */
    private static void checkIgnoresLava(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        checkIgnoresLava(helper, animal, pool, thirstyBar(animal));
    }

    /** The animal holds no drink spot, does not walk to the lava in {@code pool}, or drink it. */
    private static void checkIgnoresLava(
            GameTestHelper helper, Dinosaur animal, BlockPos pool, float bar) {
        checkHoldsNoSpot(helper, animal);
        checkLeavesLava(helper, animal, pool, bar);
    }

    /** The animal does not walk to the lava in {@code pool}, or drink it. */
    private static void checkLeavesLava(
            GameTestHelper helper, Dinosaur animal, BlockPos pool, float bar) {
        helper.assertFalse(walksTo(helper, animal, pool), "the animal walks to the lava");
        checkDoesNotDrink(helper, animal, bar);
    }

    private static void checkHoldsNoSpot(GameTestHelper helper, Dinosaur animal) {
        BlockPos spot = foundWater(animal);
        // The water of a test beside this one stays, and the animal may find it.
        helper.assertTrue(
                spot == null || !helper.getBounds().contains(Vec3.atCenterOf(spot)),
                "the animal's brain holds a drink spot: " + spot);
    }

    /** The animal lives, is not in a drink, and its thirst bar did not rise above {@code bar}. */
    private static void checkDoesNotDrink(GameTestHelper helper, Dinosaur animal, float bar) {
        helper.assertTrue(animal.isAlive(), "the animal died");
        helper.assertFalse(isDrinking(animal), "the animal drinks the lava");
        float thirst = DinoNeedsUtils.getCurrentThirst(animal);
        helper.assertTrue(thirst <= bar, "the lava filled the thirst bar to " + thirst);
    }

    /** The thirst bar of the animal at {@link #THIRSTY_PERCENT}. */
    private static float thirstyBar(Dinosaur animal) {
        return THIRSTY_PERCENT / FULL_PERCENT * DinoNeedsUtils.getMaxThirst(animal);
    }

    private static void checkDrinks(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(isDrinking(animal), "the animal does not drink the water");
    }

    private static void checkFound(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        helper.assertTrue(
                helper.absolutePos(pool).equals(foundWater(animal)),
                "the animal does not find the water");
    }

    private static void checkWalksTo(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        helper.assertTrue(
                walksTo(helper, animal, pool), "the thirsty animal does not walk to the water");
    }

    private static boolean isDrinking(Dinosaur animal) {
        return BrainUtil.hasMemory(animal, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    /** Whether {@code pool} is the block that the animal's brain walks to. */
    private static boolean walksTo(GameTestHelper helper, Dinosaur animal, BlockPos pool) {
        WalkTarget walk = BrainUtil.getMemory(animal, MemoryModuleType.WALK_TARGET);
        return walk != null
                && walk.getTarget().currentBlockPosition().equals(helper.absolutePos(pool));
    }

    /** The drink spot that the animal's brain holds, or null. */
    private static @Nullable BlockPos foundWater(Dinosaur animal) {
        return BrainUtil.getMemory(animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get());
    }

    /**
     * A thirsty Triceratops at a pool of its own, whose brain runs when the test says so. It has no
     * AI, so its drink is all that it does.
     */
    static final class DrivenDrinker {
        /** The clip time that fills an empty bar. */
        private static final double SECONDS_TO_FULL = 21;

        private final GameTestHelper helper;
        private final BlockPos pool;
        private final Drink<Dinosaur> drink = new Drink<>(Activity.IDLE);
        private @Nullable Dinosaur animal;
        private float firstBar;

        DrivenDrinker(GameTestHelper helper, BlockPos pool) {
            this.helper = helper;
            this.pool = pool;
        }

        void appears() {
            this.helper.setTime(MORNING);
            this.animal =
                    load(
                            this.helper,
                            EntityInit.TRICERATOPS.get(),
                            VERY_THIRSTY_PERCENT,
                            this.pool.offset(-1, 1, 0));
            this.animal.setNoAi(true);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
        }

        Dinosaur animal() {
            return this.animal;
        }

        /** Starts the drink. The first tick of the animal has set its bars. */
        void begins() {
            this.firstBar = this.bar();
            BrainUtil.setMemory(
                    this.animal,
                    MemoryModuleTypeInit.HAS_FOUND_WATER.get(),
                    this.helper.absolutePos(this.pool));
            ServerLevel level = this.helper.getLevel();
            this.helper.assertTrue(
                    this.drink.tryStart(level, this.animal, level.getGameTime()),
                    "the drink does not start");
        }

        void runBrain() {
            if (this.drink.getStatus() == Behavior.Status.RUNNING) {
                ServerLevel level = this.helper.getLevel();
                this.drink.tickOrStop(level, this.animal, level.getGameTime());
            }
        }

        /** As when the animal leaves the activity of the drink and nothing let go of it before. */
        void stops() {
            ServerLevel level = this.helper.getLevel();
            this.drink.doStop(level, this.animal, level.getGameTime());
        }

        /** The ledger of the animal hears that the activity of the drink is left. */
        void leavesItsActivity() {
            long now = this.helper.getLevel().getGameTime();
            this.animal.ledger().release(Activity.IDLE, now, (slot, value) -> {});
        }

        float bar() {
            return DinoNeedsUtils.getCurrentThirst(this.animal);
        }

        /** The points that its bar rose by since the start of the drink. */
        double rise() {
            return this.bar() - this.firstBar;
        }

        void assertRoseBy(double points, double tolerance) {
            GrowthGameTests.assertNear(
                    this.helper, this.rise(), points, 0.01 + tolerance, "the water in its bar");
        }

        void assertKnowsItsWater(boolean expected) {
            this.helper.assertValueEqual(
                    BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.HAS_FOUND_WATER.get()),
                    expected,
                    "whether it knows its water");
        }

        /** The thirst points for so many ticks of the clip. */
        double pointsOf(int ticks) {
            return DinoNeedsUtils.getMaxThirst(this.animal) * ticks / (20 * SECONDS_TO_FULL);
        }

        void assertDrinks() {
            this.helper.assertTrue(this.animal.isDrinking(), "its clip does not play yet");
        }

        void assertIsFull() {
            this.helper.assertTrue(
                    DinoNeedsUtils.isThirstFull(this.animal), "its bar is at " + this.bar());
            this.helper.assertFalse(this.animal.isDrinking(), "it drinks on");
        }
    }

    /**
     * A walk that something else gives an animal while it drinks or eats. A drink and a meal hold
     * their place in each tick, so the animal gets the walk after each tick of its clip, always the
     * same object. In the tick in which the pose ends it gets none, so what its brain holds then is
     * what the stop has left.
     */
    static final class WalkOfAnother {
        /** An animal that went this much nearer to the goal walks there, in blocks. */
        private static final double NEARER_BLOCKS = 3;

        private final GameTestHelper helper;
        private final WalkTarget walk;
        private @Nullable Dinosaur animal;

        /** The last walk of the animal to its water or its food. */
        private @Nullable WalkTarget own;

        private Vec3 last = Vec3.ZERO;
        private int walkedTicks;
        private boolean isSet;
        private int ticksAfter;

        /** How far it is to the goal when the pose ends, in blocks. */
        private double blocksAtEnd;

        WalkOfAnother(GameTestHelper helper, BlockPos goal) {
            this.helper = helper;
            this.walk = new WalkTarget(helper.absolutePos(goal), 1, 1);
            helper.onEachTick(this::watch);
        }

        /** The animal still has to walk to its water or its food. */
        void comesFor(Dinosaur newAnimal) {
            this.animal = newAnimal;
            this.last = newAnimal.position();
        }

        /** One tick, after the tick of the animal. */
        private void watch() {
            if (this.animal == null || this.animal.isRemoved()) {
                return;
            }
            WalkTarget now = BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET);
            if (this.animal.isDrinking() || this.animal.isEating()) {
                this.isSet = true;
                BrainUtil.setMemory(this.animal, MemoryModuleType.WALK_TARGET, this.walk);
            } else if (this.isSet) {
                this.watchAfter(now);
            } else if (now != null && this.animal.position().distanceTo(this.last) >= WALK_BLOCKS) {
                this.own = now;
                this.walkedTicks++;
            }
            this.last = this.animal.position();
        }

        private void watchAfter(@Nullable WalkTarget now) {
            if (this.ticksAfter == 0) {
                this.helper.assertTrue(now == this.walk, "the stop left the walk " + now);
                this.blocksAtEnd = this.blocksToGoal();
            }
            this.ticksAfter++;
        }

        private double blocksToGoal() {
            return this.animal.position().distanceTo(this.walk.getTarget().currentPosition());
        }

        /** Its drink or its meal is over, and the walk was there then. */
        void assertWasKept() {
            this.helper.assertTrue(
                    this.walkedTicks >= WALKED_TICKS && this.own != this.walk,
                    "it walked only " + this.walkedTicks + " ticks to its water or its food");
            this.helper.assertTrue(this.ticksAfter > 0, "it still drinks or eats");
        }

        /** The animal is on that walk so many ticks after its drink or its meal. */
        void assertIsWalked(int leastTicks) {
            double nearer = this.blocksAtEnd - this.blocksToGoal();
            this.helper.assertTrue(
                    this.ticksAfter >= leastTicks && nearer >= NEARER_BLOCKS,
                    "it went only " + nearer + " blocks in " + this.ticksAfter + " ticks");
            this.helper.assertTrue(
                    BrainUtil.getMemory(this.animal, MemoryModuleType.WALK_TARGET) == this.walk,
                    "it goes to another place");
        }
    }

    /** An animal of one species at its drink, and what a client sees of it in each tick. */
    private static final class Drinker {
        private final GameTestHelper helper;
        private final Numbers numbers;
        private @Nullable Dinosaur animal;

        /** Where the test holds the animal; null for one that walks as it wants. */
        private @Nullable Vec3 held;

        private Vec3 last = Vec3.ZERO;
        private float firstBar;

        private int drinks;
        private int drinkTicks;
        private int clipTicks;
        private double blocksAtStart;
        private int firstSipTicks;
        private float firstSip;

        // After the drink.
        private int ticksAfter;
        private int standsTicks;
        private double blocksBack;
        private boolean looksBack;

        Drinker(GameTestHelper helper, Numbers numbers) {
            this.helper = helper;
            this.numbers = numbers;
        }

        /** It cannot walk, so only the clock of its drink counts. */
        void standsAtThePool(float thirstPercent) {
            standsWhereTheTestTurnsIt(thirstPercent);
            MoveMetrics.noStandingTurn(this.helper, this.animal);
        }

        /** As {@link #standsAtThePool}, with no watch of its turns. */
        void standsWhereTheTestTurnsIt(float thirstPercent) {
            isPut(thirstPercent, BESIDE_POOL);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
            this.held = this.animal.position();
        }

        /** The test holds it at a new place. */
        void isTakenTo(BlockPos pos) {
            this.held = this.helper.absoluteVec(Vec3.atBottomCenterOf(pos));
            this.animal.setPos(this.held);
        }

        /** It faces the pool: beside a Brachiosaurus that lies inside its smallest circle. */
        void walksToThePool(float thirstPercent) {
            appears(thirstPercent, ON_ITS_WAY);
            WalkScenes.face(this.animal, Direction.EAST.toYRot());
        }

        void appears(float thirstPercent, BlockPos pos) {
            isPut(thirstPercent, pos);
            MoveMetrics.noStandingTurn(this.helper, this.animal);
        }

        /** Each species starts in the morning, before the sleep windows. */
        private void isPut(float thirstPercent, BlockPos pos) {
            this.helper.setTime(MORNING);
            this.animal = load(this.helper, this.numbers.type.get(), thirstPercent, pos);
            this.last = this.animal.position();
            this.firstBar = DinoNeedsUtils.getCurrentThirst(this.animal);
        }

        void leaves() {
            this.animal.discard();
        }

        /** Sends the animal away again and again: the library ends a long walk before its end. */
        void walksAway() {
            if (!BrainUtil.hasMemory(this.animal, MemoryModuleType.WALK_TARGET)) {
                BlockPos goal = this.helper.absolutePos(FAR_FROM_POOL);
                BrainUtil.setMemory(
                        this.animal, MemoryModuleType.WALK_TARGET, new WalkTarget(goal, 1, 1));
            }
        }

        /** One tick, after the tick of the animal. */
        void watch() {
            if (this.animal == null || this.animal.isRemoved()) {
                return;
            }
            Vec3 move = this.animal.position().subtract(this.last);
            if (this.animal.isDrinking()) {
                watchDrink(move);
            } else if (this.drinks > 0) {
                watchAfter(move);
            }
            if (this.held != null) {
                this.animal.setPos(this.held);
            }
            this.last = this.animal.position();
        }

        private void watchDrink(Vec3 move) {
            if (this.drinkTicks == 0) {
                this.drinks++;
                this.clipTicks = clipOf(this.animal);
                this.blocksAtStart = move.horizontalDistance();
            }
            float sip = DinoNeedsUtils.getCurrentThirst(this.animal) - this.firstBar;
            if (this.firstSip == 0 && sip > 0) {
                this.firstSip = sip;
                this.firstSipTicks = this.drinkTicks;
            }
            this.drinkTicks++;
        }

        private void watchAfter(Vec3 move) {
            this.ticksAfter++;
            Vec3 facing = Vec3.directionFromRotation(0, this.animal.yBodyRot);
            this.blocksBack += Math.max(0, -move.dot(facing));
            this.looksBack |=
                    BrainUtil.getMemory(this.animal, MemoryModuleType.LOOK_TARGET)
                                    instanceof BlockPosTracker look
                            && look.currentBlockPosition().equals(this.helper.absolutePos(POOL));
            if (this.standsTicks == 0
                    && BrainUtil.hasMemory(this.animal, MemoryModuleType.WALK_TARGET)) {
                this.standsTicks = this.ticksAfter - 1;
            }
        }

        private @Nullable PositionTracker looksAt() {
            return BrainUtil.getMemory(this.animal, MemoryModuleType.LOOK_TARGET);
        }

        void assertHasStarted() {
            this.helper.assertTrue(this.drinks > 0, name() + " does not drink");
        }

        /** Half of the clip of the first round has played. */
        void assertIsInMidRound() {
            assertHasStarted();
            this.helper.assertTrue(
                    this.drinkTicks >= BLEND_TICKS + this.clipTicks / 2, name() + " drinks on");
        }

        /** The drink is over, and the animal is full. */
        void assertHasDrunk() {
            assertHasStarted();
            this.helper.assertTrue(this.ticksAfter > 0, name() + " still drinks");
            this.helper.assertTrue(
                    DinoNeedsUtils.isThirstFull(this.animal), name() + " is not full");
            this.helper.assertFalse(isThirsty(), name() + " is still thirsty");
        }

        void assertDrankRounds(int rounds) {
            assertNear(
                    this.drinkTicks,
                    BLEND_TICKS + rounds * this.clipTicks,
                    1,
                    "the ticks in which it drinks");
            this.helper.assertValueEqual(this.drinks, 1, "the drinks of " + name());
            this.helper.assertValueEqual(
                    this.animal.actionVariant(), -1, "the clip of " + name() + " after its drink");
        }

        void assertKeepsHalfASip() {
            // One tick more or less.
            assertStoppedWith(pointsOf(this.clipTicks / 2), 1.5 * pointsOf(1), "half a sip");
        }

        /** It flinches, and a flinch ends the drink. */
        void isHit() {
            this.animal.hurtServer(
                    this.helper.getLevel(), this.animal.damageSources().generic(), 1);
            this.helper.assertTrue(this.animal.isInterrupted(), name() + " does not flinch");
        }

        void turnsAway() {
            WalkScenes.turnTo(this.animal, Direction.WEST.toYRot());
        }

        void assertDrankNothing() {
            assertStoppedWith(0, 0.01, "the sip of an animal that has no water in its reach");
        }

        private void assertStoppedWith(double points, double tolerance, String what) {
            float sip = DinoNeedsUtils.getCurrentThirst(this.animal) - this.firstBar;
            assertNear(sip, points, tolerance, what);
            this.helper.assertFalse(this.animal.isDrinking(), name() + " still drinks");
            this.helper.assertTrue(isThirsty(), name() + " is not thirsty any more");
        }

        void assertStayed() {
            int most = Math.max(STROLL_AGAIN_TICKS, this.numbers.mostStay + 20);
            this.helper.assertTrue(
                    this.standsTicks >= this.numbers.leastStay && this.standsTicks <= most,
                    name() + " stands for " + this.standsTicks + " ticks at its water");
        }

        /** The thirst points for so many ticks of the clip. */
        double pointsOf(int ticks) {
            double maximum = DinoNeedsUtils.getMaxThirst(this.animal);
            return maximum * ticks / (20 * this.numbers.secondsToFull);
        }

        void assertNear(double actual, double expected, double tolerance, String what) {
            GrowthGameTests.assertNear(
                    this.helper, actual, expected, tolerance, what + ", " + name());
        }

        private boolean isThirsty() {
            return BrainUtil.hasMemory(this.animal, MemoryModuleTypeInit.IS_THIRSTY.get());
        }

        Vec3 poolCentre() {
            return this.helper.absoluteVec(Vec3.atCenterOf(POOL));
        }

        String name() {
            return this.animal.drawnModel().getPath();
        }

        /** The length of the clip that the server picked, from the animation files. */
        private static int clipOf(Dinosaur animal) {
            String model = animal.drawnModel().getPath();
            return switch (model) {
                case "brachiosaurus" -> 251;
                case "brachiosaurus_sorna" -> animal.actionVariant() == 0 ? 415 : 436;
                case "dilophosaurus" -> 80;
                case "gallimimus" -> 100;
                case "parasaurolophus" -> 144;
                case "triceratops" -> 142;
                case "tyrannosaurus_rex", "tyrannosaurus_rex_male" -> 200;
                case "velociraptor" -> 132;
                case "velociraptor_sorna" -> 134;
                default -> throw new IllegalStateException("No drink clip known for " + model);
            };
        }
    }
}
