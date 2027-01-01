package net.dumbcode.projectnublar.gametest;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.dumbcode.projectnublar.api.dinosaur.DinoActivity;
import net.dumbcode.projectnublar.api.dinosaur.SpeciesData;
import net.dumbcode.projectnublar.data.SpeciesRegistry;
import net.dumbcode.projectnublar.entity.dinosaur.CarcassEntity;
import net.dumbcode.projectnublar.entity.dinosaur.Dinosaur;
import net.dumbcode.projectnublar.entity.dinosaur.ai.task.Rest;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Kind;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Owner;
import net.dumbcode.projectnublar.entity.dinosaur.behaviour.WriteLedger.Slot;
import net.dumbcode.projectnublar.gametest.LadderGameTests.Lying;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.MemoryModuleTypeInit;
import net.dumbcode.projectnublar.util.DinoNeedsUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.NearestVisibleLivingEntities;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.tslat.smartbrainlib.util.BrainUtil;

/**
 * GameTests of the hunt rung of the dinosaur brain (F2.3): what comes before a hunt, and for which
 * prey a hunter gets up in its sleep hours. Run a test with {@code /test run projectnublar:<name>},
 * where the name is the method name in lower case.
 *
 * <p>Each hunter is a real Velociraptor, whose needs change only by what it eats and drinks. All
 * stands in the middle row of the arena, and no prey moves by itself. A test sets the clock, so it
 * needs an environment of its own.
 */
public final class HuntRungGameTests {
    private static final int FLOOR_Y = 1;

    /** The middle row of the arena. */
    private static final int ROW = 12;

    /** Where a sleeper lies, if its test names no other place. */
    private static final BlockPos BED = at(5);

    private static final int SCAN_TICKS = 20;

    /** From a change that the gates do not hear of to the tick after their next refresh. */
    private static final int GATE_TICKS = LadderGameTests.REFRESH_TICKS + 1;

    /** How long a sleeper sleeps on beside what must not get it up: five scans. */
    private static final int SLEEP_ON_TICKS = 100;

    /** A hunter that is so much nearer to its prey runs at it. */
    private static final double CHASED_BLOCKS = 3;

    private static final int CHASE_TICKS = 100;

    /** So much closer than this an animal still stands in its place. */
    private static final double SAME_PLACE_BLOCKS = 0.05;

    private static final int STANDS = 12;

    /** The size of a young prey, as a part of its growth. */
    private static final double YOUNG = 0.3;

    /** Vanilla takes the body of a dead mob away after so many ticks. */
    private static final int BODY_TICKS = 20;

    /**
     * From the death of a prey that leaves nothing to the next rest: its body goes, a look for
     * items finds nothing, and the hunter has stopped.
     */
    private static final int LOOKED_TICKS = 50;

    private HuntRungGameTests() {
        throw new AssertionError("No HuntRungGameTests instances");
    }

    // What comes before a hunt.

    public static void aHungryHunterThatIsThirstyAndKnowsWaterDrinksFirst(GameTestHelper helper) {
        prepare(helper, DrinkGameTests.MORNING);
        BlockPos pool = at(19);
        PlacedBlocks blocks = new PlacedBlocks(helper).water(pool.getX(), pool.getZ());
        Dinosaur hunter = hunter(helper, LadderGameTests.HALF, LadderGameTests.HALF, at(12));
        NoHunt noHunt = new NoHunt(helper);
        Mob[] pig = new Mob[1];
        PlacedBlocks.Steps steps =
                blocks.startSequence()
                        .thenWaitUntil(
                                () -> LadderGameTests.assertGoesTo(helper, hunter, pool.below()))
                        .thenExecute(() -> {
                            pig[0] = stillPig(helper, at(5));
                            noHunt.begin(hunter);
                        })
                        .thenWaitUntil(() ->
                                helper.assertFalse(
                                        LadderGameTests.knows(
                                                hunter, MemoryModuleTypeInit.IS_THIRSTY.get()),
                                        "it has not drunk enough"))
                        .thenExecute(noHunt::end);
        thenChases(helper, steps, () -> hunter, () -> pig[0]).thenSucceed();
    }

    /** With the carcass gone it is still hungry, and it hunts. */
    public static void aHungryHunterBesideACarcassEatsItAndStartsNoHunt(GameTestHelper helper) {
        prepare(helper, DrinkGameTests.MORNING);
        CarcassEntity carcass = CarcassChoiceGameTests.carcassAt(helper, at(17));
        Mob pig = stillPig(helper, at(3));
        Dinosaur hunter = hunter(helper, LadderGameTests.HALF, LadderGameTests.FULL, at(11));
        NoHunt noHunt = new NoHunt(helper);
        noHunt.begin(hunter);
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() ->
                                LadderGameTests.assertRose(
                                        helper,
                                        LadderGameTests.hungerShare(hunter),
                                        LadderGameTests.HALF))
                        .thenExecute(() -> {
                            LadderGameTests.assertInRung(helper, hunter, DinoActivity.FEED);
                            noHunt.end();
                            carcass.discard();
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                        });
        thenChases(helper, steps, () -> hunter, () -> pig).thenSucceed();
    }

    /** With the lid of the feeder shut it is still hungry, and it hunts. */
    public static void aHunterWithAStockedFeederItCanReachIsInFeedAndNotInHunt(
            GameTestHelper helper) {
        prepare(helper, DrinkGameTests.MORNING);
        BlockPos feeder = at(20);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(feeder, Items.BEEF);
        Dinosaur hunter = hunter(helper, LadderGameTests.HALF, LadderGameTests.FULL, at(11));
        NoHunt noHunt = new NoHunt(helper);
        Mob[] pig = new Mob[1];
        PlacedBlocks.Steps steps =
                blocks.startSequence()
                        .thenWaitUntil(() -> LadderGameTests.assertGoesTo(helper, hunter, feeder))
                        .thenExecute(() -> {
                            LadderGameTests.assertInRung(helper, hunter, DinoActivity.FEED);
                            pig[0] = stillPig(helper, at(5));
                            noHunt.begin(hunter);
                        })
                        .thenWaitUntil(() ->
                                helper.assertTrue(
                                        LadderGameTests.foodIn(helper, feeder)
                                                < LadderGameTests.FULL_STACK,
                                        "it eats at no feeder"))
                        .thenExecute(() -> {
                            LadderGameTests.assertInRung(helper, hunter, DinoActivity.FEED);
                            noHunt.end();
                            LadderGameTests.feederAt(helper, feeder).dispenseFood();
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                        });
        thenChases(helper, steps, () -> hunter, () -> pig[0]).thenSucceed();
    }

    /**
     * The same open feeder, but a walk of this hunter did not get to it. The control is {@link
     * #aHunterWithAStockedFeederItCanReachIsInFeedAndNotInHunt}.
     */
    public static void withAFeederItCouldNotReachItHunts(GameTestHelper helper) {
        prepare(helper, DrinkGameTests.MORNING);
        BlockPos feeder = at(20);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(feeder, Items.BEEF);
        Mob pig = stillPig(helper, at(3));
        Dinosaur hunter = hunter(helper, LadderGameTests.HALF, LadderGameTests.FULL, at(11));
        hunter.failedGoals().addFeeder(helper.absolutePos(feeder), now(helper));
        thenChases(helper, blocks.startSequence(), () -> hunter, () -> pig)
                .thenExecute(() ->
                        helper.assertValueEqual(
                                LadderGameTests.foodIn(helper, feeder),
                                LadderGameTests.FULL_STACK,
                                "the food in the feeder"))
                .thenSucceed();
    }

    // Prey that comes near in the sleep hours.

    /**
     * It ate before its sleep, so it had no wish to hunt when it lay down. The prey is 10 blocks
     * away.
     */
    public static void aSleeperThatGetsHungryWhileItLiesGetsUpForPreyAt10BlocksAndChasesIt(
            GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        Dinosaur hunter = fedHunter(helper, BED);
        Lying lying = new Lying(helper, hunter);
        Mob[] pig = new Mob[1];
        double[] blocks = new double[1];
        long[] upAt = new long[1];
        new PlacedBlocks(helper)
                .startSequence()
                .thenWaitUntil(() -> assertSleeps(helper, hunter))
                .thenExecute(() -> {
                    helper.assertFalse(
                            LadderGameTests.knows(hunter, MemoryModuleTypeInit.HUNTING.get()),
                            "it wants to hunt before it is hungry");
                    LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                    pig[0] = stillPig(helper, at(15));
                })
                .thenWaitUntil(() -> helper.assertTrue(hunter.isRising(), "it does not get up"))
                .thenExecute(() -> LadderGameTests.assertInRung(helper, hunter, DinoActivity.HUNT))
                .thenWaitUntil(() -> helper.assertFalse(Rest.isDown(hunter), "it is still down"))
                .thenExecute(() -> {
                    lying.assertRoseOnceForItsWholeTime();
                    blocks[0] = hunter.distanceTo(pig[0]);
                    upAt[0] = helper.getTick();
                })
                .thenWaitUntil(() -> assertIsNearer(helper, hunter, pig[0], blocks[0]))
                .thenExecute(() -> {
                    PreyGameTests.assertHunts(helper, hunter, pig[0]);
                    long ticks = helper.getTick() - upAt[0];
                    helper.assertTrue(ticks <= CHASE_TICKS, "its chase took " + ticks + " ticks");
                })
                .thenSucceed();
    }

    /** It sees the pig, and sleeps on. Then the pig stands 10 blocks away. */
    public static void doesNotGetUpForPreyAt16Blocks(GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        BlockPos bed = at(3);
        Dinosaur hunter = fedHunter(helper, bed);
        Mob[] pig = new Mob[1];
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                            pig[0] = stillPig(helper, bed.east(16));
                        })
                        .thenExecuteFor(SLEEP_ON_TICKS, () -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            assertIsHungryAndSees(helper, hunter, pig[0]);
                            put(helper, pig[0], bed.east(10));
                        });
        thenChases(helper, steps, () -> hunter, () -> pig[0]).thenSucceed();
    }

    /** Twelve armour stands are nearer than the pig. They stand beside its way. */
    public static void twelveAnimalsThatAreNoPreyBetweenThemDoNotHideThePrey(
            GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        Dinosaur hunter = fedHunter(helper, BED);
        for (int i = 1; i <= STANDS / 2; i++) {
            helper.spawn(EntityTypes.ARMOR_STAND, BED.east(i).north(2));
            helper.spawn(EntityTypes.ARMOR_STAND, BED.east(i).south(2));
        }
        Mob[] pig = new Mob[1];
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                            pig[0] = stillPig(helper, BED.east(10));
                        })
                        .thenWaitUntil(() -> assertClosePrey(helper, hunter, pig[0]))
                        .thenExecute(() -> {
                            List<LivingEntity> nearby =
                                    BrainUtil.getMemory(
                                            hunter, MemoryModuleType.NEAREST_LIVING_ENTITIES);
                            long standsBeforeIt =
                                    nearby.subList(0, nearby.indexOf(pig[0])).stream()
                                            .filter(ArmorStand.class::isInstance)
                                            .count();
                            helper.assertValueEqual(
                                    standsBeforeIt, (long) STANDS, "the stands nearer than it");
                        });
        thenChases(helper, steps, () -> hunter, () -> pig[0]).thenSucceed();
    }

    /** The control: in the morning a hungry hunter in the same place takes the far chicken. */
    public static void aBetterPreyAt20BlocksIsNotTakenInTheSleepHours(GameTestHelper helper) {
        prepare(helper, DrinkGameTests.MORNING);
        BlockPos bed = at(2);
        Mob sheep = LadderGameTests.spawnStill(helper, EntityTypes.SHEEP, bed.east(8));
        Mob chicken = LadderGameTests.spawnStill(helper, EntityTypes.CHICKEN, bed.east(20));
        Dinosaur[] hunter = {hunter(helper, LadderGameTests.HALF, LadderGameTests.FULL, bed)};
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> assertHasATarget(helper, hunter[0]))
                        .thenExecute(() -> {
                            PreyGameTests.assertHunts(helper, hunter[0], chicken);
                            hunter[0].discard();
                            helper.setTime(LadderGameTests.SLEEP_TIME);
                            hunter[0] = fedHunter(helper, bed);
                        })
                        .thenWaitUntil(() -> assertSleeps(helper, hunter[0]))
                        .thenExecute(
                                () -> LadderGameTests.setHunger(hunter[0], LadderGameTests.HALF))
                        .thenWaitUntil(() -> assertHasATarget(helper, hunter[0]))
                        .thenExecute(() -> assertIsHungryAndSees(helper, hunter[0], chicken));
        thenChases(helper, steps, () -> hunter[0], () -> sheep).thenSucceed();
    }

    /** A walk did not get to the pig at 8 blocks. Then there is another one at 10 blocks. */
    public static void aFailedPreyAt8BlocksIsNoReasonToGetUp(GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        Dinosaur hunter = fedHunter(helper, BED);
        Mob failed = stillPig(helper, BED.east(8));
        Mob[] other = new Mob[1];
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            hunter.failedGoals().addPrey(failed, now(helper));
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                        })
                        .thenExecuteFor(SLEEP_ON_TICKS, () -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            assertIsHungryAndSees(helper, hunter, failed);
                            // 7 blocks to each side: 9.9 blocks.
                            other[0] = stillPig(helper, BED.offset(7, 0, -7));
                        });
        thenChases(helper, steps, () -> hunter, () -> other[0]).thenSucceed();
    }

    /** It may stroll, and it stays where it is. Then the pig comes back. */
    public static void preyThatLeavesDuringTheGetUpSendsItBackToRestWithNoWalk(
            GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        Dinosaur hunter = fedHunter(helper, BED);
        BrainUtil.clearMemory(hunter, MemoryModuleTypeInit.BRAIN_OVERRIDE.get());
        NoHunt noHunt = new NoHunt(helper);
        Mob[] pig = new Mob[1];
        Vec3[] place = new Vec3[1];
        helper.onEachTick(() -> {
            if (place[0] != null) {
                assertStays(helper, hunter, place[0]);
            }
        });
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                            pig[0] = stillPig(helper, BED.east(10));
                        })
                        .thenWaitUntil(
                                () -> helper.assertTrue(hunter.isRising(), "it does not get up"))
                        .thenExecute(() -> {
                            place[0] = hunter.position();
                            put(helper, pig[0], BED.east(17));
                        })
                        .thenExecuteAfter(
                                GATE_TICKS,
                                () -> {
                                    helper.assertTrue(
                                            hunter.isRising(), "its get-up is over too early");
                                    assertHasNoClosePrey(helper, hunter);
                                    noHunt.begin(hunter);
                                })
                        .thenWaitUntil(() -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            noHunt.end();
                            place[0] = null;
                            put(helper, pig[0], BED.east(10));
                        });
        thenChases(helper, steps, () -> hunter, () -> pig[0]).thenSucceed();
    }

    /** At 50 percent it goes back to its sleep. */
    public static void below25PercentItRoamsInItsSleepHours(GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        Dinosaur hunter = hunter(helper, LadderGameTests.URGENT, LadderGameTests.FULL, at(11));
        Vec3[] from = new Vec3[1];
        helper.onEachTick(() -> {
            if (LadderGameTests.hungerShare(hunter) < 0.25) {
                helper.assertFalse(Rest.isDown(hunter), "it lies down with an urgent hunger");
            }
        });
        new PlacedBlocks(helper)
                .startSequence()
                .thenWaitUntil(
                        () -> helper.assertTrue(looksForPrey(hunter), "it does not look for prey"))
                .thenExecute(() -> {
                    LadderGameTests.assertInRung(helper, hunter, DinoActivity.HUNT);
                    from[0] = hunter.position();
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                hunter.position().distanceTo(from[0]) >= CHASED_BLOCKS,
                                "it does not get far"))
                .thenExecute(() -> LadderGameTests.setHunger(hunter, LadderGameTests.HALF))
                .thenWaitUntil(() -> assertSleeps(helper, hunter))
                .thenSucceed();
    }

    /**
     * Two sheep change places right after the scan in which the nearer one was picked. The hunter
     * keeps that one until the next scan, and then it takes the other, which is nearer now. When
     * that one is 13 blocks away, the hunter drops it with the next refresh of its gates. Then the
     * sheep comes back, and both are near enough, but neither is a close prey before the next scan.
     * All of it happens while the hunter gets up.
     */
    public static void theClosePreyIsPickedInTheTickOfTheScanAndOnlyTestedAgainBetweenTwoScans(
            GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        BlockPos bed = at(2);
        Dinosaur hunter = fedHunter(helper, bed);
        Mob[] sheep = new Mob[2];
        long[] pickedAt = new long[1];
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            sheep[0] =
                                    LadderGameTests.spawnStill(
                                            helper, EntityTypes.SHEEP, bed.east(6));
                            sheep[1] =
                                    LadderGameTests.spawnStill(
                                            helper, EntityTypes.SHEEP, bed.east(9));
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                        })
                        .thenWaitUntil(() -> assertClosePrey(helper, hunter, sheep[0]))
                        .thenExecute(() -> {
                            pickedAt[0] = helper.getTick();
                            put(helper, sheep[0], bed.east(9));
                            put(helper, sheep[1], bed.east(6));
                        })
                        .thenExecuteFor(
                                2 * GATE_TICKS, () -> assertClosePrey(helper, hunter, sheep[0]))
                        .thenWaitUntil(() -> assertClosePrey(helper, hunter, sheep[1]))
                        .thenExecute(() -> {
                            assertOneScanLater(helper, pickedAt);
                            put(helper, sheep[1], bed.east(13));
                        })
                        .thenExecuteAfter(
                                GATE_TICKS,
                                () -> {
                                    assertHasNoClosePrey(helper, hunter);
                                    put(helper, sheep[1], bed.east(7));
                                })
                        .thenExecuteFor(GATE_TICKS, () -> assertHasNoClosePrey(helper, hunter))
                        .thenWaitUntil(() -> assertClosePrey(helper, hunter, sheep[1]))
                        .thenExecute(() -> {
                            assertOneScanLater(helper, pickedAt);
                            helper.assertTrue(hunter.isRising(), "its get-up is over");
                        });
        thenChases(helper, steps, () -> hunter, () -> sheep[1]).thenSucceed();
    }

    /**
     * One hunter gets up to eat and one to drink, both hungry enough for a hunt. The test notes
     * their food and their water as out of reach while they have it in their mouths, so only the
     * meal and the drink hold the hunt back. Afterwards the same pig is their prey.
     */
    public static void aSleeperThatEatsOrDrinksStartsNoHuntForPreyAt8Blocks(GameTestHelper helper) {
        prepare(helper, LadderGameTests.SLEEP_TIME);
        BlockPos feeder = BED.east(4);
        BlockPos pool = BED.south(4);
        PlacedBlocks blocks = new PlacedBlocks(helper).openFeeder(feeder, Items.BEEF);
        NoHunt noHunt = new NoHunt(helper);
        Dinosaur[] hunter = {fedHunter(helper, BED)};
        PlacedBlocks.Steps steps =
                blocks.startSequence()
                        .thenWaitUntil(() -> assertSleeps(helper, hunter[0]))
                        .thenExecute(
                                () -> LadderGameTests.setHunger(hunter[0], LadderGameTests.URGENT));
        thenHuntsOnlyAfter(
                        helper,
                        steps,
                        hunter,
                        noHunt,
                        LadderGameTests::eats,
                        () ->
                                hunter[0]
                                        .failedGoals()
                                        .addFeeder(helper.absolutePos(feeder), now(helper)))
                .thenExecute(() -> {
                    hunter[0].discard();
                    LadderGameTests.feederAt(helper, feeder).dispenseFood();
                    blocks.water(pool.getX(), pool.getZ());
                    hunter[0] = fedHunter(helper, BED);
                })
                .thenWaitUntil(() -> assertSleeps(helper, hunter[0]))
                .thenExecute(() -> {
                    LadderGameTests.setHunger(hunter[0], LadderGameTests.HALF);
                    makeUrgentlyThirsty(hunter[0]);
                });
        BlockPos water = helper.absolutePos(pool.below());
        thenHuntsOnlyAfter(
                        helper,
                        steps,
                        hunter,
                        noHunt,
                        HuntRungGameTests::drinks,
                        () ->
                                hunter[0]
                                        .failedGoals()
                                        .addWater(helper.getLevel(), water, now(helper)))
                .thenSucceed();
    }

    /**
     * Waits until the hunter eats or drinks, and puts a pig 8 blocks from it. It starts no hunt
     * before its meal or its drink is over, and then it chases the pig.
     *
     * @param isAtItsMeal whether it eats, or whether it drinks
     * @param noteOutOfReach lets the animal forget where its food or its water is
     */
    private static PlacedBlocks.Steps thenHuntsOnlyAfter(
            GameTestHelper helper,
            PlacedBlocks.Steps steps,
            Dinosaur[] hunter,
            NoHunt noHunt,
            Predicate<Dinosaur> isAtItsMeal,
            Runnable noteOutOfReach) {
        Mob[] pig = new Mob[1];
        steps.thenWaitUntil(() ->
                        helper.assertTrue(isAtItsMeal.test(hunter[0]), "it does not eat or drink"))
                .thenExecute(() -> {
                    noteOutOfReach.run();
                    pig[0] = pigAt8BlocksOf(helper, hunter[0]);
                    noHunt.begin(hunter[0]);
                })
                .thenWaitUntil(() ->
                        helper.assertFalse(isAtItsMeal.test(hunter[0]), "it still eats or drinks"))
                .thenExecute(() -> {
                    noHunt.assertLasted(2 * SCAN_TICKS);
                    LadderGameTests.setHunger(hunter[0], LadderGameTests.HALF);
                });
        return thenChases(helper, steps, () -> hunter[0], () -> pig[0])
                .thenExecute(() -> pig[0].discard());
    }

    private static void makeUrgentlyThirsty(Dinosaur animal) {
        float share = LadderGameTests.URGENT / LadderGameTests.FULL;
        DinoNeedsUtils.setCurrentThirst(animal, share * DinoNeedsUtils.getMaxThirst(animal));
        DinoNeedsUtils.updateThirstyFlag(animal);
    }

    /** With its loaded record back it gets up for the same pig. */
    public static void aSpeciesThatLosesItsMeatAtAReloadLosesHuntDueHuntingAndItsKeptPrey(
            GameTestHelper helper) {
        SpeciesRecordSwap.require(helper);
        Map<EntityType<?>, SpeciesData> loaded = SpeciesRegistry.records();
        helper.runBeforeTestEnd(() -> SpeciesRegistry.replace(loaded));
        prepare(helper, LadderGameTests.SLEEP_TIME);
        Dinosaur hunter = fedHunter(helper, BED);
        Mob[] pig = new Mob[1];
        PlacedBlocks.Steps steps =
                new PlacedBlocks(helper)
                        .startSequence()
                        .thenWaitUntil(() -> assertSleeps(helper, hunter))
                        .thenExecute(() -> {
                            LadderGameTests.setHunger(hunter, LadderGameTests.HALF);
                            pig[0] = stillPig(helper, BED.east(10));
                        })
                        .thenWaitUntil(() -> assertClosePrey(helper, hunter, pig[0]))
                        .thenExecute(() -> {
                            helper.assertTrue(
                                    LadderGameTests.knows(
                                            hunter, MemoryModuleTypeInit.HUNTING.get()),
                                    "the close prey gives it no wish to hunt");
                            SpeciesRegistry.replace(PreyGameTests.withPlantDiet(loaded));
                        })
                        .thenExecuteAfter(
                                2,
                                SpeciesRecordSwap.restoringSpecies(
                                        loaded,
                                        () -> {
                                            helper.assertTrue(
                                                    DinoNeedsUtils.isHungry(hunter),
                                                    "it is not hungry any more");
                                            assertHasNoClosePrey(helper, hunter);
                                            helper.assertFalse(
                                                    LadderGameTests.knows(
                                                            hunter,
                                                            MemoryModuleTypeInit.HUNTING.get()),
                                                    "it still wants to hunt");
                                        }))
                        .thenExecute(() -> SpeciesRegistry.replace(loaded));
        thenChases(helper, steps, () -> hunter, () -> pig[0]).thenSucceed();
    }

    // What a hunter does after the kill.

    /**
     * The pig dies at five moments between two looks of the hunter for items, and in the last round
     * by its bites. Each time the hunter eats the pork first, and then it sleeps.
     */
    public static void aSleeperThatKillsAPigEatsItBeforeItLiesDownAgain(GameTestHelper helper) {
        Kills kills = new Kills(helper, () -> stillPig(helper, BED));
        for (int ticks : List.of(1, 5, 9, 13, 17)) {
            kills.addKill(ticks);
            kills.addMeal();
        }
        kills.addOwnKill();
        kills.addMeal();
        kills.addSleep().thenSucceed();
    }

    /** A dinosaur leaves its carcass at the end of its death clip, and not when it dies. */
    public static void aSleeperThatKillsAYoungDinosaurEatsItBeforeItLiesDownAgain(
            GameTestHelper helper) {
        Kills kills =
                new Kills(
                        helper,
                        () ->
                                BabyGameTests.still(
                                        helper,
                                        EntityInit.GALLIMIMUS.get(),
                                        YOUNG,
                                        Vec3.atBottomCenterOf(BED)));
        for (int ticks : List.of(1, 7, 14)) {
            kills.addKill(ticks);
            kills.addMeal();
        }
        kills.addSleep().thenSucceed();
    }

    /** The test takes the pork away. The body goes after 20 ticks, and a look comes each 20. */
    public static void aSleeperWhosePreyLeavesNothingLiesDownWithin50Ticks(GameTestHelper helper) {
        Kills kills = new Kills(helper, () -> stillPig(helper, BED));
        for (int ticks : List.of(1, 10, 19)) {
            kills.addKill(ticks);
            kills.addNothingLeft();
        }
        kills.addSleep().thenSucceed();
    }

    /**
     * A hunter that gets up from its sleep for prey at 8 blocks, round after round. No bite hurts
     * the prey, so the test says when it dies.
     */
    private static final class Kills {
        private final GameTestHelper helper;
        private final Supplier<Mob> prey;
        private final Dinosaur hunter;
        private final PlacedBlocks.Steps steps;
        private Mob hunted;
        private long diedAt;
        private boolean mustStayUp;

        Kills(GameTestHelper helper, Supplier<Mob> prey) {
            prepare(helper, LadderGameTests.SLEEP_TIME);
            this.helper = helper;
            this.prey = prey;
            this.hunter = fedHunter(helper, BED);
            this.steps = new PlacedBlocks(helper).startSequence();
            helper.onEachTick(() ->
                    helper.assertFalse(
                            this.mustStayUp && Rest.isDown(this.hunter),
                            "it lies down before it has looked for its prey"));
        }

        /** The prey dies so many ticks before the next look of the hunter for items. */
        void addKill(int ticksToLook) {
            this.addChase(true)
                    .thenWaitUntil(() ->
                            this.helper.assertTrue(
                                    this.hunter.isAttacking()
                                            && LadderGameTests.ticksToNextScan(this.hunter)
                                                    == ticksToLook,
                                    "no bite " + ticksToLook + " ticks before a look"))
                    .thenExecute(() -> {
                        this.hunted.kill(this.helper.getLevel());
                        this.noteDeath();
                    });
        }

        void addOwnKill() {
            this.addChase(false)
                    .thenWaitUntil(() ->
                            this.helper.assertTrue(
                                    this.hunted.isDeadOrDying(), "the prey is alive"))
                    .thenExecute(this::noteDeath);
        }

        private PlacedBlocks.Steps addChase(boolean isSafeFromBites) {
            return this.addSleep()
                    .thenExecute(() -> {
                        this.helper.setTime(LadderGameTests.SLEEP_TIME);
                        this.clear(ItemEntity.class);
                        this.clear(CarcassEntity.class);
                        LadderGameTests.setHunger(this.hunter, LadderGameTests.HALF);
                        this.hunted = this.prey.get();
                        if (isSafeFromBites) {
                            LadderGameTests.withstandBites(this.hunted);
                        }
                        this.hunted.setPos(this.placeAt8Blocks());
                    })
                    .thenWaitUntil(
                            () -> PreyGameTests.assertHunts(this.helper, this.hunter, this.hunted));
        }

        /** On the side of the hunter on which the arena has room. */
        private Vec3 placeAt8Blocks() {
            double middle = this.helper.absoluteVec(Vec3.atBottomCenterOf(at(ROW))).x;
            int side = this.hunter.getX() < middle ? 1 : -1;
            return this.hunter.position().add(8 * side, 0, 0);
        }

        private void noteDeath() {
            this.diedAt = this.helper.getTick();
            this.mustStayUp = true;
        }

        void addMeal() {
            this.steps
                    .thenWaitUntil(() ->
                            LadderGameTests.assertRose(
                                    this.helper,
                                    LadderGameTests.hungerShare(this.hunter),
                                    LadderGameTests.HALF))
                    .thenExecute(() -> this.mustStayUp = false);
        }

        void addNothingLeft() {
            this.steps
                    .thenExecute(() -> this.clear(ItemEntity.class))
                    .thenExecuteAfter(BODY_TICKS, () -> this.mustStayUp = false)
                    .thenWaitUntil(
                            () -> this.helper.assertTrue(Rest.isDown(this.hunter), "it stays up"))
                    .thenExecute(() -> {
                        long ticks = this.helper.getTick() - this.diedAt;
                        this.helper.assertTrue(
                                ticks <= LOOKED_TICKS, "it lay down only after " + ticks);
                        this.helper.assertTrue(
                                DinoNeedsUtils.isHungry(this.hunter), "it is not hungry");
                    });
        }

        PlacedBlocks.Steps addSleep() {
            return this.steps.thenWaitUntil(() -> assertSleeps(this.helper, this.hunter));
        }

        private void clear(Class<? extends Entity> type) {
            this.helper
                    .getLevel()
                    .getEntitiesOfClass(type, this.helper.getBounds())
                    .forEach(Entity::discard);
        }
    }

    // The scene.

    /**
     * An arena at a time of the day with no animal, no carcass and no food in the sight of a
     * hunter, also none that an earlier test left. Only on the GameTest server.
     */
    static void prepare(GameTestHelper helper, long time) {
        WalkScenes.requireClockChangeAllowed(helper);
        PreyGameTests.removeLeftovers(helper);
        helper.getLevel()
                .getEntitiesOfClass(
                        ItemEntity.class, helper.getBounds().inflate(Dinosaur.FOOD_ITEM_RANGE))
                .forEach(Entity::discard);
        helper.setTime(time);
    }

    /** A place in the middle row of the arena. */
    static BlockPos at(int x) {
        return new BlockPos(x, FLOOR_Y, ROW);
    }

    /** A Velociraptor with these bars, in percent. It takes no strolls. */
    static Dinosaur hunter(GameTestHelper helper, float hunger, float thirst, BlockPos pos) {
        return LadderGameTests.needy(helper, EntityInit.VELOCIRAPTOR.get(), hunger, thirst, pos);
    }

    private static Dinosaur fedHunter(GameTestHelper helper, BlockPos pos) {
        return hunter(helper, LadderGameTests.FULL, LadderGameTests.FULL, pos);
    }

    static Mob stillPig(GameTestHelper helper, BlockPos pos) {
        return LadderGameTests.spawnStill(helper, EntityTypes.PIG, pos);
    }

    /** North of it, where no feeder stands between the two. */
    private static Mob pigAt8BlocksOf(GameTestHelper helper, Dinosaur hunter) {
        Mob pig = stillPig(helper, BED);
        pig.setPos(hunter.position().add(0, 0, -8));
        return pig;
    }

    private static void put(GameTestHelper helper, Mob mob, BlockPos pos) {
        mob.setPos(helper.absoluteVec(Vec3.atBottomCenterOf(pos)));
    }

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    // What a hunter does.

    /** Waits until a hunter has its prey as its target, and then has come nearer to it. */
    static PlacedBlocks.Steps thenChases(
            GameTestHelper helper,
            PlacedBlocks.Steps steps,
            Supplier<Dinosaur> hunter,
            Supplier<Mob> prey) {
        double[] blocks = new double[1];
        return steps.thenWaitUntil(
                        () -> PreyGameTests.assertHunts(helper, hunter.get(), prey.get()))
                .thenExecute(() -> blocks[0] = hunter.get().distanceTo(prey.get()))
                .thenWaitUntil(() -> assertIsNearer(helper, hunter.get(), prey.get(), blocks[0]));
    }

    private static void assertIsNearer(
            GameTestHelper helper, Dinosaur hunter, Mob prey, double fromBlocks) {
        double blocks = hunter.distanceTo(prey);
        helper.assertTrue(
                blocks <= fromBlocks - CHASED_BLOCKS,
                "it came from " + fromBlocks + " to " + blocks + " blocks");
    }

    private static void assertHasATarget(GameTestHelper helper, Dinosaur hunter) {
        helper.assertTrue(BrainUtil.getTargetOfEntity(hunter) != null, "it hunts nothing");
    }

    /** It lies in its rest, for which the rest rung runs, and it has nothing to hunt. */
    static void assertSleeps(GameTestHelper helper, Dinosaur animal) {
        helper.assertTrue(animal.isResting(), "it does not sleep");
        LadderGameTests.assertInRung(helper, animal, DinoActivity.REST);
    }

    private static void assertClosePrey(GameTestHelper helper, Dinosaur hunter, Mob prey) {
        helper.assertTrue(
                hunter.ladderGates().closePrey() == prey,
                "its close prey is " + hunter.ladderGates().closePrey() + ", not " + prey);
        helper.assertTrue(
                LadderGameTests.knows(hunter, MemoryModuleTypeInit.HUNT_DUE.get()),
                "its close prey makes no hunt due");
    }

    private static void assertHasNoClosePrey(GameTestHelper helper, Dinosaur hunter) {
        helper.assertTrue(
                hunter.ladderGates().closePrey() == null,
                "its close prey is " + hunter.ladderGates().closePrey());
        helper.assertFalse(
                LadderGameTests.knows(hunter, MemoryModuleTypeInit.HUNT_DUE.get()),
                "a hunt is due");
    }

    private static void assertIsHungryAndSees(GameTestHelper helper, Dinosaur hunter, Mob prey) {
        helper.assertTrue(DinoNeedsUtils.isHungry(hunter), "it is not hungry");
        NearestVisibleLivingEntities visible =
                BrainUtil.getMemory(hunter, MemoryModuleType.NEAREST_VISIBLE_LIVING_ENTITIES);
        helper.assertTrue(visible != null && visible.contains(prey), "it does not see " + prey);
    }

    /** The pick before came so many ticks ago. This one counts for the next call. */
    private static void assertOneScanLater(GameTestHelper helper, long[] pickedAt) {
        long tick = helper.getTick();
        helper.assertValueEqual(
                tick - pickedAt[0], (long) SCAN_TICKS, "the ticks from one pick to the next");
        pickedAt[0] = tick;
    }

    private static void assertStays(GameTestHelper helper, Dinosaur animal, Vec3 place) {
        helper.assertTrue(
                animal.position().closerThan(place, SAME_PLACE_BLOCKS), "it leaves its place");
        helper.assertTrue(
                LadderGameTests.walkOf(animal) == null,
                "it has the walk " + LadderGameTests.walkOf(animal));
    }

    private static boolean drinks(Dinosaur animal) {
        return LadderGameTests.knows(animal, MemoryModuleTypeInit.IS_DRINKING.get());
    }

    /** Whether its walk is that of a hunter which looks for prey. */
    static boolean looksForPrey(Dinosaur animal) {
        WalkTarget walk = LadderGameTests.walkOf(animal);
        Owner walker = walk == null ? null : animal.ledger().ownerOf(Slot.WALK, walk);
        return walker != null
                && walker.kind() == Kind.SEARCH
                && walker.home().equals(DinoActivity.HUNT.activity());
    }

    /** From its begin to its end a hunter starts no hunt, in any tick. */
    static final class NoHunt {
        private final GameTestHelper helper;
        private Dinosaur hunter;
        private int ticks;

        NoHunt(GameTestHelper helper) {
            this.helper = helper;
            helper.onEachTick(this::watch);
        }

        void begin(Dinosaur animal) {
            this.hunter = animal;
            this.ticks = 0;
        }

        void end() {
            this.hunter = null;
        }

        /** Ends the watch, and fails when it was too short to prove anything. */
        void assertLasted(int leastTicks) {
            this.end();
            this.helper.assertTrue(
                    this.ticks >= leastTicks, "the watch lasted only " + this.ticks + " ticks");
        }

        private void watch() {
            if (this.hunter == null) {
                return;
            }
            this.ticks++;
            PreyGameTests.assertHuntsNothing(this.helper, this.hunter);
            this.helper.assertTrue(
                    this.hunter.activity() != DinoActivity.HUNT, "it is in the hunt rung");
        }
    }
}
