package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.setLoaded;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;

import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

/**
 * The edges of the time away: a line of which only a part is there, a chunk that stops inside a
 * tick, and time that nobody owes. The tests run in the environment {@link
 * AwayReplayTestEnvironment}.
 */
public final class AwayLineEdgeGameTests {
    // Regions of the far west, after those of LineRecordGameTests.
    private static final int WAITING_REGION = 26;
    private static final int STOPPED_REGION = 28;

    /** The Processor of a lab in the arena. */
    private static final BlockPos MASTER = new BlockPos(3, FLOOR_Y, 3);

    /** Ticks for a placed block to join its line and to feed once. */
    private static final int JOIN_TICKS = 2;

    private AwayLineEdgeGameTests() {
        throw new AssertionError("No instances");
    }

    // What the tests share.

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    private static PowerNetworkManager manager(GameTestHelper helper) {
        return PowerNetworkManager.get(helper.getLevel());
    }

    private static void assertVerdict(GameTestHelper helper, BlockPos member, Verdict expected) {
        helper.assertValueEqual(manager(helper).verdictAt(member), expected, "the verdict");
    }

    private static void assertAtWork(GameTestHelper helper, Lab lab) {
        helper.assertTrue(
                ProcessorFixtures.progress(lab.processor()) >= 5, "the lab has not begun to work");
    }

    // A part of the line is away.

    /**
     * The chunk of the generator goes. The Processor stands still for 300 ticks: it keeps its work,
     * its charge and its light, says nothing of "No power", and its bar stands.
     */
    public static void aMachineWaitsWhileItsGeneratorChunkIsUnloaded(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, WAITING_REGION, 2);
        int[] atStop = new int[2];
        long[] watchFrom = new long[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(3, 2))
                .thenWaitUntil(() -> assertAtWork(helper, lab))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, false)))
                .thenExecuteAfter(
                        1,
                        () -> {
                            ProcessorBlockEntity processor = lab.processor();
                            atStop[0] = ProcessorFixtures.progress(processor);
                            atStop[1] = processor.storedFe();
                            watchFrom[0] = now(helper);
                        })
                .thenExecuteFor(300, () -> assertStands(helper, lab, atStop[0], atStop[1]))
                .thenExecute(() ->
                        helper.assertTrue(
                                now(helper) - watchFrom[0] >= 299, "the watch was too short"))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    private static void assertStands(GameTestHelper helper, Lab lab, int progress, int storedFe) {
        lab.assertNotLoaded(0);
        assertVerdict(helper, lab.machine(0), Verdict.WAIT);
        ProcessorBlockEntity processor = lab.processor();
        helper.assertValueEqual(ProcessorFixtures.progress(processor), progress, "ticks of work");
        helper.assertValueEqual(processor.storedFe(), storedFe, "FE in the Processor");
        helper.assertTrue(processor.isPowered() && processor.isActive(), "the light went out");
        helper.assertFalse(ProcessorFixtures.noPower(processor), "it says No power");
        helper.assertFalse(processor.clock(0).running(), "the bar of a client goes on");
        helper.assertValueEqual(
                processor.clock(0).ticksAt(now(helper)), progress, "the bar of a client");
    }

    /**
     * The chunk of the generator stops to tick inside a tick, after the line was allowed that tick.
     * The Processor did the tick, the generator did not: the line does not feed, and waits.
     */
    public static void aChunkThatStopsInsideTheTickLosesNoTick(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, STOPPED_REGION, 2);
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        long[] stoppedAt = new long[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(3, 2))
                .thenWaitUntil(() -> assertAtWork(helper, lab))
                .thenExecute(() -> {
                    generator[0] = lab.generatorEntity();
                    lab.letGoInsideTheNextTick(0, helper.absolutePos(MASTER));
                })
                .thenWaitUntil(() -> assertStoppedNow(helper, lab, generator[0]))
                .thenExecute(() -> {
                    stoppedAt[0] = now(helper);
                    helper.assertValueEqual(
                            lab.record().fedTo(), stoppedAt[0] - 1, "the time of the last feed");
                })
                .thenExecuteFor(
                        20,
                        () -> {
                            helper.assertValueEqual(
                                    lab.record().fedTo(),
                                    stoppedAt[0] - 1,
                                    "the time of the last feed");
                            helper.assertValueEqual(
                                    lab.processor().awayClock(), stoppedAt[0], "its last tick");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /** Fails but in the one tick that the Processor did and the generator did not. */
    private static void assertStoppedNow(
            GameTestHelper helper, Lab lab, GeneratorBlockEntity generator) {
        helper.assertTrue(
                lab.processor().didTick(now(helper)) && !generator.didTick(now(helper)),
                "the chunk of the generator did not stop in this tick");
    }

    // Time that nobody owes.

    /** Frozen time stands: 200 calls of both entries of the manager settle and change nothing. */
    public static void frozenTimeOwesNothing(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.compact(helper, MASTER, BlockInit.BASIC_GENERATOR.get());
        lab.stock(3, 2);

        helper.startSequence()
                .thenWaitUntil(() -> assertAtWork(helper, lab))
                .thenExecute(() -> {
                    long now = now(helper);
                    int progress = ProcessorFixtures.progress(lab.processor());
                    int processorFe = lab.processor().storedFe();
                    int generatorFe = lab.generatorEntity().storedFe();
                    PowerNetworkGameTests.runFrozenTicks(helper, 0);

                    helper.assertTrue(lab.owesNothing(), "the lab owes time");
                    helper.assertValueEqual(lab.record().fedTo(), now, "the time of the last feed");
                    helper.assertValueEqual(lab.record().settlements(), 0L, "settlements");
                    helper.assertValueEqual(
                            ProcessorFixtures.progress(lab.processor()), progress, "ticks of work");
                    helper.assertValueEqual(
                            lab.processor().storedFe(), processorFe, "FE in the Processor");
                    helper.assertValueEqual(
                            lab.generatorEntity().storedFe(), generatorFe, "FE in the generator");
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(lab.owesNothing(), "the lab stands still");
                            helper.assertValueEqual(lab.record().settlements(), 0L, "settlements");
                        })
                .thenSucceed();
    }

    /** Clocks 1,000 ticks ahead, as in a copied world: the next verdict sets them to now. */
    public static void aClockInTheFutureOwesNothing(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.compact(helper, MASTER, BlockInit.BASIC_GENERATOR.get());
        lab.stock(3, 2);

        helper.startSequence()
                .thenWaitUntil(() -> assertAtWork(helper, lab))
                .thenExecute(() -> {
                    long future = now(helper) + 1_000;
                    lab.processor().setAwayClockForTests(future);
                    lab.generatorEntity().setAwayClockForTests(future);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(lab.owesNothing(), "the lab stands still");
                            helper.assertValueEqual(
                                    lab.processor().awayClock(), now(helper), "its clock");
                            helper.assertValueEqual(
                                    lab.generatorEntity().awayClock(),
                                    now(helper),
                                    "the clock of the generator");
                            helper.assertValueEqual(lab.record().settlements(), 0L, "settlements");
                        })
                .thenSucceed();
    }

    /** A line that fed in this game time feeds no second time in it, and feeds in the next one. */
    public static void twoEndEntriesInOneTickFeedOnce(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.compact(helper, MASTER, BlockInit.BASIC_GENERATOR.get());
        lab.generatorEntity().getEnergyStorage().setEnergy(10_000);
        int[] storedFe = new int[2];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            LineRecord record = lab.record();
                            storedFe[0] = lab.generatorEntity().storedFe();
                            storedFe[1] = lab.processor().storedFe();
                            helper.assertTrue(storedFe[1] > 0, "the line has not fed yet");
                            manager(helper).tick(helper.getLevel());
                            manager(helper).tick(helper.getLevel());

                            assertStored(helper, lab, storedFe[0], storedFe[1]);
                            helper.assertTrue(lab.record() == record, "the record is a new one");
                            helper.assertTrue(lab.owesNothing(), "the lab owes time");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            int fed = lab.processor().storedFe() - storedFe[1];
                            helper.assertTrue(fed > 0, "no feed in the next tick");
                            assertStored(helper, lab, storedFe[0] - fed, storedFe[1] + fed);
                        })
                .thenSucceed();
    }

    private static void assertStored(
            GameTestHelper helper, Lab lab, int generatorFe, int processorFe) {
        helper.assertValueEqual(
                lab.generatorEntity().storedFe(), generatorFe, "FE in the generator");
        helper.assertValueEqual(lab.processor().storedFe(), processorFe, "FE in the Processor");
    }
}
