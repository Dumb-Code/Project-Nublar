package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests.makeMenuPlayer;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.assertVerdict;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.assertWithinOneTick;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.setLoaded;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.NOT_TICKING_CHUNKS_APART;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.power.rule.LineWait.SETTLE_WAIT_TICKS;

import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.incubator.rule.EggKind;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.ServerLevelData;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The edges of the time away: a line of which only a part is there, a chunk that stops inside a
 * tick, and time that nobody owes. The tests run in the environment {@link
 * AwayReplayTestEnvironment}.
 */
public final class AwayLineEdgeGameTests {
    // Regions of the far west, after those of LineRecordGameTests.
    private static final int WAITING_REGION = 26;
    private static final int WAITING_TWIN_REGION = 27;
    private static final int STOPPED_REGION = 28;
    private static final int STOPPED_TWIN_REGION = 29;
    private static final int LATE_REGION = 30;
    private static final int LATE_TWIN_REGION = 31;
    private static final int NEAR_REGION = 32;
    private static final int NEAR_TWIN_REGION = 33;
    private static final int FAR_MACHINE_REGION = 34;
    private static final int BEHIND_REGION = 35;
    private static final int HALVES_REGION = 36;

    /** The Processors, or other blocks, of two labs in the arena. */
    private static final BlockPos MASTER = new BlockPos(3, FLOOR_Y, 3);

    private static final BlockPos SECOND = MASTER.south(8);

    /** Half an hour, the trip that the package is made for. */
    private static final int TRIP = 36_000;

    /** The rows of the two long lines, whose machines stand on both sides of their conduits. */
    private static final int LONG_ROW = 5;

    private static final int LONG_TWIN_ROW = 12;

    /** The most FE that two generators can be apart when they are one tick apart. */
    private static final int BASIC_TICK_FE = 200;

    private static final String ADDED = "projectnublar";
    private static final String OUTSIDE_FED = "outside_fed";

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

    private static void assertAtWork(GameTestHelper helper, Lab... labs) {
        for (Lab lab : labs) {
            helper.assertTrue(
                    ProcessorFixtures.progress(lab.processor()) >= 5,
                    "a lab has not begun to work");
        }
    }

    private static void assertOwesNothing(GameTestHelper helper, Lab... labs) {
        for (Lab lab : labs) {
            helper.assertTrue(lab.owesNothing(), "a lab still owes time: " + lab.record());
        }
    }

    private static void assertOwesNothing(GameTestHelper helper, BlockPos member) {
        helper.assertTrue(
                AwayLineFixtures.owesNothing(helper.getLevel(), member),
                "the line of " + member + " still owes time");
    }

    private static LineRecord recordAt(GameTestHelper helper, BlockPos member) {
        LineRecord record = manager(helper).recordAt(member);
        helper.assertTrue(record != null, "no record knows " + member);
        return record;
    }

    private static boolean isBehind(LineRecord record, BlockPos member) {
        for (LineRecord.Member known : record.members()) {
            if (known.pos() == member.asLong()) {
                return known.behind();
            }
        }
        return false;
    }

    /** Waits for the chunks of two labs, and gives both the same work at the same tick. */
    private static GameTestSequence startTwins(
            GameTestHelper helper, Lab lab, Lab twin, int coal, int fossils) {
        return helper.startSequence()
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    lab.assertTicks();
                                    twin.assertTicks();
                                }))
                .thenExecute(() -> {
                    lab.stock(coal, fossils);
                    twin.stock(coal, fossils);
                })
                .thenWaitUntil(() -> assertAtWork(helper, lab, twin));
    }

    /**
     * Holds a line for some ticks, as if the player were away from it, lets it go and waits until
     * it owes nothing. Its twin lives all of the time.
     */
    private static GameTestSequence leaveAlone(
            GameTestHelper helper, BlockPos member, int ticks, Runnable atStart) {
        ServerLevel level = helper.getLevel();
        return helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            atStart.run();
                            AwayLineFixtures.hold(level, member, true);
                        })
                .thenExecuteAfter(ticks, () -> AwayLineFixtures.hold(level, member, false))
                .thenWaitUntil(() -> assertOwesNothing(helper, member));
    }

    private static void assertNear(
            GameTestHelper helper, long live, long away, long tolerance, String what) {
        helper.assertTrue(
                Math.abs(live - away) <= tolerance,
                what + ": " + live + " in the loaded line, " + away + " in the one that was away");
    }

    private static void assertSameGenerator(
            GameTestHelper helper, GeneratorBlockEntity live, GeneratorBlockEntity away) {
        helper.assertValueEqual(away.isTripped(), live.isTripped(), "tripped, as the twin");
        assertNear(helper, live.burnTicksLeft(), away.burnTicksLeft(), 1, "burn ticks");
        helper.assertValueEqual(
                away.countItem(Items.COAL), live.countItem(Items.COAL), "coal, as the twin");
        assertNear(
                helper,
                live.storedFe(),
                away.storedFe(),
                live.ratedOutputFePerTick(),
                "FE in the generator");
    }

    /** Sets the burn time and the energy of a placed generator through its save. */
    private static void setBurnAndEnergy(
            GameTestHelper helper, GeneratorBlockEntity generator, int burnTicks, int storedFe) {
        CompoundTag tag = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.putInt("burn_ticks_left", burnTicks);
        tag.putInt("energy", storedFe);
        GridMemoryFixtures.load(helper, generator, tag);
    }

    // A part of the line is away.

    /**
     * The chunk of the generator goes. The Processor stands still for 300 ticks: it keeps its work,
     * its charge and its light, says nothing of "No power", and its bar stands. When the chunk is
     * back, the lab has what a lab has that stayed loaded.
     */
    public static void aMachineWaitsWhileItsGeneratorChunkIsUnloaded(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, WAITING_REGION, 2);
        Lab twin = AwayLineFixtures.home(helper, WAITING_TWIN_REGION);
        int[] atStop = new int[2];
        long[] watchFrom = new long[1];

        startTwins(helper, lab, twin, 3, 2)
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
                .thenWaitUntil(() -> assertOwesNothing(helper, lab, twin))
                .thenExecute(() -> {
                    assertWithinOneTick(helper, twin, lab, 300);
                    lab.clear();
                    twin.clear();
                })
                .thenSucceed();
    }

    /**
     * Fails unless the generator's chunk is away and the Processor waits for it: it holds this work
     * and this charge, is lit, does not say "No power", and its bar stands.
     */
    static void assertStands(GameTestHelper helper, Lab lab, int progress, int storedFe) {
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
     * The Processor did the tick, the generator did not: the line does not feed, and waits. Ten
     * times in a row, and the lab has lost no tick against one that stayed loaded.
     */
    public static void aChunkThatStopsInsideTheTickLosesNoTick(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, STOPPED_REGION, 2);
        Lab twin = AwayLineFixtures.home(helper, STOPPED_TWIN_REGION);
        GeneratorBlockEntity[] generator = new GeneratorBlockEntity[1];
        long[] stoppedAt = new long[1];

        GameTestSequence sequence = startTwins(helper, lab, twin, 3, 2);
        for (int i = 0; i < 10; i++) {
            sequence.thenExecute(
                            () -> {
                                generator[0] = lab.generatorEntity();
                                lab.letGoInsideTheNextTick(0, helper.absolutePos(MASTER));
                            })
                    .thenWaitUntil(() -> assertStoppedNow(helper, lab, generator[0]))
                    .thenExecute(() -> {
                        stoppedAt[0] = now(helper);
                        assertNotFedSince(helper, lab, stoppedAt[0]);
                    })
                    .thenExecuteFor(5, () -> assertNotFedSince(helper, lab, stoppedAt[0]))
                    .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 0, true)))
                    .thenWaitUntil(() -> assertOwesNothing(helper, lab, twin));
        }
        sequence.thenExecute(
                        () -> {
                            assertWithinOneTick(helper, twin, lab, 50);
                            lab.clear();
                            twin.clear();
                        })
                .thenSucceed();
    }

    /** Fails unless the Processor stands after {@code tick}, for which the line did not feed. */
    private static void assertNotFedSince(GameTestHelper helper, Lab lab, long tick) {
        helper.assertValueEqual(lab.record().fedTo(), tick - 1, "the time of the last feed");
        helper.assertValueEqual(lab.processor().awayClock(), tick, "the last tick it did");
    }

    /** Fails but in the one tick that the Processor did and the generator did not. */
    private static void assertStoppedNow(
            GameTestHelper helper, Lab lab, GeneratorBlockEntity generator) {
        helper.assertTrue(
                lab.processor().didTick(now(helper)) && !generator.didTick(now(helper)),
                "the chunk of the generator did not stop in this tick");
    }

    /**
     * After a trip of 36,000 ticks the chunk of the generator comes back 6,000 ticks before that of
     * the Processor. The generator waits all of that time and burns nothing. Then the line gets the
     * work of both times.
     */
    public static void theProcessorChunkLoadsFiveMinutesLater(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, LATE_REGION, 2);
        Lab twin = AwayLineFixtures.home(helper, LATE_TWIN_REGION);
        ProcessorBlockEntity[] processor = new ProcessorBlockEntity[1];
        int[] fuel = new int[2];

        startTwins(helper, lab, twin, 32, 10)
                .thenExecute(() -> {
                    lab.hold();
                    lab.setBack(TRIP);
                    twin.setBack(TRIP);
                    processor[0] = lab.processor();
                    fuel[0] = lab.generatorEntity().burnTicksLeft();
                    fuel[1] = lab.generatorEntity().countItem(Items.COAL);
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecute(() -> {
                    lab.release();
                    // The far one is not loaded, but it can still be in memory.
                    processor[0].setHeldForTests(false);
                })
                .thenExecuteFor(
                        6_000,
                        () -> {
                            GeneratorBlockEntity generator = lab.generatorEntity();
                            helper.assertValueEqual(
                                    generator.burnTicksLeft(), fuel[0], "burn ticks in the wait");
                            helper.assertValueEqual(
                                    generator.countItem(Items.COAL), fuel[1], "coal in the wait");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab, twin))
                .thenExecute(() -> {
                    assertWithinOneTick(helper, twin, lab, TRIP + 5_900);
                    lab.clear();
                    twin.clear();
                })
                .thenSucceed();
    }

    /**
     * The chunk of a far Incubator goes. The near lab stands still for 400 ticks. Then it gets the
     * work of those ticks and lives on without the Incubator, as a lab that has none.
     */
    public static void theNearLabRunsOnAfterTwentySeconds(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, NEAR_REGION, 2, true);
        Lab twin = AwayLineFixtures.nearAndFar(helper, NEAR_TWIN_REGION, 2, false);
        long[] atStop = new long[2];
        boolean[] ranEarly = new boolean[1];

        startTwins(helper, lab, twin, 8, 3)
                .thenWaitUntil(
                        () -> helper.assertValueEqual(lab.record().members().size(), 3, "members"))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecute(() -> {
                    atStop[0] = lab.record().fedTo();
                    atStop[1] = lab.record().settlements();
                })
                .thenWaitUntil(() -> {
                    LineRecord record = lab.record();
                    ranEarly[0] |=
                            now(helper) - atStop[0] < SETTLE_WAIT_TICKS
                                    && (record.fedTo() != atStop[0]
                                            || record.settlements() != atStop[1]);
                    helper.assertTrue(
                            now(helper) - atStop[0] >= SETTLE_WAIT_TICKS - 1, "too early");
                })
                .thenExecute(() -> helper.assertFalse(ranEarly[0], "it ran before 400 ticks"))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab, twin))
                .thenExecute(() -> {
                    lab.assertNotLoaded(1);
                    helper.assertTrue(
                            now(helper) - atStop[0] > SETTLE_WAIT_TICKS, "it waited too short");
                    helper.assertTrue(
                            lab.record().settlements() > atStop[1], "the wait was not settled");
                    helper.assertTrue(
                            isBehind(lab.record(), lab.machine(1)), "the Incubator is not behind");
                    assertWithinOneTick(helper, twin, lab, SETTLE_WAIT_TICKS);
                })
                .thenExecuteFor(20, () -> assertOwesNothing(helper, lab))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(() -> {
                    lab.clear();
                    twin.clear();
                })
                .thenSucceed();
    }

    /**
     * The near lab ran on without the far Incubator. When the Incubator is back, its egg is as it
     * was: it gets no work for the time in which the line ran, and it does not stall for it.
     */
    public static void theFarMachineGetsNoWorkForTheTimeTheLineRan(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, FAR_MACHINE_REGION, 2, true);
        int[] egg = new int[2];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    lab.stock(8, 3);
                    IncubatorFixtures.prepare(helper, lab.incubatorEntity());
                })
                .thenWaitUntil(() -> assertAtWork(helper, lab))
                .thenExecute(() -> {
                    // The Incubator stands from here on, so the numbers are those of its unload.
                    lab.incubatorEntity().setHeldForTests(true);
                    egg[0] = eggTicks(lab.incubatorEntity());
                    egg[1] = eggStall(helper, lab.incubatorEntity());
                })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenWaitUntil(() -> {
                    helper.assertTrue(
                            isBehind(lab.record(), lab.machine(1)), "the Incubator is not behind");
                    assertAlive(helper, lab);
                })
                .thenExecuteFor(100, () -> assertAlive(helper, lab))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(() -> lab.incubatorEntity().setHeldForTests(false))
                .thenWaitUntil(() -> {
                    helper.assertFalse(
                            isBehind(lab.record(), lab.machine(1)), "it is still behind");
                    assertOwesNothing(helper, lab);
                })
                .thenExecute(() -> {
                    IncubatorBlockEntity incubator = lab.incubatorEntity();
                    int worked = eggTicks(incubator) - egg[0];
                    helper.assertTrue(
                            worked >= 0 && worked <= 2, "ticks of work for the egg: " + worked);
                    helper.assertValueEqual(eggStall(helper, incubator), egg[1], "its stall");
                    lab.clear();
                })
                .thenSucceed();
    }

    private static void assertAlive(GameTestHelper helper, Lab lab) {
        helper.assertValueEqual(lab.record().fedTo(), now(helper), "the time of the last feed");
        helper.assertTrue(lab.processor().didTick(now(helper)), "the Processor stands still");
    }

    private static int eggTicks(IncubatorBlockEntity incubator) {
        return incubator.tasks().getFirst().progressTicks();
    }

    /** Returns the ticks in a row in which the egg of the first place did not incubate. */
    static int eggStall(GameTestHelper helper, IncubatorBlockEntity incubator) {
        return IncubatorFixtures.count(helper, incubator, 0, "stall");
    }

    /**
     * A second generator is in a chunk that is loaded and does not tick. The near lab runs on
     * without it, and takes nothing from it: its energy and its fuel stay.
     */
    public static void aBehindGeneratorThatIsLoadedGivesNothing(GameTestHelper helper) {
        SplitRun run = SplitRun.forceLoad(helper, BEHIND_REGION, NOT_TICKING_CHUNKS_APART);
        GeneratorBlockEntity[] generators = new GeneratorBlockEntity[2];
        TestMachineBlockEntity[] machine = new TestMachineBlockEntity[1];
        int[] atStop = new int[3];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    generators[0] = run.placeHomeGenerator();
                    generators[1] = run.placeGenerator();
                    machine[0] = run.placeMachine();
                    for (GeneratorBlockEntity generator : generators) {
                        generator.setItem(0, new ItemStack(Items.COAL, 5));
                    }
                    machine[0].setItem(
                            TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 64));
                })
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                recordAt(helper, run.generatorPos).members().size(), 3, "members"))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    helper.assertTrue(
                                            GridMemoryFixtures.isLoaded(run.level, run.away),
                                            "the far chunk is not loaded");
                                    helper.assertFalse(
                                            generators[1].didTick(now(helper)), "it still ticks");
                                }))
                .thenExecute(() -> {
                    atStop[0] = generators[1].storedFe();
                    atStop[1] = generators[1].burnTicksLeft();
                    atStop[2] = generators[1].countItem(Items.COAL);
                    helper.assertTrue(atStop[0] > 0, "the far generator has no energy to give");
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(
                            isBehind(recordAt(helper, run.generatorPos), run.generatorPos),
                            "the far generator is not behind");
                    assertNearLabRuns(helper, generators[0], machine[0]);
                })
                .thenExecuteFor(
                        50,
                        () -> {
                            assertNearLabRuns(helper, generators[0], machine[0]);
                            helper.assertValueEqual(
                                    generators[1].storedFe(), atStop[0], "FE in the far generator");
                            helper.assertValueEqual(
                                    generators[1].burnTicksLeft(), atStop[1], "its burn ticks");
                            helper.assertValueEqual(
                                    generators[1].countItem(Items.COAL), atStop[2], "its coal");
                        })
                .thenExecute(() -> {
                    for (GeneratorBlockEntity generator : generators) {
                        generator.clearContent();
                    }
                    run.setAwayForced(true);
                })
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> run.clear(0, machine[0]))
                .thenSucceed();
    }

    private static void assertNearLabRuns(
            GameTestHelper helper, GeneratorBlockEntity generator, TestMachineBlockEntity machine) {
        LineRecord record = recordAt(helper, generator.getBlockPos());
        helper.assertValueEqual(record.fedTo(), now(helper), "the time of the last feed");
        helper.assertTrue(machine.didTick(now(helper)), "the near machine stands still");
    }

    /**
     * The middle of a lab is away. The half with the generator has fewer members than the other
     * one, and it is still the half that runs on after 20 seconds.
     */
    public static void theHalfWithTheGeneratorRunsOn(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.nearAndFar(helper, HALVES_REGION, 3, true);
        BlockEntity[] placed = new BlockEntity[3];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    lab.stock(8, 3);
                    lab.addTestMachine(1);
                    lab.addTestMachine(3);
                })
                .thenWaitUntil(() -> {
                    assertAtWork(helper, lab);
                    helper.assertValueEqual(lab.record().members().size(), 5, "members");
                })
                .thenExecute(() -> {
                    placed[0] = lab.generatorEntity();
                    placed[1] = helper.getLevel().getBlockEntity(lab.conduitIn(1));
                    placed[2] = lab.incubatorEntity();
                })
                // A chunk beside a loaded one keeps its conduits in the memory, and they still
                // join the halves. So all three parts go, and only the outer two come back.
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    for (int i = 0; i < placed.length; i++) {
                                        setLoaded(lab, i, false);
                                    }
                                    for (BlockEntity part : placed) {
                                        helper.assertTrue(
                                                part.isRemoved(), "still in memory: " + part);
                                    }
                                }))
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    setLoaded(lab, 0, true);
                                    setLoaded(lab, 2, true);
                                }))
                .thenWaitUntil(() -> assertVerdict(helper, lab.generator(), Verdict.WAIT))
                .thenWaitUntil(() -> {
                    assertAlive(helper, lab);
                    helper.assertTrue(
                            isBehind(lab.record(), lab.machine(1)), "the far half is not behind");
                })
                .thenExecuteFor(20, () -> assertAlive(helper, lab))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenExecute(lab::clear)
                .thenSucceed();
    }

    // The overload rule and the switches in the time away.

    /** Two Basic Generators at one conduit, with two users of 150 FE per tick. */
    private record TwoGenerators(GeneratorBlockEntity first, GeneratorBlockEntity second) {
        static TwoGenerators place(GameTestHelper helper, BlockPos conduit) {
            helper.setBlock(conduit, BlockInit.POWER_CONDUIT.get());
            placeUser(helper, conduit.north(), 150);
            placeUser(helper, conduit.south(), 150);
            return new TwoGenerators(
                    PowerFlowFixtures.placeGenerator(helper, conduit.west()),
                    PowerFlowFixtures.placeGenerator(helper, conduit.east()));
        }
    }

    private static void placeUser(GameTestHelper helper, BlockPos pos, int drawFePerTick) {
        TestConsumerBlockEntity user = PowerFlowFixtures.placeConsumer(helper, pos);
        user.setRatedDrawFePerTick(drawFePerTick);
        user.setDrainFePerTick(drawFePerTick);
    }

    /** The fuel of one of two generators ends in the time away: the other one trips too. */
    public static void theFuelOfOneOfTwoGeneratorsEndsAndTheLineTrips(GameTestHelper helper) {
        TwoGenerators live = TwoGenerators.place(helper, MASTER);
        TwoGenerators away = TwoGenerators.place(helper, SECOND);
        for (TwoGenerators line : List.of(live, away)) {
            setBurnAndEnergy(helper, line.first, 100, 0);
            line.second.setItem(0, new ItemStack(Items.COAL, 4));
        }

        leaveAlone(
                        helper,
                        away.first.getBlockPos(),
                        300,
                        () ->
                                helper.assertFalse(
                                        live.first.isTripped() || away.first.isTripped(),
                                        "tripped with fuel in both"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            live.first.isTripped() && live.second.isTripped(),
                            "the loaded line did not trip");
                    assertSameGenerator(helper, live.first, away.first);
                    assertSameGenerator(helper, live.second, away.second);
                })
                .thenSucceed();
    }

    /** A Basic Generator with a user of 170 FE per tick and two Test Machines of 20. */
    private record TwoJobs(
            GeneratorBlockEntity generator,
            TestMachineBlockEntity first,
            TestMachineBlockEntity second) {
        static TwoJobs place(GameTestHelper helper, BlockPos conduit) {
            helper.setBlock(conduit, BlockInit.POWER_CONDUIT.get());
            placeUser(helper, conduit.north(), 170);
            GeneratorBlockEntity generator =
                    PowerFlowFixtures.placeGenerator(helper, conduit.west());
            generator.setItem(0, new ItemStack(Items.COAL, 4));
            TwoJobs line =
                    new TwoJobs(
                            generator,
                            PowerNetworkGameTests.placeAssembledTestMachine(
                                    helper, conduit.south()),
                            PowerNetworkGameTests.placeAssembledTestMachine(
                                    helper, conduit.east()));
            giveWork(line.first);
            return line;
        }

        static void giveWork(TestMachineBlockEntity machine) {
            machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 10));
        }
    }

    /** The second machine gets work just before the player goes: its draw trips the line. */
    public static void aSecondJobTripsTheLineWhileAway(GameTestHelper helper) {
        TwoJobs live = TwoJobs.place(helper, MASTER);
        TwoJobs away = TwoJobs.place(helper, SECOND);

        leaveAlone(
                        helper,
                        away.generator.getBlockPos(),
                        300,
                        () -> {
                            helper.assertFalse(
                                    live.generator.isTripped() || away.generator.isTripped(),
                                    "tripped by one job");
                            TwoJobs.giveWork(live.second);
                            TwoJobs.giveWork(away.second);
                        })
                .thenExecute(() -> {
                    helper.assertTrue(live.generator.isTripped(), "the loaded line did not trip");
                    assertSameGenerator(helper, live.generator, away.generator);
                    assertSameWork(helper, live.first, away.first);
                    assertSameWork(helper, live.second, away.second);
                })
                .thenSucceed();
    }

    private static void assertSameWork(
            GameTestHelper helper, TestMachineBlockEntity live, TestMachineBlockEntity away) {
        assertNear(
                helper,
                PowerFlowFixtures.work(live),
                PowerFlowFixtures.work(away),
                1,
                "ticks of work");
    }

    /** An overload rides on the stored energy of the generator, and trips it when that ends. */
    public static void theAdvancedGeneratorRidesThenTripsWhileAway(GameTestHelper helper) {
        AdvancedGeneratorFixtures live = placeWithOverload(helper, new BlockPos(6, FLOOR_Y, 6));
        AdvancedGeneratorFixtures away = placeWithOverload(helper, new BlockPos(6, FLOOR_Y, 16));

        leaveAlone(
                        helper,
                        away.core().getBlockPos(),
                        100,
                        () -> {
                            live.assertState(State.ON);
                            away.assertState(State.ON);
                        })
                .thenExecute(() -> {
                    live.assertState(State.TRIPPED);
                    away.assertState(State.TRIPPED);
                    assertSameGenerator(helper, live.core(), away.core());
                })
                .thenSucceed();
    }

    private static AdvancedGeneratorFixtures placeWithOverload(
            GameTestHelper helper, BlockPos core) {
        AdvancedGeneratorFixtures placed =
                AdvancedGeneratorFixtures.place(
                        helper, makeMenuPlayer(helper, core), core, Direction.NORTH);
        BlockPos socket = AdvancedGeneratorFixtures.socketNeighbour(core, Direction.NORTH, 2);
        helper.setBlock(socket, BlockInit.POWER_CONDUIT.get());
        for (BlockPos user : List.of(socket.west(), socket.north(), socket.above())) {
            placeUser(helper, user, 300);
        }
        placed.running(5_000);
        return placed;
    }

    /** A generator that is off, and one that an overload tripped, keep their fuel. */
    public static void anOffOrTrippedGeneratorBurnsNothingForTheTimeAway(GameTestHelper helper) {
        GeneratorBlockEntity off = PowerFlowFixtures.placeGenerator(helper, MASTER);
        GeneratorBlockEntity tripped = PowerFlowFixtures.placeGenerator(helper, SECOND);
        placeUser(helper, SECOND.north(), 300);
        for (GeneratorBlockEntity generator : List.of(off, tripped)) {
            setBurnAndEnergy(helper, generator, 500, 0);
            generator.setItem(0, new ItemStack(Items.COAL, 2));
        }
        off.setSwitchedOn(false);
        int[] burn = new int[2];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(tripped.isTripped(), "no trip at 300 FE per tick");
                            burn[0] = off.burnTicksLeft();
                            burn[1] = tripped.burnTicksLeft();
                            manager(helper).setBackForTests(off.getBlockPos(), 5_000);
                            manager(helper).setBackForTests(tripped.getBlockPos(), 5_000);
                        })
                .thenWaitUntil(() -> {
                    assertOwesNothing(helper, off.getBlockPos());
                    assertOwesNothing(helper, tripped.getBlockPos());
                })
                .thenExecute(() -> {
                    helper.assertTrue(tripped.isTripped(), "the trip cleared by itself");
                    helper.assertValueEqual(off.burnTicksLeft(), burn[0], "burn ticks when off");
                    helper.assertValueEqual(
                            tripped.burnTicksLeft(), burn[1], "burn ticks when tripped");
                    helper.assertValueEqual(off.countItem(Items.COAL), 2, "coal when off");
                    helper.assertValueEqual(tripped.countItem(Items.COAL), 2, "coal when tripped");
                })
                .thenSucceed();
    }

    // Machines on two lines, on none, and on another mod's.

    /** A machine between two generators is on one line, and does each replayed tick once. */
    public static void aMachineOnTwoLinesTicksOnce(GameTestHelper helper) {
        TestMachineBlockEntity live = placeBetweenGenerators(helper, MASTER);
        TestMachineBlockEntity away = placeBetweenGenerators(helper, SECOND);
        GeneratorBlockEntity generator =
                helper.getBlockEntity(SECOND.east(), GeneratorBlockEntity.class);

        leaveAlone(helper, generator.getBlockPos(), 300, () -> {})
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            recordAt(helper, generator.getBlockPos()).members().size(),
                            3,
                            "members of the one line");
                    helper.assertTrue(
                            PowerFlowFixtures.work(live) >= 300, "the loaded machine did not work");
                    assertSameWork(helper, live, away);
                    assertSameGenerator(
                            helper,
                            helper.getBlockEntity(MASTER.east(), GeneratorBlockEntity.class),
                            generator);
                })
                .thenSucceed();
    }

    private static TestMachineBlockEntity placeBetweenGenerators(
            GameTestHelper helper, BlockPos master) {
        TestMachineBlockEntity machine =
                PowerNetworkGameTests.placeAssembledTestMachine(helper, master);
        machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 10));
        for (BlockPos side : List.of(master.west(), master.east())) {
            PowerFlowFixtures.placeGenerator(helper, side).setItem(0, new ItemStack(Items.COAL, 1));
        }
        return machine;
    }

    /** A Processor of a lab that owes a trip is taken up and put down again: it owes nothing. */
    public static void aMachineMovedAsAnItemHasNoOwedTime(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.compact(helper, MASTER, BlockInit.BASIC_GENERATOR.get());
        lab.stock(3, 5);
        // The other side of the generator, for a machine that is two blocks wide.
        BlockPos place = MASTER.east(3);
        long[] placedAt = new long[1];

        helper.startSequence()
                .thenWaitUntil(() -> assertAtWork(helper, lab))
                .thenExecute(() -> {
                    lab.setBack(TRIP);
                    lab.processor().clearContent();
                    helper.getLevel().destroyBlock(lab.machine(0), false);
                    AwayLineFixtures.stockProcessor(
                            helper, ProcessorFixtures.place(helper, place), 5);
                    placedAt[0] = now(helper);
                })
                .thenExecuteAfter(
                        20,
                        () -> {
                            ProcessorBlockEntity moved =
                                    helper.getBlockEntity(place, ProcessorBlockEntity.class);
                            int worked = ProcessorFixtures.progress(moved);
                            helper.assertTrue(
                                    worked > 0 && worked <= now(helper) - placedAt[0],
                                    "ticks of work: " + worked);
                            helper.assertValueEqual(
                                    moved.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount(),
                                    5,
                                    "fossils");
                            helper.assertValueEqual(
                                    recordAt(helper, moved.getBlockPos()).members().size(),
                                    2,
                                    "members of the line");
                            helper.assertValueEqual(
                                    lab.generatorEntity().countItem(Items.COAL), 2, "coal");
                        })
                .thenSucceed();
    }

    /** A machine at a cable of another mod is on no line: its trip is a pause, as before. */
    public static void aMachineOnAnotherModsCablePausesAsToday(GameTestHelper helper) {
        checkPause(helper, PowerTestInit.CABLE.get());
    }

    /** An Incubator at a cable with no generator is on a line that has no record: a pause too. */
    public static void eggsOnALineWithNoGeneratorNeitherGrowNorDie(GameTestHelper helper) {
        checkPause(helper, BlockInit.POWER_CONDUIT.get());
    }

    private static void checkPause(GameTestHelper helper, Block neighbour) {
        IncubatorBlockEntity incubator = IncubatorFixtures.place(helper, MASTER);
        IncubatorFixtures.prepare(helper, incubator);
        helper.setBlock(MASTER.east(), neighbour);
        int[] egg = new int[2];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertTrue(
                                    manager(helper).recordAt(incubator.getBlockPos()) == null,
                                    "the Incubator is on a line with a record");
                            egg[0] = eggTicks(incubator);
                            egg[1] = eggStall(helper, incubator);
                            incubator.setAwayClockForTests(now(helper) - TRIP);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    incubator.awayClock(), now(helper), "its clock");
                            assertEggPaused(helper, incubator, egg, 1);
                        })
                .thenSucceed();
    }

    /** Fails unless the egg grew by the live ticks at most, and stalled for none of the past. */
    private static void assertEggPaused(
            GameTestHelper helper, IncubatorBlockEntity incubator, int[] egg, long liveTicks) {
        helper.assertValueEqual(incubator.eggKind(0), EggKind.INCUBATING, "the egg");
        int grown = eggTicks(incubator) - egg[0];
        helper.assertTrue(grown >= 0 && grown <= liveTicks, "ticks that the egg grew: " + grown);
        int stalled = eggStall(helper, incubator) - egg[1];
        helper.assertTrue(
                stalled >= 0 && stalled <= liveTicks, "ticks that the egg stalled: " + stalled);
    }

    /**
     * Another mod's cable feeds an Incubator on a line whose generator is off. The Incubator takes
     * no part in the replay: its egg neither grows nor stalls, and it is still fed from outside.
     */
    public static void aMachineFedFromOutsideOnADarkLinePausesAsToday(GameTestHelper helper) {
        IncubatorBlockEntity incubator = IncubatorFixtures.place(helper, MASTER);
        IncubatorFixtures.prepare(helper, incubator);
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, MASTER.east());
        generator.setSwitchedOn(false);
        int[] egg = new int[2];
        long[] leftAt = new long[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            feedFromOutside(helper, incubator);
                            egg[0] = eggTicks(incubator);
                            egg[1] = eggStall(helper, incubator);
                            leftAt[0] = now(helper);
                            manager(helper).setBackForTests(generator.getBlockPos(), TRIP);
                        })
                .thenWaitUntil(() -> assertOwesNothing(helper, generator.getBlockPos()))
                .thenExecute(() -> {
                    assertEggPaused(helper, incubator, egg, now(helper) - leftAt[0]);
                    helper.assertTrue(
                            isFedFromOutside(helper, incubator), "the outside feed ended");
                })
                .thenSucceed();
    }

    private static void feedFromOutside(GameTestHelper helper, IncubatorBlockEntity incubator) {
        IncubatorFixtures.editSave(
                helper,
                incubator,
                save -> save.getCompoundOrEmpty(ADDED).putBoolean(OUTSIDE_FED, true));
        helper.assertTrue(isFedFromOutside(helper, incubator), "the save did not take the feed");
    }

    private static boolean isFedFromOutside(GameTestHelper helper, IncubatorBlockEntity incubator) {
        return incubator
                .saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompoundOrEmpty(ADDED)
                .getBooleanOr(OUTSIDE_FED, false);
    }

    /**
     * The generator of that line is switched on: in a live tick the Incubator is a user of its line
     * as before, so the network feeds it again and the outside feed ends.
     */
    public static void aMachineFedFromOutsideComesBackWhenItsLineLights(GameTestHelper helper) {
        IncubatorBlockEntity incubator = IncubatorFixtures.place(helper, MASTER);
        IncubatorFixtures.prepare(helper, incubator);
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, MASTER.east());
        generator.setItem(0, new ItemStack(Items.COAL, 1));
        generator.setSwitchedOn(false);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            feedFromOutside(helper, incubator);
                            generator.setSwitchedOn(true);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () ->
                                helper.assertFalse(
                                        isFedFromOutside(helper, incubator),
                                        "it still counts as fed from outside"))
                .thenSucceed();
    }

    /** With power and no plant matter an egg stalls and dies in the time away, as in a lab. */
    public static void eggsWithPowerAndNoPlantMatterDieAsInALoadedLab(GameTestHelper helper) {
        IncubatorBlockEntity incubator = IncubatorFixtures.place(helper, MASTER);
        IncubatorFixtures.fillBuffer(incubator);
        IncubatorFixtures.putEgg(helper, incubator);
        helper.setBlock(MASTER.east(), BlockInit.CREATIVE_GENERATOR.get());
        BlockPos generator = helper.absolutePos(MASTER.east());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    incubator.eggKind(0), EggKind.INCUBATING, "the egg");
                            manager(helper).setBackForTests(generator, 7_200);
                        })
                .thenWaitUntil(() -> assertOwesNothing(helper, generator))
                .thenExecute(() ->
                        helper.assertValueEqual(incubator.eggKind(0), EggKind.DEAD, "the egg"))
                .thenSucceed();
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
                    PowerNetworkGameTests.runFrozenTicks(helper, 0, () -> {});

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

    /**
     * A structure or a command writes an old save into a generator of the world: it brings no time
     * away, so no fuel burns for it.
     */
    public static void aSaveReadIntoAPlacedGeneratorBringsNoClock(GameTestHelper helper) {
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, MASTER);
        generator.setItem(0, new ItemStack(Items.COAL, 2));

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            CompoundTag tag =
                                    generator.saveWithoutMetadata(
                                            helper.getLevel().registryAccess());
                            tag.putInt("burn_ticks_left", 1_000);
                            tag.putLong("last_burn_game_time", now(helper) - TRIP);
                            GridMemoryFixtures.load(helper, generator, tag);
                            helper.assertValueEqual(
                                    generator.awayClock(), now(helper), "the clock of a copy");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(generator.burnTicksLeft(), 999, "burn ticks");
                            helper.assertValueEqual(generator.countItem(Items.COAL), 1, "coal");
                        })
                .thenSucceed();
    }

    // The other levels, the settings and the cost.

    /**
     * A lab in the Nether, whose time the Overworld moves, does the same as one in the Overworld.
     */
    public static void aLabInTheNetherTicksAndSettles(GameTestHelper helper) {
        ServerLevel nether = nether(helper);
        ChunkPos chunk = ChunkPos.containing(helper.absolutePos(MASTER));
        nether.setChunkForced(chunk.x(), chunk.z(), true);
        nether.getChunk(chunk.x(), chunk.z());
        Lab overworld =
                AwayLineFixtures.compact(helper, MASTER, BlockInit.CREATIVE_GENERATOR.get());
        Lab lab =
                AwayLineFixtures.compact(
                        helper,
                        nether,
                        chunk.getBlockAt(8, AwayLineFixtures.NETHER_Y, 8),
                        BlockInit.CREATIVE_GENERATOR.get());
        int[] atStart = new int[2];
        // Another test counts on a Nether with no other lab, also when this one is red.
        Runnable clear =
                () -> {
                    lab.clear();
                    nether.setChunkForced(chunk.x(), chunk.z(), false);
                };

        helper.startSequence()
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    helper.assertTrue(
                                            nether.isPositionTickingWithEntitiesLoaded(
                                                    chunk.pack()),
                                            "the chunk in the Nether does not tick yet");
                                    assertOwesNothing(helper, lab, overworld);
                                }))
                .thenExecute(() -> {
                    lab.stock(0, 3);
                    overworld.stock(0, 3);
                })
                .thenWaitUntil(() -> assertAtWork(helper, lab, overworld))
                .thenExecute(() -> {
                    atStart[0] = ProcessorFixtures.progress(lab.processor());
                    atStart[1] = ProcessorFixtures.progress(overworld.processor());
                })
                .thenExecuteAfter(
                        100,
                        orClear(
                                clear,
                                () -> {
                                    helper.assertValueEqual(
                                            ProcessorFixtures.progress(lab.processor())
                                                    - atStart[0],
                                            100,
                                            "ticks of work in the Nether");
                                    helper.assertValueEqual(
                                            ProcessorFixtures.progress(overworld.processor())
                                                    - atStart[1],
                                            100,
                                            "ticks of work in the Overworld");
                                    lab.setBack(5_000);
                                    overworld.setBack(5_000);
                                }))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab, overworld))
                .thenExecute(
                        orClear(
                                clear,
                                () -> {
                                    assertWithinOneTick(helper, overworld, lab, 5_000);
                                    helper.assertValueEqual(lab.finishedRuns(), 1, "finished runs");
                                }))
                .thenExecute(clear)
                .thenSucceed();
    }

    /** Returns the step of a test that clears its place when it fails. */
    private static Runnable orClear(Runnable clear, Runnable step) {
        return () -> {
            try {
                step.run();
            } catch (GameTestAssertException red) {
                clear.run();
                throw red;
            }
        };
    }

    /** Returns the Nether of the test's server. */
    static ServerLevel nether(GameTestHelper helper) {
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "the server has no Nether");
        return nether;
    }

    /**
     * A run stands at 1,200 of 4,800 ticks when the run time is set to 2,400. It keeps its share,
     * 600 of 2,400, and the time away counts in ticks of the new run time.
     */
    public static void aChangedRunTimeKeepsTheShareOfTheTimeAway(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.compact(helper, MASTER, BlockInit.CREATIVE_GENERATOR.get());
        int[] progress = new int[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            lab.stock(0, 2);
                            lab.processor().getEnergyStorage().setEnergy(1_000);
                            lab.setBack(1_200);
                            lab.settleTo(now(helper));
                            assertRun(helper, lab, 1_200, 4_800);
                            setRunTime(2_400);
                            lab.release();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            // The run did one live tick more.
                            progress[0] = ProcessorFixtures.progress(lab.processor());
                            helper.assertTrue(
                                    progress[0] == 600 || progress[0] == 601,
                                    "the share after the change: " + progress[0]);
                            lab.setBack(600);
                            lab.settleTo(now(helper));
                            assertRun(helper, lab, progress[0] + 600, 2_400);
                        })
                .thenSucceed();
    }

    private static void assertRun(GameTestHelper helper, Lab lab, int progress, int runTime) {
        ProcessorBlockEntity processor = lab.processor();
        helper.assertValueEqual(ProcessorFixtures.progress(processor), progress, "ticks of work");
        helper.assertValueEqual(
                processor.tasks().getFirst().currentRunTimeTicks(), runTime, "the run time");
    }

    /** Sets the run time of a Processor with no chip; the environment of the test puts it back. */
    private static void setRunTime(int ticks) {
        ModConfigSpec.IntValue runTime =
                NublarConfig.SERVER_SPEC.getValues().get("processor.base_run_time_ticks");
        runTime.set(ticks);
        RuleReloads.changed();
    }

    /**
     * A line of thirty members and twenty other users owes 5,000 ticks: each of its machines has
     * the work of its twin in a line that lived them.
     */
    public static void aLineOfThirtyMembersSettles(GameTestHelper helper) {
        List<TestMachineBlockEntity> live =
                AwayLineFixtures.longLine(helper, LONG_ROW, AwayLineFixtures.LONG_RUN);
        List<TestMachineBlockEntity> away =
                AwayLineFixtures.longLine(helper, LONG_TWIN_ROW, AwayLineFixtures.LONG_RUN);
        for (int i = 0; i < live.size(); i++) {
            for (TestMachineBlockEntity machine : List.of(live.get(i), away.get(i))) {
                machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 64));
            }
        }
        BlockPos generator = AwayLineFixtures.longLineGenerator(helper, LONG_TWIN_ROW);
        // A turn of 2,000 ticks, so that the test does not wait for the budget of play.
        manager(helper).setReplayBudgetForTests(2_000 * 30);

        leaveAlone(
                        helper,
                        generator,
                        5_000,
                        () -> {
                            LineRecord record = recordAt(helper, generator);
                            helper.assertValueEqual(record.members().size(), 30, "members");
                            helper.assertValueEqual(
                                    record.restLoads().size(), 20, "remembered loads");
                        })
                .thenExecute(() -> {
                    helper.assertTrue(
                            PowerFlowFixtures.work(live.getFirst()) >= 5_000,
                            "the loaded line did not work");
                    for (int i = 0; i < live.size(); i++) {
                        assertSameWork(helper, live.get(i), away.get(i));
                        assertNear(
                                helper,
                                live.get(i).storedFe(),
                                away.get(i).storedFe(),
                                NublarConfig.machineBaseDrawFePerTick(),
                                "FE in a machine");
                    }
                })
                .thenSucceed();
    }

    /**
     * Twenty loaded labs at rest: the two entries of the manager make no object in 1,000 ticks. The
     * labs stand in the Nether, whose manager has no other line, and the test moves the time and
     * ticks the blocks itself, so that it can read the bytes of each call.
     */
    public static void aQuietTickOfTwentyLinesMakesNothing(GameTestHelper helper) {
        ServerLevel nether = nether(helper);
        ChunkPos chunk = ChunkPos.containing(helper.absolutePos(MASTER));
        nether.setChunkForced(chunk.x(), chunk.z(), true);
        nether.getChunk(chunk.x(), chunk.z());
        List<Lab> labs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            BlockPos master = chunk.getBlockAt(2 + i % 4 * 4, AwayLineFixtures.NETHER_Y, i / 4 * 3);
            Lab lab =
                    AwayLineFixtures.compact(
                            helper, nether, master, BlockInit.BASIC_GENERATOR.get());
            lab.processor().getEnergyStorage().setEnergy(1_000);
            labs.add(lab);
        }

        helper.startSequence()
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    for (Lab lab : labs) {
                                        assertOwesNothing(helper, lab);
                                    }
                                }))
                .thenIdle(20)
                .thenExecute(() -> {
                    // The first ticks load classes, which is no work of a quiet tick.
                    long bytes = readBytesOfTicks(nether, labs, 200, 1_000);
                    labs.forEach(Lab::clear);
                    nether.setChunkForced(chunk.x(), chunk.z(), false);
                    helper.assertValueEqual(bytes, 0L, "bytes in 1,000 quiet ticks");
                })
                .thenSucceed();
    }

    /**
     * Runs the first ticks and then {@code ticks} ticks of the labs, and returns the bytes that the
     * manager allocated in the latter. All of them are in one run: the time goes back at the end,
     * and a line whose clocks lie in the future is not quiet.
     */
    private static long readBytesOfTicks(
            ServerLevel level, List<Lab> labs, int firstTicks, int ticks) {
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        PowerNetworkManager manager = PowerNetworkManager.get(level);
        ServerLevelData time = level.getServer().getWorldData().overworldData();
        long start = level.getGameTime();
        long bytes = 0;
        try {
            for (int tick = 1; tick <= firstTicks + ticks; tick++) {
                if (tick == firstTicks + 1) {
                    bytes = 0;
                }
                // The Overworld ticks first and moves the time of every level.
                time.setGameTime(start + tick);
                long before = threads.getCurrentThreadAllocatedBytes();
                manager.beforeTick(level);
                bytes += threads.getCurrentThreadAllocatedBytes() - before;
                for (Lab lab : labs) {
                    GeneratorBlockEntity generator = lab.generatorEntity();
                    generator.tick(
                            level, generator.getBlockPos(), generator.getBlockState(), generator);
                    ProcessorBlockEntity processor = lab.processor();
                    MachineBlockEntity.serverTick(
                            level, processor.getBlockPos(), processor.getBlockState(), processor);
                }
                before = threads.getCurrentThreadAllocatedBytes();
                manager.tick(level);
                bytes += threads.getCurrentThreadAllocatedBytes() - before;
            }
        } finally {
            time.setGameTime(start);
        }
        return bytes;
    }
}
