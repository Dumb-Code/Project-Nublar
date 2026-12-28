package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AwayLineEdgeGameTests.assertStands;
import static net.dumbcode.projectnublar.gametest.power.AwayLineEdgeGameTests.eggStall;

import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorSounds;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The acceptance tests of the time away: a lab that the player leaves behind ends as an equal lab
 * that stayed loaded. Each test builds both ({@link AwayLabFixtures}). The chunks of the second lab
 * really leave the memory and come back, and all ticks are real ones: a GameTest server starts each
 * tick as soon as the last one ends. The tests share one environment, so they run side by side.
 *
 * <p>The numbers of the loaded lab are worked out from the default config: a Basic Generator makes
 * 200 FE per tick and holds 20,000 FE, a coal burns for 1,600 ticks, and a Processor and an
 * Incubator with no upgrade draw 20 FE per tick and hold 1,000 FE. A fossil takes 4,800 ticks and
 * 250 mB of water.
 *
 * <p>15 coal burn in the ticks 1 to 24,000. The first energy is there after the machine tried to
 * work in tick 1, so the ticks 2 to 24,000 pay 23,999 ticks of work. The last one leaves 19,980 FE
 * in the generator, for 999 ticks, and the full machine pays 50 more. So the lab works for 25,048
 * ticks, up to tick 25,049: 5 runs and 1,048 ticks of the next one.
 */
public final class AwayLabGameTests {
    // Two regions of the far west for each test, after those of AwayCreditGameTests.
    private static final int WHOLE_TRIP_REGION = 75;
    private static final int FULL_OUTPUT_REGION = 77;
    private static final int LATE_GENERATOR_REGION = 79;
    private static final int TEN_TRIPS_REGION = 81;
    private static final int RESTART_REGION = 83;
    private static final int DEAD_EGG_REGION = 85;
    private static final int LIVING_EGG_REGION = 87;

    /** The tick in which the player leaves. */
    private static final int LEAVE = 100;

    /** Half an hour, the trip that the package is made for. */
    private static final int TRIP = 36_000;

    private static final int COAL = 15;
    private static final int FOSSILS = 10;

    /** The work that this coal pays for. */
    private static final int WORK_TICKS = 25_048;

    private static final int RUN_TICKS = 4_800;
    private static final int PROCESSOR_FE = 1_000;
    private static final int GENERATOR_FE = 20_000;

    /** The last tick in which the lab with one coal has power: 1,600 + 999 + 50. */
    private static final int LAST_PAID_TICK = 2_649;

    /** The Processor that makes the tube of {@link #withAFullOutputTheLabStopsAsALoadedLab}. */
    private static final BlockPos TUBE_MAKER = new BlockPos(3, GridMemoryFixtures.FLOOR_Y, 3);

    private AwayLabGameTests() {
        throw new AssertionError("No instances");
    }

    // The Processor.

    private static void stock(Lab lab) {
        lab.stock(COAL, FOSSILS);
    }

    /** Away for half an hour with coal for 20 minutes: 5 finished runs, and the lab is dark. */
    public static void aLabThatWasAwayEndsAsALabThatStayed(GameTestHelper helper) {
        AwayLabFixtures labs = AwayLabFixtures.oneChunk(helper, WHOLE_TRIP_REGION);
        long[] replayedBefore = new long[1];

        labs.start(AwayLabGameTests::stock)
                .leaveAt(LEAVE)
                .then(() -> replayedBefore[0] = labs.away().record().replayedTicks())
                .untilTick(TRIP)
                .then(() -> assertUsedUp(helper, labs.loaded()))
                .load()
                .settle()
                .then(() -> {
                    labs.assertTimesAway(1, TRIP - 200);
                    labs.assertTwins(WORK_TICKS);
                    long replayed = labs.away().record().replayedTicks() - replayedBefore[0];
                    helper.assertTrue(
                            replayed >= 24_000 && replayed <= 26_000, "replayed ticks " + replayed);
                    helper.assertValueEqual(
                            labs.loaded().processor().finishedSounds(), 5, "sounds of ended runs");
                })
                .during(20, () -> assertSilentSinceItsLoad(helper, labs.away()))
                .clearAndSucceed();
    }

    /** Fails unless the lab has used up its coal and all of its energy. */
    private static void assertUsedUp(GameTestHelper helper, Lab lab) {
        helper.assertValueEqual(lab.ticksOfWork(), (long) WORK_TICKS, "ticks of work");
        assertRuns(helper, lab, 5, 1_250);
        ProcessorBlockEntity processor = lab.processor();
        helper.assertValueEqual(
                ProcessorFixtures.progress(processor), 1_048, "ticks of the sixth run");
        helper.assertTrue(ProcessorFixtures.noPower(processor), "it does not say No power");
        assertEnergy(helper, lab, 0, 0);
    }

    private static void assertRuns(GameTestHelper helper, Lab lab, int runs, int waterMb) {
        helper.assertValueEqual(lab.finishedRuns(), runs, "finished runs");
        helper.assertValueEqual(
                lab.processor().getItem(ProcessorBlockEntity.SLOT_INPUT).getCount(),
                FOSSILS - runs,
                "fossils left");
        helper.assertValueEqual(lab.processor().waterMb(), waterMb, "mB of water");
    }

    /** Fails unless the coal is burned and the two buffers hold this energy. */
    private static void assertEnergy(
            GameTestHelper helper, Lab lab, int inGenerator, int inProcessor) {
        assertNoFuel(helper, lab);
        helper.assertValueEqual(
                lab.generatorEntity().storedFe(), inGenerator, "FE in the generator");
        helper.assertValueEqual(lab.processor().storedFe(), inProcessor, "FE in the Processor");
    }

    private static void assertNoFuel(GameTestHelper helper, Lab lab) {
        GeneratorBlockEntity generator = lab.generatorEntity();
        helper.assertValueEqual(generator.countItem(Items.COAL), 0, "coal");
        helper.assertValueEqual(generator.burnTicksLeft(), 0, "burn ticks");
    }

    /** The counts of a block begin at 0 when its chunk loads. */
    private static void assertSilentSinceItsLoad(GameTestHelper helper, Lab lab) {
        ProcessorBlockEntity processor = lab.processor();
        helper.assertValueEqual(processor.startSounds(), 0, "start sounds");
        helper.assertValueEqual(processor.finishedSounds(), 0, "sounds of ended runs");
        helper.assertValueEqual(processor.powerDownSounds(), 0, "sounds of a power loss");
        GeneratorBlockEntity generator = lab.generatorEntity();
        helper.assertTrue(
                GeneratorSounds.lastEdgeEvent(generator) == null, "the generator made a sound");
        helper.assertValueEqual(generator.smokePuffsSent(), 0, "puffs of smoke");
    }

    /** One output slot has room for two tubes: the third run stops, in both labs. */
    public static void withAFullOutputTheLabStopsAsALoadedLab(GameTestHelper helper) {
        AwayLabFixtures labs = AwayLabFixtures.oneChunk(helper, FULL_OUTPUT_REGION);
        ItemStack[] tube = new ItemStack[1];

        makeTube(helper, labs, tube);
        labs.start(
                        lab -> {
                            stock(lab);
                            AwayCreditGameTests.fillOutputs(lab.processor(), 1);
                            lab.processor()
                                    .setItem(
                                            ProcessorBlockEntity.OUTPUT_SLOT_START,
                                            tube[0].copyWithCount(tube[0].getMaxStackSize() - 2));
                        })
                .leaveAt(LEAVE)
                .untilTick(2 * RUN_TICKS + LEAVE)
                .then(() -> assertStoppedByItsOutput(helper, labs.loaded()))
                .untilTick(TRIP)
                .then(() -> {
                    assertStoppedByItsOutput(helper, labs.loaded());
                    assertEnergy(helper, labs.loaded(), GENERATOR_FE, PROCESSOR_FE);
                })
                .load()
                .settle()
                .then(() -> {
                    labs.assertTimesAway(1, TRIP - 200);
                    assertStoppedByItsOutput(helper, labs.away());
                    labs.assertTwins(2 * RUN_TICKS);
                })
                .clearAndSucceed();
    }

    /** Lets a third Processor end one run, and keeps the tube that a run of the two labs makes. */
    private static void makeTube(GameTestHelper helper, AwayLabFixtures labs, ItemStack[] tube) {
        Lab maker =
                AwayLineFixtures.compact(helper, TUBE_MAKER, BlockInit.CREATIVE_GENERATOR.get());
        maker.stock(0, 1);
        labs.waitUntil(() ->
                        helper.assertTrue(
                                ProcessorFixtures.progress(maker.processor()) > 0,
                                "the run has not begun"))
                .then(() ->
                        helper.assertValueEqual(
                                maker.processor().finishRunsNow(), 1, "runs at their last tick"))
                .waitUntil(() -> helper.assertValueEqual(maker.finishedRuns(), 1, "finished runs"))
                .then(() -> {
                    tube[0] =
                            maker.processor()
                                    .getItem(ProcessorBlockEntity.OUTPUT_SLOT_START)
                                    .copy();
                    helper.assertTrue(
                            tube[0].is(ItemInit.TEST_TUBE_ITEM.get()), "no tube: " + tube[0]);
                    maker.clear();
                });
    }

    private static void assertStoppedByItsOutput(GameTestHelper helper, Lab lab) {
        assertRuns(helper, lab, 2, 2_000);
        ProcessorBlockEntity processor = lab.processor();
        helper.assertValueEqual(ProcessorFixtures.progress(processor), 0, "ticks of the third run");
        helper.assertTrue(ProcessorFixtures.outputFull(processor), "it does not say Output full");
    }

    /**
     * The player comes back to the Processor first, and to the generator at the far end of the
     * conduits five minutes later. The Processor stands still until then.
     */
    public static void theGeneratorChunkLoadsFiveMinutesLater(GameTestHelper helper) {
        AwayLabFixtures labs = AwayLabFixtures.withConduits(helper, LATE_GENERATOR_REGION);
        ProcessorBlockEntity[] whenItLeft = new ProcessorBlockEntity[1];

        labs.start(AwayLabGameTests::stock)
                .untilTick(LEAVE)
                .then(() -> whenItLeft[0] = labs.away().processor())
                .leaveAt(LEAVE)
                .untilTick(TRIP)
                .loadPart(1)
                // The tick in which it gets its verdict, and the one in which it shows it.
                .during(2, () -> labs.away().assertNotLoaded(0))
                .watchUntil(
                        TRIP + 6_000,
                        () ->
                                assertStands(
                                        helper,
                                        labs.away(),
                                        ProcessorFixtures.progress(whenItLeft[0]),
                                        whenItLeft[0].storedFe()))
                .then(() -> {
                    // The conduits lose energy, so a rest that pays no tick can stay in a buffer.
                    helper.assertValueEqual(labs.loaded().finishedRuns(), 5, "finished runs");
                    assertNoFuel(helper, labs.loaded());
                    helper.assertTrue(
                            ProcessorFixtures.noPower(labs.loaded().processor()),
                            "it does not say No power");
                })
                .load()
                .settle()
                .then(() -> {
                    labs.assertTimesAway(1, TRIP + 6_000 - 200);
                    labs.assertTwins(5 * RUN_TICKS);
                })
                .clearAndSucceed();
    }

    /** Ten times away for 3,540 ticks and back for 60: as one time away for half an hour. */
    public static void tenTripsOfThreeMinutesEqualOneOfThirty(GameTestHelper helper) {
        AwayLabFixtures labs = AwayLabFixtures.oneChunk(helper, TEN_TRIPS_REGION);

        labs.start(AwayLabGameTests::stock);
        for (int trip = 0; trip < 10; trip++) {
            int leave = LEAVE + trip * 3_600;
            int back = leave + 3_540;
            // The coal of the loaded lab burns up to tick 24,000: the first six compares, up to
            // tick 21,640, see a tick that is lost. Leaving again fails while the lab owes time.
            labs.leaveAt(leave)
                    .untilTick(back)
                    .load()
                    .settle()
                    .then(() -> labs.assertTwins(Math.min(WORK_TICKS, back - 1)));
        }
        labs.then(
                        () -> {
                            labs.assertTimesAway(10, 3_500);
                            assertUsedUp(helper, labs.loaded());
                            labs.assertTwins(WORK_TICKS);
                        })
                .clearAndSucceed();
    }

    /**
     * The player comes back after 15 minutes, and the server stops and starts while the lab still
     * catches up. Then he leaves again. The lab that is left behind stands in the Nether, alone, so
     * only its own power line goes through the save of the level.
     */
    public static void aSaveInTheMiddleChangesNothing(GameTestHelper helper) {
        ServerLevel nether = AwayLineEdgeGameTests.nether(helper);
        AwayLabFixtures labs = AwayLabFixtures.oneChunk(helper, RESTART_REGION, nether);
        long[] slicesBefore = new long[1];

        labs.start(AwayLabGameTests::stock)
                .leaveAt(LEAVE)
                .then(() -> slicesBefore[0] = labs.away().record().settlements())
                .untilTick(TRIP / 2)
                .load()
                .waitUntil(() ->
                        helper.assertTrue(
                                labs.away().record().settlements() > slicesBefore[0],
                                "no slice yet"))
                .then(() -> {
                    helper.assertFalse(labs.away().owesNothing(), "it has caught up already");
                    labs.restartAway(nether);
                })
                .settle()
                // The coal burns up to tick 24,000, so a tick that the save lost shows here.
                .then(() -> labs.assertTwins(TRIP / 2 - 1))
                .leaveAt(TRIP / 2 + LEAVE)
                .untilTick(TRIP)
                .load()
                .settle()
                .then(() -> {
                    labs.assertTimesAway(2, TRIP / 2 - 200);
                    assertUsedUp(helper, labs.loaded());
                    labs.assertTwins(WORK_TICKS);
                })
                .clearAndSucceed();
    }

    // The egg.

    /** Gives a lab one coal, and its Incubator an egg, a full gauge and a full charge. */
    private static void stockEgg(GameTestHelper helper, Lab lab) {
        lab.generatorEntity().setItem(0, new ItemStack(Items.COAL));
        IncubatorBlockEntity incubator = lab.incubatorEntity();
        IncubatorFixtures.prepare(helper, incubator);
        incubator.queueRolls(new float[] {1});
        IncubatorFixtures.halfTurnsInPlace(incubator, 1);
    }

    /** Six minutes with no power kill an egg: at 6,000 ticks, in both labs. */
    public static void anEggWithNoPowerForSixMinutesIsDead(GameTestHelper helper) {
        AwayLabFixtures labs = AwayLabFixtures.withIncubators(helper, DEAD_EGG_REGION);
        int end = LAST_PAID_TICK + 7_200;

        labs.start(lab -> stockEgg(helper, lab))
                .leaveAt(LEAVE)
                .untilTick(LAST_PAID_TICK)
                .then(() -> assertEgg(helper, labs.loaded(), 0))
                .untilTick(LAST_PAID_TICK + 1)
                .then(() -> assertEgg(helper, labs.loaded(), 1))
                .untilTick(LAST_PAID_TICK + 5_999)
                .then(() -> assertEgg(helper, labs.loaded(), 5_999))
                .untilTick(end)
                .then(() -> assertDead(helper, labs.loaded()))
                .load()
                .settle()
                .then(() -> {
                    labs.assertTimesAway(1, end - 200);
                    assertDead(helper, labs.away());
                })
                .clearAndSucceed();
    }

    /** Four minutes with no power do not kill an egg, and both labs count them. */
    public static void anEggWithNoPowerForFourMinutesLives(GameTestHelper helper) {
        AwayLabFixtures labs = AwayLabFixtures.withIncubators(helper, LIVING_EGG_REGION);
        int end = LAST_PAID_TICK + 4_800;

        labs.start(lab -> stockEgg(helper, lab))
                .leaveAt(LEAVE)
                .untilTick(end)
                .then(() -> assertEgg(helper, labs.loaded(), 4_800))
                .load()
                .settle()
                .then(() -> {
                    labs.assertTimesAway(1, end - 200);
                    // Both are read in this tick: the time with no power goes on in both.
                    IncubatorBlockEntity loaded = labs.loaded().incubatorEntity();
                    IncubatorBlockEntity away = labs.away().incubatorEntity();
                    helper.assertValueEqual(away.eggKind(0), EggKind.INCUBATING, "the egg");
                    assertNear(
                            helper,
                            IncubatorFixtures.progress(loaded, 0),
                            IncubatorFixtures.progress(away, 0),
                            "paid ticks of the egg");
                    assertNear(
                            helper,
                            eggStall(helper, loaded),
                            eggStall(helper, away),
                            "ticks with no power");
                })
                .clearAndSucceed();
    }

    /** Fails unless the egg lives, with all of its paid ticks and this count of unpaid ones. */
    private static void assertEgg(GameTestHelper helper, Lab lab, int stall) {
        IncubatorBlockEntity incubator = lab.incubatorEntity();
        helper.assertValueEqual(incubator.eggKind(0), EggKind.INCUBATING, "the egg");
        helper.assertValueEqual(
                IncubatorFixtures.progress(incubator, 0), LAST_PAID_TICK, "paid ticks of the egg");
        helper.assertValueEqual(eggStall(helper, incubator), stall, "ticks with no power");
    }

    private static void assertNear(GameTestHelper helper, int loaded, int away, String what) {
        helper.assertTrue(
                Math.abs(loaded - away) <= 1,
                what + ": " + loaded + " in the loaded lab, " + away + " in the other one");
    }

    private static void assertDead(GameTestHelper helper, Lab lab) {
        IncubatorBlockEntity incubator = lab.incubatorEntity();
        helper.assertValueEqual(incubator.eggKind(0), EggKind.DEAD, "the egg");
        helper.assertTrue(
                incubator.getItem(0).is(ItemInit.CRACKED_ARTIFICIAL_EGG.get()),
                "the bed holds " + incubator.getItem(0));
    }
}
