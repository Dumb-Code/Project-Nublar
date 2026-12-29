package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.assertWithinOneTick;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.setLoaded;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.FLOOR_Y;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.block.entity.AdvancedGeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.MachineFrameworkGameTests;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.power.LineRecord;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.BreakerRule.State;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The lab has worked while the player was away: a line replays the ticks that it owes, in slices,
 * by the rules of a loaded lab. The tests run in the environment {@link AwayReplayTestEnvironment},
 * but for {@link #theTimeAwayIsOnInAFreshWorld}.
 *
 * <p>The numbers are those of the default config: a Basic Generator makes 200 FE per tick and holds
 * 20,000 FE, a coal burns for 1,600 ticks, a Processor draws 20 FE per tick, holds 1,000 FE and
 * takes 4,800 ticks and 250 mB of water for a fossil.
 *
 * <p>A test that wants a trip sets the clocks of its lab back. A test that wants a twin holds one
 * of two equal labs for some ticks, as if the player were away from it, while the other one lives.
 */
public final class AwayLineGameTests {
    // Regions of the far west, after those of AwayLineEdgeGameTests.
    private static final int UNLOADED_REGION = 40;
    private static final int UNLOADED_TWIN_REGION = 41;
    private static final int CABLE_REGION = 42;

    /** The Processors of two labs in the arena. */
    private static final BlockPos MASTER = new BlockPos(3, FLOOR_Y, 3);

    private static final BlockPos SECOND = MASTER.south(8);

    /** Ticks for a placed block to join its line and to feed once. */
    private static final int JOIN_TICKS = 2;

    /** Half an hour, the trip that the package is made for. */
    private static final int TRIP = 36_000;

    private static final int RUN_TICKS = 4_800;
    private static final int PROCESSOR_FE = 1_000;
    private static final int GENERATOR_FE = 20_000;

    /** The members of a compact lab. */
    private static final int LAB_MEMBERS = 2;

    /** Ticks in which a generator fills a Processor and two fence posts. */
    private static final int FILL_TICKS = 40;

    /** A trip that a full generator can pay for with no fuel. */
    private static final int FENCE_TRIP = 300;

    /** What a Processor at work and two fence posts take together. */
    private static final int LAB_WITH_FENCE_FE_PER_TICK = 40;

    private AwayLineGameTests() {
        throw new AssertionError("No instances");
    }

    // What the tests share.

    private static long now(GameTestHelper helper) {
        return helper.getLevel().getGameTime();
    }

    private static PowerNetworkManager manager(GameTestHelper helper) {
        return PowerNetworkManager.get(helper.getLevel());
    }

    private static Lab basicLab(GameTestHelper helper, BlockPos master) {
        return AwayLineFixtures.compact(helper, master, BlockInit.BASIC_GENERATOR.get());
    }

    private static Lab creativeLab(GameTestHelper helper, BlockPos master) {
        return AwayLineFixtures.compact(helper, master, BlockInit.CREATIVE_GENERATOR.get());
    }

    private static void assertOwesNothing(GameTestHelper helper, Lab... labs) {
        for (Lab lab : labs) {
            helper.assertTrue(lab.owesNothing(), "a lab still owes time: " + lab.record());
        }
    }

    private static int fossils(Lab lab) {
        return lab.processor().getItem(ProcessorBlockEntity.SLOT_INPUT).getCount();
    }

    /** Fails unless the lab has had a slice and owes more time: it is between two slices. */
    private static void assertBetweenSlices(GameTestHelper helper, Lab lab) {
        helper.assertTrue(
                lab.record().settlements() > 0 && !lab.owesNothing(),
                "the lab is not between two slices");
        helper.assertValueEqual(
                lab.processor().awayClock(), lab.record().fedTo(), "the clock after a slice");
    }

    private static void assertStored(
            GameTestHelper helper, GeneratorBlockEntity generator, int storedFe, String when) {
        helper.assertValueEqual(generator.storedFe(), storedFe, "FE in the generator " + when);
    }

    /** Sets the burn time and the energy of a placed generator through its save. */
    private static void setBurnAndEnergy(
            GameTestHelper helper, GeneratorBlockEntity generator, int burnTicks, int storedFe) {
        CompoundTag tag = generator.saveWithoutMetadata(helper.getLevel().registryAccess());
        tag.putInt("burn_ticks_left", burnTicks);
        tag.putInt("energy", storedFe);
        GridMemoryFixtures.load(helper, generator, tag);
    }

    // The work of a trip.

    /**
     * A lab has coal for 20 minutes and is away for 30: it has done 20 minutes of work and what its
     * buffers gave. The ticks after that pass at rest and cost nothing.
     */
    public static void aTripOfThirtyMinutesWithCoalForTwentyGivesTwentyMinutesOfWork(
            GameTestHelper helper) {
        checkCoalForTwentyMinutes(helper, TRIP);
    }

    /** Ten hours away give the same lab, for the same number of replayed ticks. */
    public static void tenHoursAtRestCostNoMoreThanThirtyMinutes(GameTestHelper helper) {
        checkCoalForTwentyMinutes(helper, 720_000);
    }

    private static void checkCoalForTwentyMinutes(GameTestHelper helper, int ticksAway) {
        Lab lab = basicLab(helper, MASTER);
        lab.stock(15, 10);

        helper.startSequence()
                .thenExecuteAfter(1, () -> lab.setBack(ticksAway))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    ProcessorBlockEntity processor = lab.processor();
                    helper.assertValueEqual(lab.finishedRuns(), 5, "finished runs");
                    helper.assertValueEqual(lab.tubesInOutput(), 5, "tubes in the output");
                    helper.assertValueEqual(fossils(lab), 5, "fossils left");
                    helper.assertValueEqual(processor.waterMb(), 1_250, "mB of water");
                    helper.assertValueEqual(processor.storedFe(), 0, "FE in the Processor");

                    GeneratorBlockEntity generator = lab.generatorEntity();
                    helper.assertValueEqual(generator.countItem(Items.COAL), 0, "coal");
                    helper.assertValueEqual(generator.burnTicksLeft(), 0, "burn ticks");
                    assertStored(helper, generator, 0, "after the trip");

                    long replayed = lab.record().replayedTicks();
                    helper.assertTrue(
                            replayed >= 24_000 && replayed <= 26_000, "replayed ticks " + replayed);
                })
                .thenSucceed();
    }

    /** Fuel for all of the time: the buffers of an idle lab end as full as those of its twin. */
    public static void thePowerBarsEndFull(GameTestHelper helper) {
        List<SequencerBlockEntity> sequencers = new ArrayList<>();
        List<GeneratorBlockEntity> generators = new ArrayList<>();
        for (BlockPos master : List.of(new BlockPos(6, FLOOR_Y, 5), new BlockPos(6, FLOOR_Y, 14))) {
            SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, master);
            sequencer.getEnergyStorage().setEnergy(0);
            sequencers.add(sequencer);
            GeneratorBlockEntity generator =
                    PowerFlowFixtures.placeGenerator(helper, master.east());
            generator.setItem(0, new ItemStack(Items.COAL, 2));
            generators.add(generator);
        }
        BlockPos away = generators.get(1).getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS, () -> AwayLineFixtures.hold(helper.getLevel(), away, true))
                .thenExecuteAfter(400, () -> AwayLineFixtures.hold(helper.getLevel(), away, false))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                AwayLineFixtures.owesNothing(helper.getLevel(), away),
                                "the lab still owes time"))
                .thenExecute(() -> {
                    for (SequencerBlockEntity sequencer : sequencers) {
                        helper.assertValueEqual(
                                sequencer.storedFe(),
                                sequencer.getEnergyStorage().getCapacity(),
                                "FE in the Sequencer");
                    }
                    assertStored(
                            helper,
                            generators.get(1),
                            generators.get(0).storedFe(),
                            "as in the twin");
                    helper.assertValueEqual(
                            generators.get(1).burnTicksLeft(),
                            generators.get(0).burnTicksLeft(),
                            "burn ticks");
                })
                .thenSucceed();
    }

    /** Power without an end: 36,000 ticks are seven runs of 4,800 and half of the next one. */
    public static void aCreativeGeneratorPaysForAllOfTheTimeAway(GameTestHelper helper) {
        Lab lab = creativeLab(helper, MASTER);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            fillAndStock(lab);
                            lab.setBack(TRIP);
                            lab.settleTo(now(helper));
                            assertWork(helper, lab, 7, 2_400);
                        })
                .thenSucceed();
    }

    private static void fillAndStock(Lab lab) {
        lab.stock(0, 10);
        lab.processor().getEnergyStorage().setEnergy(PROCESSOR_FE);
    }

    private static void assertWork(GameTestHelper helper, Lab lab, int runs, int progress) {
        helper.assertValueEqual(lab.finishedRuns(), runs, "finished runs");
        helper.assertValueEqual(
                ProcessorFixtures.progress(lab.processor()), progress, "ticks of the next run");
    }

    /**
     * The time away is on with no set-up: this test runs in the default environment. A lab that
     * stood still for 40 ticks gets the work of them.
     */
    public static void theTimeAwayIsOnInAFreshWorld(GameTestHelper helper) {
        Lab lab = creativeLab(helper, MASTER);

        helper.startSequence()
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() -> {
                    lab.stock(0, 1);
                    lab.hold();
                })
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertValueEqual(
                                    ProcessorFixtures.progress(lab.processor()),
                                    0,
                                    "ticks of work in the wait");
                            helper.assertValueEqual(
                                    manager(helper).verdictAt(lab.generator()),
                                    Verdict.SETTLE,
                                    "the verdict after the wait");
                            lab.release();
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertOwesNothing(helper, lab);
                            helper.assertTrue(lab.record().settlements() > 0, "no settlement");
                            int progress = ProcessorFixtures.progress(lab.processor());
                            helper.assertTrue(
                                    progress >= 40, "only " + progress + " ticks of work");
                        })
                .thenSucceed();
    }

    /**
     * An idle machine marks no chunk, so its saved clock can be older than the lab's last feed. It
     * gets only the ticks after that feed: 6,000 and not 36,000.
     */
    public static void anIdleMachineGetsNoTimeInWhichItWasLoaded(GameTestHelper helper) {
        Lab lab = creativeLab(helper, MASTER);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            fillAndStock(lab);
                            lab.setBack(6_000);
                            lab.processor().setAwayClockForTests(now(helper) - TRIP);
                            lab.settleTo(now(helper));
                            assertWork(helper, lab, 1, 6_000 - RUN_TICKS);
                        })
                .thenSucceed();
    }

    // The slices.

    /**
     * 5,000 ticks with a budget of 2,000 line ticks: three slices in three ticks of the level, and
     * the lab lives again in the third one. Between two slices it holds what a real lab holds.
     */
    public static void aSettlementTakesSlices(GameTestHelper helper) {
        Lab lab = creativeLab(helper, MASTER);
        lab.stock(0, 3);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            manager(helper).setReplayBudgetForTests(2_000 * LAB_MEMBERS);
                            lab.setBack(5_000);
                        })
                .thenExecuteAfter(1, () -> assertSlices(helper, lab, 1, 2_000))
                .thenExecuteAfter(1, () -> assertSlices(helper, lab, 2, 4_000))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(lab.record().settlements(), 3L, "slices");
                            helper.assertValueEqual(
                                    lab.record().replayedTicks(), 5_002L, "replayed ticks");
                            assertOwesNothing(helper, lab);
                            helper.assertTrue(
                                    lab.processor().didTick(now(helper)), "it does not live");
                            helper.assertValueEqual(lab.finishedRuns(), 1, "finished runs");
                            helper.assertValueEqual(fossils(lab), 2, "fossils left");
                        })
                .thenSucceed();
    }

    private static void assertSlices(GameTestHelper helper, Lab lab, int slices, int ticks) {
        LineRecord record = lab.record();
        helper.assertValueEqual(record.settlements(), (long) slices, "slices");
        helper.assertValueEqual(record.replayedTicks(), (long) ticks, "replayed ticks");
        assertBetweenSlices(helper, lab);
        helper.assertFalse(lab.processor().didTick(now(helper)), "it did not wait");
        helper.assertValueEqual(fossils(lab), 3, "fossils in the slot");
        helper.assertValueEqual(lab.tubesInOutput(), 0, "tubes in the output");
    }

    /** A hopper takes a finished tube between two slices. No item is lost, and none is made. */
    public static void aHopperBetweenTwoSlicesMeetsARealMachine(GameTestHelper helper) {
        Lab lab = creativeLab(helper, MASTER);
        Lab twin = creativeLab(helper, SECOND);
        HopperBlockEntity[] hopper = new HopperBlockEntity[1];

        startTwoTrips(helper, lab, twin, 10_000)
                .thenWaitUntil(() -> {
                    assertBetweenSlices(helper, lab);
                    helper.assertTrue(lab.tubesInOutput() > 0, "no finished run yet");
                })
                .thenExecute(() -> {
                    hopper[0] =
                            MachineFrameworkGameTests.placeHopper(
                                    helper, MASTER.below(), Direction.DOWN);
                    HopperBlockEntity.suckInItems(helper.getLevel(), hopper[0]);
                    helper.assertFalse(hopper[0].isEmpty(), "the hopper took nothing");
                })
                .thenWaitUntil(() -> assertOwesNothing(helper, lab, twin))
                .thenExecute(() -> {
                    assertWithinOneTick(helper, lab, twin, 9_900);
                    int inHopper = 0;
                    for (int i = 0; i < hopper[0].getContainerSize(); i++) {
                        inHopper += hopper[0].getItem(i).getCount();
                    }
                    helper.assertValueEqual(
                            lab.tubesInOutput() + inHopper,
                            lab.finishedRuns(),
                            "tubes in the output and in the hopper");
                    helper.assertValueEqual(
                            fossils(lab) + lab.finishedRuns(), 10, "fossils that went in");
                })
                .thenSucceed();
    }

    /** Two equal labs with ten fossils each go away at the same tick, for the same time. */
    private static GameTestSequence startTwoTrips(
            GameTestHelper helper, Lab lab, Lab twin, int ticksAway) {
        lab.stock(0, 10);
        twin.stock(0, 10);
        return helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            lab.setBack(ticksAway);
                            twin.setBack(ticksAway);
                        });
    }

    /** The lab leaves the memory between two slices and comes back: as the lab that stayed. */
    public static void anUnloadBetweenTwoSlicesChangesNothing(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, UNLOADED_REGION, 2);
        Lab twin = AwayLineFixtures.home(helper, UNLOADED_TWIN_REGION);
        ProcessorBlockEntity[] before = new ProcessorBlockEntity[1];

        helper.startSequence()
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    lab.assertTicks();
                                    twin.assertTicks();
                                }))
                .thenExecute(() -> {
                    lab.stock(10, 5);
                    twin.stock(10, 5);
                })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            lab.setBack(6_000);
                            twin.setBack(6_000);
                        })
                .thenWaitUntil(() -> assertBetweenSlices(helper, lab))
                .thenExecute(() -> before[0] = lab.processor())
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    setLoaded(lab, 0, false);
                                    setLoaded(lab, 1, false);
                                    helper.assertTrue(
                                            before[0].isRemoved(), "the lab is still in memory");
                                }))
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () -> {
                                    setLoaded(lab, 0, true);
                                    setLoaded(lab, 1, true);
                                }))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab, twin))
                .thenExecute(() -> {
                    helper.assertTrue(lab.processor() != before[0], "it never left the memory");
                    assertWithinOneTick(helper, lab, twin, 5_900);
                    lab.clear();
                    twin.clear();
                })
                .thenSucceed();
    }

    /** Both blocks go through their save between two slices: as the lab that nobody saved. */
    public static void aSaveBetweenTwoSlicesChangesNothing(GameTestHelper helper) {
        Lab lab = basicLab(helper, MASTER);
        Lab twin = basicLab(helper, SECOND);
        for (Lab each : List.of(lab, twin)) {
            each.generatorEntity().setItem(0, new ItemStack(Items.COAL, 8));
        }

        startTwoTrips(helper, lab, twin, 6_000)
                .thenWaitUntil(() -> assertBetweenSlices(helper, lab))
                .thenExecute(() -> {
                    long clock = lab.processor().awayClock();
                    ProcessorBlockEntity before = lab.processor();
                    AwayLineFixtures.saveAndLoad(helper.getLevel(), lab.machine(0));
                    AwayLineFixtures.saveAndLoad(helper.getLevel(), lab.generator());
                    helper.assertTrue(lab.processor() != before, "it is the old Processor");
                    helper.assertValueEqual(lab.processor().awayClock(), clock, "its saved clock");
                })
                .thenWaitUntil(() -> assertOwesNothing(helper, lab, twin))
                .thenExecute(() -> assertWithinOneTick(helper, lab, twin, 5_900))
                .thenSucceed();
    }

    /** The Processor breaks between two slices: it drops what its slots held, each stack once. */
    public static void aBreakBetweenTwoSlicesDropsEachItemOnce(GameTestHelper helper) {
        Lab lab = creativeLab(helper, MASTER);
        lab.stock(0, 10);

        helper.startSequence()
                .thenExecuteAfter(JOIN_TICKS, () -> lab.setBack(10_000))
                .thenWaitUntil(() -> {
                    assertBetweenSlices(helper, lab);
                    helper.assertTrue(lab.tubesInOutput() > 0, "no finished run yet");
                })
                .thenExecute(() -> {
                    ProcessorBlockEntity processor = lab.processor();
                    List<ItemStack> held = new ArrayList<>();
                    for (int i = 0; i < processor.getContainerSize(); i++) {
                        if (!processor.getItem(i).isEmpty()) {
                            held.add(processor.getItem(i).copy());
                        }
                    }
                    helper.getLevel().destroyBlock(lab.machine(0), true);

                    List<ItemStack> drops = new ArrayList<>();
                    AABB around = new AABB(lab.machine(0)).inflate(4);
                    for (ItemEntity item :
                            helper.getLevel().getEntitiesOfClass(ItemEntity.class, around)) {
                        drops.add(item.getItem());
                    }
                    for (ItemStack stack : held) {
                        helper.assertValueEqual(
                                count(drops, stack), count(held, stack), "dropped of " + stack);
                    }
                })
                .thenSucceed();
    }

    private static int count(List<ItemStack> stacks, ItemStack wanted) {
        int count = 0;
        for (ItemStack stack : stacks) {
            count += ItemStack.isSameItemSameComponents(stack, wanted) ? stack.getCount() : 0;
        }
        return count;
    }

    /**
     * Twenty labs of two members come back at once, with a budget of 2,000 member ticks: in each
     * tick of the level ten of them have a turn of 100 line ticks, and after two ticks each lab has
     * had one.
     */
    public static void twentyLinesTakeTurns(GameTestHelper helper) {
        List<Lab> labs = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            Lab lab = creativeLab(helper, new BlockPos(3 + i % 4 * 5, FLOOR_Y, 2 + i / 4 * 4));
            lab.stock(0, 3);
            labs.add(lab);
        }
        long[] replayed = new long[labs.size()];

        GameTestSequence sequence =
                helper.startSequence()
                        .thenExecuteAfter(
                                JOIN_TICKS,
                                () -> {
                                    manager(helper).setReplayBudgetForTests(2_000);
                                    for (Lab lab : labs) {
                                        lab.setBack(5_000);
                                    }
                                });
        for (int tick = 1; tick <= 6; tick++) {
            int turnsOfEach = tick / 2;
            sequence.thenExecuteAfter(
                    1,
                    () -> {
                        int turns = 0;
                        for (int i = 0; i < replayed.length; i++) {
                            long total = labs.get(i).record().replayedTicks();
                            long slice = total - replayed[i];
                            replayed[i] = total;
                            turns += slice > 0 ? 1 : 0;
                            helper.assertTrue(
                                    slice == 0 || slice == 100, "a turn of " + slice + " ticks");
                            helper.assertTrue(
                                    total >= turnsOfEach * 100L,
                                    "a lab still waits for its turn " + turnsOfEach);
                        }
                        helper.assertValueEqual(turns, 10, "turns in this tick");
                    });
        }
        sequence.thenExecute(() -> labs.forEach(Lab::clear)).thenSucceed();
    }

    /**
     * One tick of a line of thirty members costs more than a budget of 20 member ticks. Each tick
     * of the level replays one tick of it all the same. While the machines work it goes on to owe
     * as much; when their work is done, it passes the rest at once and owes nothing.
     */
    public static void aLineThatCostsMoreThanTheBudgetStillSettles(GameTestHelper helper) {
        int row = 6;
        List<TestMachineBlockEntity> machines = AwayLineFixtures.longLine(helper, row, 0);
        BlockPos generator = AwayLineFixtures.longLineGenerator(helper, row);
        long[] replayed = new long[1];
        String[] fault = new String[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertValueEqual(
                                    recordAt(helper, generator).members().size(), 30, "members");
                            for (TestMachineBlockEntity machine : machines) {
                                machine.setItem(
                                        TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
                            }
                            manager(helper).setReplayBudgetForTests(20);
                            manager(helper).setBackForTests(generator, 50);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            replayed[0] = recordAt(helper, generator).replayedTicks();
                            helper.assertValueEqual(replayed[0], 1L, "replayed ticks");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertFalse(
                                    AwayLineFixtures.owesNothing(helper.getLevel(), generator),
                                    "the machines cannot have done their work yet");
                            replayed[0] = recordAt(helper, generator).replayedTicks();
                        })
                .thenWaitUntil(() -> {
                    // The first call is in the tick that was read above.
                    long total = recordAt(helper, generator).replayedTicks();
                    long slice = total - replayed[0];
                    replayed[0] = total;
                    if (slice > 1) {
                        fault[0] = "a slice of " + slice + " ticks";
                    }
                    helper.assertTrue(
                            AwayLineFixtures.owesNothing(helper.getLevel(), generator),
                            "the line still owes time");
                })
                .thenExecute(() -> {
                    helper.assertTrue(fault[0] == null, "" + fault[0]);
                    for (TestMachineBlockEntity machine : machines) {
                        helper.assertValueEqual(
                                machine.getItem(TestMachine.SLOT_OUTPUT).getCount(),
                                1,
                                "finished runs of a machine");
                    }
                })
                .thenSucceed();
    }

    private static LineRecord recordAt(GameTestHelper helper, BlockPos member) {
        LineRecord record = manager(helper).recordAt(member);
        helper.assertTrue(record != null, "no record knows " + member);
        return record;
    }

    // Generators that give up their time.

    /**
     * The player switches a generator on while its line still waits for its turns: it burns nothing
     * for the time before the click, and one tick for each tick after it.
     */
    public static void aSwitchOnInTheWaitBurnsNothingForThePast(GameTestHelper helper) {
        Lab lab = creativeLab(helper, MASTER);
        GeneratorBlockEntity basic = PowerFlowFixtures.placeGenerator(helper, MASTER.east(2));
        basic.setItem(0, new ItemStack(Items.COAL, 10));
        basic.setSwitchedOn(false);
        long[] clicked = new long[2];
        long[] lastClock = new long[1];
        String[] fault = new String[1];

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            lab.stock(0, 10);
                            lab.setBack(6_000);
                            clicked[0] = now(helper);
                            clicked[1] = lab.record().settlements();
                            basic.setSwitchedOn(true);
                            lastClock[0] = basic.awayClock();
                            helper.assertValueEqual(lastClock[0], clicked[0], "its clock");
                        })
                .thenWaitUntil(() -> {
                    if (basic.awayClock() < lastClock[0]) {
                        fault[0] = "the clock went back to " + basic.awayClock();
                    }
                    lastClock[0] = basic.awayClock();
                    assertOwesNothing(helper, lab);
                })
                .thenExecute(() -> {
                    helper.assertTrue(fault[0] == null, "" + fault[0]);
                    helper.assertTrue(
                            lab.record().settlements() - clicked[1] >= 3, "fewer than 3 slices");
                    helper.assertValueEqual(basic.countItem(Items.COAL), 9, "coal");
                    helper.assertValueEqual(
                            (long) basic.burnTicksLeft(),
                            1_600 - (now(helper) - clicked[0]),
                            "burn ticks left");
                })
                .thenSucceed();
    }

    /** An Advanced Generator gets its start click in the wait: the engine starts 63 ticks later. */
    public static void aStartClickInTheWaitBurnsNothingForThePast(GameTestHelper helper) {
        AdvancedGeneratorFixtures placed = AdvancedGeneratorFixtures.place(helper);
        AdvancedGeneratorBlockEntity core = placed.core();
        placed.fuel(1);

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            manager(helper).setBackForTests(core.getBlockPos(), 5_000);
                            placed.click(State.STARTING);
                        })
                .thenExecuteAfter(
                        62,
                        () -> {
                            placed.assertState(State.STARTING);
                            helper.assertValueEqual(core.countItem(Items.COAL), 1, "coal");
                            placed.assertStored(0);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            placed.assertState(State.ON);
                            helper.assertValueEqual(core.countItem(Items.COAL), 0, "coal");
                            helper.assertValueEqual(core.burnTicksLeft(), 3_199, "burn ticks left");
                            placed.assertStored(800);
                        })
                .thenSucceed();
    }

    /**
     * Two dark labs get their generator switched on at one tick. The second one is away then, and
     * owes 5,500 ticks more: they pass at rest up to the click, and its lab works from there on.
     */
    public static void restStopsBeforeAGeneratorComesIn(GameTestHelper helper) {
        Lab live = basicLab(helper, MASTER);
        Lab away = basicLab(helper, SECOND);
        for (Lab lab : List.of(live, away)) {
            lab.stock(2, 2);
            lab.generatorEntity().setSwitchedOn(false);
        }

        helper.startSequence()
                .thenWaitUntil(() -> {
                    for (Lab lab : List.of(live, away)) {
                        helper.assertTrue(
                                ProcessorFixtures.noPower(lab.processor()), "it is not dark yet");
                    }
                })
                .thenExecuteAfter(
                        20,
                        () -> {
                            away.hold();
                            away.setBack(5_500);
                            live.generatorEntity().setSwitchedOn(true);
                            away.generatorEntity().setSwitchedOn(true);
                        })
                .thenExecuteAfter(
                        500,
                        () -> {
                            away.settleTo(now(helper));
                            assertWithinOneTick(helper, live, away, 400);
                        })
                .thenSucceed();
    }

    /**
     * A cable of another mod pulls at the generator. It gets nothing while the line waits for its
     * far part, and nothing between two slices, but again after the first live feed.
     */
    public static void aWaitingGeneratorGivesNothingToACableThatPulls(GameTestHelper helper) {
        Lab lab = AwayLineFixtures.away(helper, CABLE_REGION, 2);
        BlockPos place = lab.generator().west();
        TestCableBlockEntity[] cable = new TestCableBlockEntity[1];
        long[] held = new long[3];

        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, lab::assertTicks))
                .thenExecute(() -> {
                    helper.getLevel()
                            .setBlockAndUpdate(
                                    place, PowerTestInit.CABLE.get().defaultBlockState());
                    cable[0] =
                            GridMemoryFixtures.blockEntityAt(
                                    helper, place, TestCableBlockEntity.class);
                    lab.stock(3, 1);
                })
                .thenWaitUntil(
                        () -> helper.assertTrue(cable[0].takenFe() > 0, "the cable got nothing"))
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, false)))
                .thenExecuteAfter(
                        1,
                        () -> {
                            held[0] = cable[0].takenFe();
                            held[1] = lab.generatorEntity().storedFe();
                            held[2] = lab.record().settlements();
                        })
                .thenExecuteFor(
                        2_500,
                        () -> {
                            helper.assertValueEqual(
                                    cable[0].takenFe(), held[0], "FE that the cable took");
                            helper.assertValueEqual(
                                    (long) lab.generatorEntity().storedFe(),
                                    held[1],
                                    "FE in the generator");
                        })
                .thenWaitUntil(chunkWait(helper, () -> setLoaded(lab, 1, true)))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                lab.record().settlements() > held[2] && !lab.owesNothing(),
                                "the lab is not between two slices"))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                cable[0].takenFe(), held[0], "FE that the cable took"))
                .thenWaitUntil(() -> assertOwesNothing(helper, lab))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                cable[0].takenFe(), held[0], "FE that the cable took"))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertTrue(
                                    cable[0].takenFe() > held[0], "the cable gets nothing again");
                            helper.getLevel()
                                    .setBlockAndUpdate(place, Blocks.AIR.defaultBlockState());
                            lab.clear();
                        })
                .thenSucceed();
    }

    // The rest of the line.

    /** A fence far away drew 100 FE per tick: 50 ticks take 5,000 FE out of the buffer. */
    public static void theRestCountsWithItsLastDraw(GameTestHelper helper) {
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, MASTER);
        BlockPos pos = generator.getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            generator.getEnergyStorage().setEnergy(GENERATOR_FE);
                            manager(helper).addRestLoadForTests(pos, 100, 0, false);
                            manager(helper).setBackForTests(pos, 50);
                            manager(helper).settleForTests(pos, now(helper));
                            assertStored(helper, generator, 15_000, "after 50 ticks");
                        })
                .thenSucceed();
    }

    /**
     * The fuel ends in the first of three ticks. That tick leaves the energy as it was, but the
     * next one does not: the line is not at rest.
     */
    public static void theLastBurningTickIsNotRest(GameTestHelper helper) {
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, MASTER);
        BlockPos pos = generator.getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            setBurnAndEnergy(helper, generator, 1, 19_900);
                            manager(helper).addRestLoadForTests(pos, 100, 0, false);
                            manager(helper).setBackForTests(pos, 3);
                            for (int tick = 1; tick <= 3; tick++) {
                                manager(helper).settleForTests(pos, now(helper) - 3 + tick);
                                assertStored(
                                        helper,
                                        generator,
                                        20_000 - 100 * tick,
                                        "after tick " + tick);
                            }
                        })
                .thenSucceed();
    }

    /** A load of 300 FE per tick on a generator of 200 trips it, away as in a loaded lab. */
    public static void theRestTripsTheLineWhileAway(GameTestHelper helper) {
        GeneratorBlockEntity away = PowerFlowFixtures.placeGenerator(helper, MASTER);
        GeneratorBlockEntity live = PowerFlowFixtures.placeGenerator(helper, SECOND);
        for (GeneratorBlockEntity generator : List.of(away, live)) {
            generator.setItem(0, new ItemStack(Items.COAL, 4));
        }
        BlockPos pos = away.getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            helper.assertFalse(
                                    away.isTripped() || live.isTripped(), "tripped too early");
                            manager(helper).addRestLoadForTests(pos, 300, 0, false);
                            manager(helper).setBackForTests(pos, 50);
                            manager(helper).settleForTests(pos, now(helper));
                            helper.assertTrue(away.isTripped(), "the line did not trip");
                            PowerFlowFixtures.placeConsumer(helper, SECOND.north())
                                    .setRatedDrawFePerTick(300);
                        })
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> helper.assertTrue(live.isTripped(), "a loaded line does not trip"))
                .thenSucceed();
    }

    /**
     * Fences that spend 300 FE per tick on a generator of 200: they take all that it has, and trip
     * nothing, as in a loaded lab.
     */
    public static void fencesTakeWhatIsLeftAndTripNothing(GameTestHelper helper) {
        GeneratorBlockEntity generator = PowerFlowFixtures.placeGenerator(helper, MASTER);
        generator.setItem(0, new ItemStack(Items.COAL, 4));
        BlockPos pos = generator.getBlockPos();

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            generator.getEnergyStorage().setEnergy(0);
                            manager(helper).addRestLoadForTests(pos, 300, 0, true);
                            manager(helper).setBackForTests(pos, 50);
                            manager(helper).settleForTests(pos, now(helper));
                            helper.assertFalse(generator.isTripped(), "a fence tripped the line");
                            assertStored(helper, generator, 0, "after 50 ticks");
                        })
                .thenSucceed();
    }

    /**
     * Two labs live on what their generator holds, each with two fence posts beside it, and the
     * player is away from one. A post spends 10 FE per tick there too, so both generators end with
     * the same energy.
     */
    public static void aFenceCostsInTheTimeAwayWhatItCostsInALoadedLab(GameTestHelper helper) {
        Lab loaded = basicLab(helper, MASTER);
        Lab away = basicLab(helper, SECOND);
        for (Lab lab : List.of(loaded, away)) {
            for (Direction side : List.of(Direction.EAST, Direction.NORTH)) {
                helper.getLevel()
                        .setBlockAndUpdate(
                                lab.generator().relative(side),
                                BlockInit.LOW_SECURITY_ELECTRIC_FENCE_POST
                                        .get()
                                        .defaultBlockState());
            }
            lab.generatorEntity().getEnergyStorage().setEnergy(GENERATOR_FE);
            lab.stock(0, 1);
        }

        helper.startSequence()
                .thenExecuteAfter(FILL_TICKS, away::hold)
                .thenExecuteAfter(FENCE_TRIP, away::release)
                .thenWaitUntil(() -> assertOwesNothing(helper, loaded, away))
                .thenExecute(() -> {
                    helper.assertTrue(away.record().settlements() > 0, "no settlement");
                    assertWithinOneTick(helper, loaded, away, FENCE_TRIP);
                    int spent = GENERATOR_FE - loaded.generatorEntity().storedFe();
                    helper.assertTrue(
                            spent >= FENCE_TRIP * LAB_WITH_FENCE_FE_PER_TICK,
                            "the loaded lab spent only " + spent + " FE");
                })
                .thenSucceed();
    }

    /** A machine between two generators: only the generator of its own network pays for a fence. */
    public static void eachNetworkPaysItsOwnRememberedLoad(GameTestHelper helper) {
        PowerNetworkGameTests.placeAssembledTestMachine(helper, MASTER);
        GeneratorBlockEntity west = PowerFlowFixtures.placeGenerator(helper, MASTER.west());
        GeneratorBlockEntity east = PowerFlowFixtures.placeGenerator(helper, MASTER.east());

        helper.startSequence()
                .thenExecuteAfter(
                        JOIN_TICKS,
                        () -> {
                            west.getEnergyStorage().setEnergy(GENERATOR_FE);
                            east.getEnergyStorage().setEnergy(GENERATOR_FE);
                            BlockPos pos = west.getBlockPos();
                            manager(helper).addRestLoadForTests(pos, 100, 0, false);
                            manager(helper).setBackForTests(pos, 50);
                            manager(helper).settleForTests(pos, now(helper));
                            assertStored(helper, west, 15_000, "that has the fence");
                            assertStored(helper, east, GENERATOR_FE, "that has none");
                        })
                .thenSucceed();
    }
}
