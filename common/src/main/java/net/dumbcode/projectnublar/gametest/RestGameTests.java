package net.dumbcode.projectnublar.gametest;

import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.gametest.HuntRungGameTests.NoHunt;
import net.dumbcode.projectnublar.gametest.LadderGameTests.Lying;
import net.dumbcode.projectnublar.gametest.TestRungs.Recorder;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.Behavior;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the rest rung of the dinosaur brain (F2.3): which animal lies down, which one stays
 * up, and when a rest ends. Run a test with {@code /test run projectnublar:<name>}, where the name
 * is the method name in lower case.
 *
 * <p>The animals are real Velociraptors, whose needs change only by what they eat and drink. A test
 * sets the clock, so it needs an environment of its own.
 */
public final class RestGameTests {
    /** The tired line of a Velociraptor, in percent of its stamina. */
    private static final float TIRED_LINE = 40;

    /** The stamina of an animal that is not tired any more, and that has not rested to the end. */
    private static final float ABOVE_LINE = 45;

    private static final float WORN_OUT = 30;

    /** Hungry, and far from urgent. */
    private static final float PECKISH = 60;

    /** An animal that is so much farther on walks. */
    private static final double WALKED_BLOCKS = 3;

    /** From the load of a hungry hunter to its first walk for prey, and a few steps of that. */
    private static final int BEFORE_BED_TICKS = 60;

    /** An animal that may sleep would lie down long before this. */
    private static final int AWAKE_TICKS = 200;

    /** In {@link #AWAKE_TICKS} a stroll without a stop is 29 blocks long. */
    private static final double ROAMED_BLOCKS = 10;

    private static final int SLEEP_ON_TICKS = 100;

    /** A rest gives the first stamina back after 20 ticks. */
    private static final int BEFORE_RECOVERY_TICKS = 10;

    /** How long the lie-down of a rest lasts whose brain is the test. */
    private static final int LIE_DOWN_TICKS = 10;

    private RestGameTests() {
        throw new AssertionError("No RestGameTests instances");
    }

    // Hungry and tired, or at bedtime.

    /** It rests to its full stamina, and then it hunts the pig that it saw all the time. */
    public static void aTiredHungryHunterRestsFirst(GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        Mob pig = HuntRungGameTests.stillPig(helper, HuntRungGameTests.at(3));
        Dinosaur hunter =
                LadderGameTests.tiredRaptor(
                        helper, LadderGameTests.bars(LadderGameTests.HALF, LadderGameTests.FULL));
        NoHunt noHunt = new NoHunt(helper);
        noHunt.begin(hunter);
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            helper.assertTrue(DinoNeedsUtils.isHungry(hunter), "it is not hungry");
                            helper.assertTrue(
                                    LadderGameTests.knows(
                                            hunter, MemoryModuleTypeInit.HUNTING.get()),
                                    "it does not want to hunt");
                        })
                        // Its rest ends in the tick after that, and then the hunt is due.
                        .thenWaitUntil(() -> assertIsFullyRested(helper, hunter))
                        .thenExecute(noHunt::end)
                        .thenWaitUntil(
                                () -> helper.assertTrue(hunter.isRising(), "it does not get up"))
                        .thenExecute(() -> assertIsFullyRested(helper, hunter));
        HuntRungGameTests.thenChases(helper, steps, () -> hunter, () -> pig).thenSucceed();
    }

    /** Right before its bedtime it still looks for prey. */
    public static void atBedtimeAHungryCarnivoreWithNoFoodLiesDown(GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, LadderGameTests.SLEEP_TIME - BEFORE_BED_TICKS);
        Dinosaur hunter =
                HuntRungGameTests.hunter(
                        helper, LadderGameTests.HALF, LadderGameTests.FULL, LadderGameTests.MIDDLE);
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                HuntRungGameTests.looksForPrey(hunter),
                                "it does not look for prey"))
                .thenExecute(() -> {
                    LadderGameTests.assertInRung(helper, hunter, DinoActivity.HUNT);
                    helper.assertTrue(
                            clock(helper) < LadderGameTests.SLEEP_TIME, "its bedtime is over");
                })
                .thenWaitUntil(() -> helper.assertTrue(Rest.isDown(hunter), "it stays up"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            clock(helper) >= LadderGameTests.SLEEP_TIME,
                            "it lies down before its bedtime");
                    helper.assertTrue(DinoNeedsUtils.isHungry(hunter), "it is not hungry");
                })
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, hunter))
                .thenExecuteFor(
                        SLEEP_ON_TICKS, () -> HuntRungGameTests.assertSleeps(helper, hunter))
                .thenSucceed();
    }

    /** It gets hungry in the tick of its bedtime, 4 blocks from its feeder. */
    public static void atBedtimeAHungryAnimalWithAKnownFeederEatsFirstAndThenLiesDown(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, LadderGameTests.SLEEP_TIME - BEFORE_BED_TICKS);
        BlockPos feeder = LadderGameTests.MIDDLE.east(4);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(feeder, Items.BEEF);
        Dinosaur animal =
                HuntRungGameTests.hunter(
                        helper, LadderGameTests.FULL, LadderGameTests.FULL, LadderGameTests.MIDDLE);
        helper.onEachTick(() -> {
            if (LadderGameTests.foodIn(helper, feeder) == LadderGameTests.FULL_STACK) {
                helper.assertFalse(Rest.isDown(animal), "it lies down before it has eaten");
            }
        });
        blocks.startSequence()
                .thenWaitUntil(() -> LadderGameTests.assertKnowsFeeder(helper, animal))
                .thenExecute(() -> {
                    LadderGameTests.setHunger(animal, LadderGameTests.HALF);
                    DinoNeedsUtils.updateHungryFlag(animal);
                    helper.setTime(LadderGameTests.SLEEP_TIME);
                })
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, animal))
                .thenExecute(() ->
                        helper.assertFalse(
                                DinoNeedsUtils.isHungry(animal), "it went to sleep hungry"))
                .thenSucceed();
    }

    // An urgent need.

    /** On the field, where it can look for prey all the time. */
    public static void anAnimalBelow25PercentDoesNotLieDownInItsWindowAndAWornOutOneDoes(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, LadderGameTests.SLEEP_TIME);
        Dinosaur animal = hungryOnTheField(helper, LadderGameTests.URGENT);
        helper.startSequence()
                .thenExecuteFor(
                        AWAKE_TICKS,
                        () -> {
                            helper.assertFalse(Rest.isDown(animal), "it lies down");
                            helper.assertFalse(isRestDue(animal), "a rest is due");
                        })
                .thenExecute(() -> LadderGameTests.setStamina(animal, WORN_OUT))
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, animal))
                .thenExecute(() ->
                        helper.assertTrue(
                                LadderGameTests.hungerShare(animal) < 0.25,
                                "its hunger is not urgent"))
                .thenSucceed();
    }

    /**
     * It is at 30 percent when it lies down, and each 20 ticks of its rest give it 10 points of
     * 149. So it gets up with 43 percent, after two of them.
     */
    public static void aWornOutUrgentAnimalThatKnowsNoSourceRestsToTheLineAndThenWalks(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        Dinosaur animal =
                HuntRungGameTests.hunter(
                        helper,
                        LadderGameTests.URGENT,
                        LadderGameTests.FULL,
                        LadderGameTests.MIDDLE);
        boolean[] hasLainDown = new boolean[1];
        Vec3[] from = new Vec3[1];
        helper.onEachTick(() -> {
            if (hasLainDown[0] && DinoNeedsUtils.isTired(animal) && from[0] == null) {
                helper.assertTrue(Rest.isDown(animal) && !animal.isRising(), "it gets up tired");
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> LadderGameTests.setStamina(animal, WORN_OUT))
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, animal))
                .thenExecute(() -> hasLainDown[0] = true)
                .thenWaitUntil(() -> helper.assertTrue(animal.isRising(), "it rests on"))
                .thenExecute(() -> {
                    double share = LadderGameTests.staminaShare(animal);
                    helper.assertTrue(
                            share >= TIRED_LINE / 100 && share < 0.6,
                            "it gets up with the stamina " + share);
                })
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(animal), "it is still down"))
                .thenExecute(() -> from[0] = animal.position())
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                animal.position().distanceTo(from[0]) >= WALKED_BLOCKS,
                                "it does not go to look for food"))
                .thenExecute(() -> helper.assertFalse(Rest.isDown(animal), "it is down again"))
                .thenSucceed();
    }

    /**
     * Two animals have 45 percent of their stamina, and only their memory says that they are tired.
     * The test holds the stamina of the first one there, which is urgently hungry: else its walk of
     * 200 ticks would make it tired again.
     */
    public static void aLatchedTiredMemoryDoesNotSendARecoveredUrgentAnimalBackToRest(
            GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        Dinosaur[] animal = {hungryOnTheField(helper, LadderGameTests.URGENT)};
        boolean[] isHeld = new boolean[1];
        Vec3[] last = new Vec3[1];
        double[] blocks = new double[1];
        helper.onEachTick(() -> {
            if (isHeld[0]) {
                LadderGameTests.setStamina(animal[0], ABOVE_LINE);
            }
        });
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            makeTired(animal[0], ABOVE_LINE);
                            isHeld[0] = true;
                            last[0] = animal[0].position();
                        })
                .thenExecuteFor(
                        AWAKE_TICKS,
                        () -> {
                            helper.assertTrue(
                                    LadderGameTests.knows(
                                            animal[0], MemoryModuleTypeInit.IS_TIRED.get()),
                                    "its memory no longer says that it is tired");
                            helper.assertFalse(isRestDue(animal[0]), "a rest is due");
                            helper.assertFalse(Rest.isDown(animal[0]), "it lies down");
                            blocks[0] += animal[0].position().distanceTo(last[0]);
                            last[0] = animal[0].position();
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            blocks[0] >= ROAMED_BLOCKS, "it walked only " + blocks[0] + " blocks");
                    isHeld[0] = false;
                    animal[0].discard();
                    animal[0] = hungryOnTheField(helper, PECKISH);
                })
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS, () -> makeTired(animal[0], ABOVE_LINE))
                .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(helper, animal[0]))
                .thenExecute(() -> helper.assertTrue(isRestDue(animal[0]), "no rest is due"))
                .thenWaitUntil(() -> helper.assertTrue(animal[0].isRising(), "it rests on"))
                .thenExecute(() -> assertIsFullyRested(helper, animal[0]))
                .thenSucceed();
    }

    // What cuts a rest, and what does not stop one.

    /**
     * Two worn-out animals rest. A test avoid cuts the rest of the one, and a fight that of the
     * other. Each gets up once, for its whole get-up time, and then it runs: to the place where its
     * avoid sends it, and at a pig. Its rest stays due, but the avoid and the fight are the higher
     * rungs. It is still tired.
     */
    public static void aTestAvoidAndARealFightEachEndARealRest(GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        BlockPos refuge = new BlockPos(18, 1, 6);
        BlockPos pasture = new BlockPos(18, 1, 18);
        TestRungs.Rungs rungs = TestRungs.besideTheRealOnes();
        putFlightTo(rungs, Vec3.atBottomCenterOf(helper.absolutePos(refuge)));
        TestRungs fleeing = rungs.spawn(helper, refuge.west(14));
        BabyGameTests.stopStrolls(fleeing);
        Dinosaur fighter =
                HuntRungGameTests.hunter(
                        helper, LadderGameTests.FULL, LadderGameTests.FULL, pasture.west(14));
        Mob pig = HuntRungGameTests.stillPig(helper, pasture);
        LadderGameTests.withstandBites(pig);

        CutRest avoid = new CutRest(helper, fleeing, DinoActivity.AVOID, refuge);
        CutRest fight = new CutRest(helper, fighter, DinoActivity.FIGHT, pasture);
        PlacedBlocks.Steps steps = new PlacedBlocks(helper).startSequence();
        avoid.addTo(steps, () -> fleeing.open(DinoActivity.AVOID));
        fight.addTo(steps, () -> BrainUtil.setTargetOfEntity(fighter, pig));
        steps.thenSucceed();
    }

    /** The avoid of a test: it sends the animal to a place at a run, as soon as it is up. */
    private static void putFlightTo(TestRungs.Rungs rungs, Vec3 refuge) {
        Owner avoider = new Owner(Activity.AVOID, Kind.OTHER);
        Recorder avoid = rungs.putRecorder(DinoActivity.AVOID);
        avoid.startCondition(animal -> !Rest.isDown(animal));
        avoid.whenStarting(animal -> {
            avoider.begin();
            animal.setWalk(avoider, new WalkTarget(refuge, (float) animal.runModifier(), 0));
        });
    }

    /** A rest that a higher rung cuts, after which the animal runs to a place. */
    private static final class CutRest {
        private final GameTestHelper helper;
        private final Dinosaur animal;
        private final DinoActivity rung;
        private final Vec3 goal;
        private final Lying lying;
        private double blocks;

        CutRest(GameTestHelper helper, Dinosaur animal, DinoActivity rung, BlockPos goal) {
            this.helper = helper;
            this.animal = animal;
            this.rung = rung;
            this.goal = Vec3.atBottomCenterOf(helper.absolutePos(goal));
            this.lying = new Lying(helper, animal);
        }

        void addTo(PlacedBlocks.Steps steps, Runnable cut) {
            steps.thenExecuteAfter(
                            GrowthGameTests.SETTLE_TICKS,
                            () -> LadderGameTests.setStamina(this.animal, WORN_OUT))
                    .thenWaitUntil(() -> HuntRungGameTests.assertSleeps(this.helper, this.animal))
                    .thenExecute(() -> makeTired(this.animal, WORN_OUT))
                    .thenExecuteAfter(BEFORE_RECOVERY_TICKS, cut)
                    .thenWaitUntil(() ->
                            this.helper.assertTrue(this.animal.isRising(), "it does not get up"))
                    .thenExecute(this::assertIsStillTired)
                    .thenWaitUntil(() ->
                            this.helper.assertFalse(Rest.isDown(this.animal), "it is still down"))
                    .thenExecute(() -> {
                        this.lying.assertRoseOnceForItsWholeTime();
                        this.blocks = this.blocksToGo();
                    })
                    .thenWaitUntil(() ->
                            this.helper.assertTrue(
                                    this.blocksToGo() <= this.blocks - WALKED_BLOCKS,
                                    "it does not run"))
                    .thenExecute(() -> {
                        LadderGameTests.assertInRung(this.helper, this.animal, this.rung);
                        this.helper.assertTrue(isRestDue(this.animal), "no rest is due");
                    });
        }

        private double blocksToGo() {
            return this.animal.position().distanceTo(this.goal);
        }

        private void assertIsStillTired() {
            LadderGameTests.assertInRung(this.helper, this.animal, this.rung);
            this.helper.assertTrue(
                    LadderGameTests.knows(this.animal, MemoryModuleTypeInit.IS_TIRED.get()),
                    "the cut rest took its tired memory away");
        }
    }

    /**
     * The test is the brain of this animal, and runs its rest in each second tick only. The animal
     * has stopped with the second of these ticks.
     */
    public static void aBrainThatRunsEverySecondTickStillLiesDown(GameTestHelper helper) {
        HuntRungGameTests.prepare(helper, DrinkGameTests.MORNING);
        Dinosaur animal =
                BabyGameTests.still(
                        helper,
                        EntityInit.VELOCIRAPTOR.get(),
                        1,
                        Vec3.atBottomCenterOf(LadderGameTests.MIDDLE));
        Rest<Dinosaur> rest = new Rest<>(_ -> LIE_DOWN_TICKS);
        // -1: the brain does not run yet.
        int[] ticks = {-1};
        helper.onEachTick(() -> {
            if (ticks[0] < 0) {
                return;
            }
            if (ticks[0] % 2 == 0) {
                runInBrainTick(helper.getLevel(), animal, rest);
            }
            ticks[0]++;
        });
        helper.startSequence()
                .thenExecuteAfter(
                        GrowthGameTests.SETTLE_TICKS,
                        () -> {
                            LadderGameTests.setStamina(animal, WORN_OUT);
                            BrainUtil.setMemory(animal, MemoryModuleTypeInit.REST_DUE.get(), true);
                            ticks[0] = 0;
                        })
                .thenWaitUntil(() -> helper.assertTrue(Rest.isDown(animal), "it stands"))
                .thenExecute(() ->
                        helper.assertTrue(
                                ticks[0] <= 4, "it lies down only after " + ticks[0] + " ticks"))
                .thenWaitUntil(() -> helper.assertTrue(animal.isResting(), "it does not rest"))
                .thenSucceed();
    }

    private static void runInBrainTick(ServerLevel level, Dinosaur animal, Rest<Dinosaur> rest) {
        long now = level.getGameTime();
        if (rest.getStatus() == Behavior.Status.RUNNING) {
            rest.tickOrStop(level, animal, now);
        } else {
            rest.tryStart(level, animal, now);
        }
    }

    // What an animal is and has.

    /** A Velociraptor in the middle of the field, where it can walk for 200 ticks and more. */
    private static Dinosaur hungryOnTheField(GameTestHelper helper, float hunger) {
        int middle = WalkScenes.FIELD_BLOCKS / 2;
        return HuntRungGameTests.hunter(
                helper,
                hunger,
                LadderGameTests.FULL,
                new BlockPos(middle, WalkScenes.FLOOR_Y, middle));
    }

    private static void makeTired(Dinosaur animal, float stamina) {
        LadderGameTests.setStamina(animal, stamina);
        BrainUtil.setMemory(animal, MemoryModuleTypeInit.IS_TIRED.get(), true);
    }

    private static boolean isRestDue(Dinosaur animal) {
        return LadderGameTests.knows(animal, MemoryModuleTypeInit.REST_DUE.get());
    }

    private static void assertIsFullyRested(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(
                DinoNeedsUtils.isStaminaFull(animal),
                "it has only the stamina " + LadderGameTests.staminaShare(animal));
    }

    /** The clock of the world, in ticks since its first day. */
    private static long clock(GameTestHelper helper) {
        return helper.getLevel().getOverworldClockTime();
    }
}
