package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.assertVerdict;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.setLoaded;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.power.rule.LineWait.SETTLE_WAIT_TICKS;

import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.border.WorldBorder;

/**
 * The time away of a part that lost the rest of its line: a part that was left behind and comes
 * back first, a machine without its cable, and machines that cannot or need not wait. The tests run
 * in the environment {@link AwayReplayTestEnvironment}.
 */
public final class AwayLineBehindGameTests {
    // Regions of the far west, beside those of AwayLineEdgeGameTests and AwayLineGameTests.
    private static final int NO_GENERATOR_REGION = 37;
    private static final int OWN_GENERATOR_REGION = 38;
    private static final int TORN_DOWN_REGION = 39;
    private static final int CUT_REGION = 43;
    private static final int OTHER_CABLE_REGION = 44;

    private static final BlockPos MASTER = new BlockPos(6, FLOOR_Y, 6);

    /** Ticks of a wait that must have no limit: longer than one that has it. */
    private static final int LONG_WAIT_TICKS = SETTLE_WAIT_TICKS + 50;

    private static final int WATCH_TICKS = 20;

    private AwayLineBehindGameTests() {
        throw new AssertionError("No instances");
    }

    // A part that was left behind.

    /**
     * The near lab ran on without the far Incubator, and then only the Incubator is loaded. It has
     * no generator, so it waits with no limit and its egg stands. With the near lab it gets the
     * ticks since that one stopped.
     */
    public static void aMachineThatWasLeftBehindWaitsForItsGenerator(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, NO_GENERATOR_REGION, 2, true);
        int[] egg = new int[2];
        long[] stoppedAt = new long[1];

        leaveTheFarPartBehind(helper, lab, 3)
                .thenWaitUntil(chunkWait(helper, () -> onlyTheFarPart(lab)))
                .thenWaitUntil(() -> assertNotBehind(helper, lab))
                .thenExecute(() -> {
                    egg[0] = eggTicks(lab);
                    egg[1] = eggStall(helper, lab);
                    stoppedAt[0] = lab.record().fedTo();
                })
                .thenExecuteFor(
                        LONG_WAIT_TICKS,
                        () -> {
                            assertVerdict(helper, lab.machine(1), Verdict.WAIT);
                            helper.assertValueEqual(eggTicks(lab), egg[0], "work for the egg");
                            helper.assertValueEqual(eggStall(helper, lab), egg[1], "its stall");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    assertEggWorkedSince(helper, lab, egg[0], stoppedAt[0]);
                    lab.clear();
                })
                .thenSucceed();
    }

    /**
     * As above, but the far part has a generator of its own: after the wait it gets its time, lives
     * on, and the near part is the one that is behind.
     */
    public static void aLabThatWasLeftBehindRunsOnWithoutTheOther(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, OWN_GENERATOR_REGION, 2, true);
        BlockPos farGenerator = lab.addFarGenerator(8);
        int[] egg = new int[1];
        long[] stoppedAt = new long[1];

        leaveTheFarPartBehind(helper, lab, 4)
                .thenWaitUntil(chunkWait(helper, () -> onlyTheFarPart(lab)))
                .thenWaitUntil(() -> assertNotBehind(helper, lab))
                .thenExecute(() -> {
                    assertVerdict(helper, farGenerator, Verdict.WAIT);
                    egg[0] = eggTicks(lab);
                    stoppedAt[0] = lab.record().fedTo();
                })
                .thenWaitUntil(() -> assertFarPartLives(helper, lab, farGenerator))
                .thenExecute(() -> {
                    LineRecord record = lab.record();
                    helper.assertTrue(
                            isBehind(record, lab.generator()) && isBehind(record, lab.machine(0)),
                            "the near part is not behind: " + record.members());
                    assertEggWorkedSince(helper, lab, egg[0], stoppedAt[0]);
                })
                .thenExecuteFor(WATCH_TICKS, () -> assertFarPartLives(helper, lab, farGenerator))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /** The near part is torn down while the far one is behind: the far one lives on for good. */
    public static void aLabThatWasLeftBehindRunsOnWhenTheOtherIsTornDown(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, TORN_DOWN_REGION, 2, true);
        BlockPos farGenerator = lab.addFarGenerator(8);

        leaveTheFarPartBehind(helper, lab, 4)
                .thenExecute(lab::tearDownNearPart)
                .thenExecuteAfter(2, () -> {})
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() -> assertFarPartLives(helper, lab, farGenerator))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertFarPartLives(helper, lab, farGenerator);
                            helper.assertValueEqual(
                                    recordAt(helper, farGenerator).members().size(), 2, "members");
                        })
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /** Starts a near and far lab at work, and lets the far part go until it is behind. */
    private static GameTestSequence leaveTheFarPartBehind(
            GameTestHelper helper, Lab lab, int members) {
        return helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    lab.stock(8, 3);
                    IncubatorFixtures.prepare(helper, lab.incubatorEntity());
                })
                .thenWaitUntil(() -> {
                    assertNearPartWorks(helper, lab);
                    helper.assertValueEqual(lab.record().members().size(), members, "members");
                    helper.assertTrue(eggTicks(lab) >= 5, "the egg has not begun");
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenWaitUntil(() -> {
                    helper.assertTrue(
                            isBehind(lab.record(), lab.machine(1)), "the Incubator is not behind");
                    assertNearPartWorks(helper, lab);
                });
    }

    private static void onlyTheFarPart(Lab lab) {
        setLoaded(lab, 0, false);
        setLoaded(lab, 1, true);
    }

    private static void assertNotBehind(GameTestHelper helper, Lab lab) {
        helper.assertFalse(isBehind(lab.record(), lab.machine(1)), "it is still behind");
    }

    private static void assertNearPartWorks(GameTestHelper helper, Lab lab) {
        helper.assertTrue(
                ProcessorFixtures.progress(lab.processor()) >= 5
                        && lab.processor().didTick(now(helper)),
                "the near lab does not work");
    }

    private static void assertFarPartLives(GameTestHelper helper, Lab lab, BlockPos farGenerator) {
        LineRecord record = recordAt(helper, farGenerator);
        helper.assertValueEqual(record.fedTo(), now(helper), "the time of the last feed");
        helper.assertFalse(isBehind(record, farGenerator), "its generator is behind");
        helper.assertFalse(isBehind(record, lab.machine(1)), "the Incubator is behind");
        helper.assertTrue(
                lab.incubatorEntity().didTick(now(helper)) && lab.incubatorEntity().isActive(),
                "the Incubator does not work");
    }

    /** Fails unless the egg has each tick of work after the game time {@code since}. */
    private static void assertEggWorkedSince(
            GameTestHelper helper, Lab lab, int eggTicksThen, long since) {
        long owed = now(helper) - since;
        long worked = eggTicks(lab) - eggTicksThen;
        helper.assertTrue(
                worked >= owed - 2 && worked <= owed + 2,
                "the egg worked " + worked + " ticks of " + owed);
    }

    // A machine without its line.

    /**
     * The generator is in a chunk that is not loaded, so the Processor waits. The player takes the
     * last conduit away: no cable can come back for it, and it runs alone from then on.
     */
    public static void aMachineTakenOffItsCableDoesNotWait(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, CUT_REGION, 2);

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> lab.stock(3, 2))
                .thenWaitUntil(() -> assertNearPartWorks(helper, lab))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, false)))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertVerdict(helper, lab.machine(0), Verdict.WAIT);
                            helper.assertFalse(
                                    lab.processor().didTick(now(helper)), "it did not wait");
                        })
                .thenExecute(() ->
                        helper.getLevel()
                                .setBlockAndUpdate(
                                        lab.lastConduit(), Blocks.AIR.defaultBlockState()))
                .thenWaitUntil(() ->
                        helper.assertTrue(lab.processor().didTick(now(helper)), "it still waits"))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            helper.assertTrue(
                                    lab.processor().didTick(now(helper)), "it waits again");
                            helper.assertTrue(
                                    manager(helper).recordAt(lab.machine(0)) == null,
                                    "a record still knows it");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    /**
     * A cable of another mod feeds a Processor on a dark line, and the generator of the line is in
     * a chunk that is not loaded: it has power, so it works on and does not wait.
     */
    public static void aMachineThatAnotherCableFeedsDoesNotWait(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, OTHER_CABLE_REGION, 2);
        int[] progress = new int[1];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    lab.stock(0, 2);
                    lab.generatorEntity().setSwitchedOn(false);
                })
                .thenWaitUntil(
                        () -> helper.assertValueEqual(lab.record().members().size(), 2, "members"))
                .thenExecute(() -> {
                    ProcessorBlockEntity processor = lab.processor();
                    CompoundTag save =
                            processor.saveWithoutMetadata(helper.getLevel().registryAccess());
                    save.getCompoundOrEmpty("projectnublar").putBoolean("outside_fed", true);
                    GridMemoryFixtures.load(helper, processor, save);
                })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    fillFromOutside(lab);
                                    setLoaded(lab, 0, false);
                                }))
                .thenExecuteAfter(
                        1, () -> progress[0] = ProcessorFixtures.progress(lab.processor()))
                .thenExecuteFor(
                        WATCH_TICKS,
                        () -> {
                            assertVerdict(helper, lab.machine(0), Verdict.WAIT);
                            fillFromOutside(lab);
                        })
                .thenExecute(() ->
                        helper.assertTrue(
                                ProcessorFixtures.progress(lab.processor())
                                        >= progress[0] + WATCH_TICKS - 2,
                                "it waited for its line"))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    private static void fillFromOutside(Lab lab) {
        ProcessorBlockEntity processor = lab.processor();
        processor.getEnergyStorage().fill(100, false);
    }

    /** The world border passes a lab: nothing ticks there, so the lab waits as an unloaded one. */
    public static void aLabOutsideTheWorldBorderWaits(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.compact(helper, MASTER, BlockInit.CREATIVE_GENERATOR.get());

        helper.startSequence()
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    assertVerdict(helper, lab.generator(), Verdict.RUN);
                    // No tick passes in here, so no other test sees the border move.
                    WorldBorder border = helper.getLevel().getWorldBorder();
                    double x = border.getCenterX();
                    double z = border.getCenterZ();
                    double size = border.getSize();
                    try {
                        border.setSize(16);
                        border.setCenter(lab.generator().getX() + 100, lab.generator().getZ());
                        assertVerdict(helper, lab.generator(), Verdict.WAIT);
                    } finally {
                        border.setSize(size);
                        border.setCenter(x, z);
                    }
                    assertVerdict(helper, lab.generator(), Verdict.RUN);
                })
                .thenSucceed();
    }

    // What the tests share.

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    private static PowerNetworkManager manager(GameTestHelper helper) {
        return PowerNetworkManager.get(helper.getLevel());
    }

    private static LineRecord recordAt(GameTestHelper helper, BlockPos member) {
        LineRecord record = manager(helper).recordAt(member);
        helper.assertTrue(record != null, "no record knows " + member);
        return record;
    }

    private static void assertOwesNothing(GameTestHelper helper, Lab lab) {
        helper.assertTrue(lab.owesNothing(), "the lab still owes time");
    }

    private static boolean isBehind(LineRecord record, BlockPos member) {
        for (LineRecord.Member known : record.members()) {
            if (known.pos() == member.asLong()) {
                return known.behind();
            }
        }
        return false;
    }

    private static int eggTicks(Lab lab) {
        return lab.incubatorEntity().tasks().getFirst().progressTicks();
    }

    private static int eggStall(GameTestHelper helper, Lab lab) {
        IncubatorBlockEntity incubator = lab.incubatorEntity();
        return IncubatorFixtures.count(helper, incubator, 0, "stall");
    }
}
