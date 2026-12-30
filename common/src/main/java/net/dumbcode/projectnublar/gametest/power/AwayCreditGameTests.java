package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.AwayCreditTrip.TRIP;
import static net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.stockProcessor;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;

import java.util.List;
import net.blay09.mods.balm.platform.fluid.FluidTank;
import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorMachine;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.power.AwayLineFixtures.Lab;
import net.dumbcode.projectnublar.incubator.rule.EggSpot;
import net.dumbcode.projectnublar.incubator.rule.IncubatorRules;
import net.dumbcode.projectnublar.item.FossilItem;
import net.dumbcode.projectnublar.machine.AwayCredit;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;

/**
 * No free work: what a player or a hopper puts into a machine or a generator that waits for its
 * line gets nothing for the time before it came ({@link AwayCredit}). The tests run in an
 * environment of {@link AwayReplayTestEnvironment}. Each one starts with a lab that nobody touches,
 * whose time away gives three finished runs ({@link AwayCreditTrip#start}).
 *
 * <p>A Processor run takes 4,800 ticks, a sequence on a Hard Drive 400 and an incubation 36,000.
 */
public final class AwayCreditGameTests {
    // Each test has a region of the far west of its own, after those of AwayLineBehindGameTests
    // and LineRecordGameTests.
    private static final int FIRST_REGION = 47;

    // The regions after the first 28 are those of AwayLabGameTests and AwayLineBehindGameTests.
    private static final int PROCESSOR_BUCKET_TEST = 45;
    private static final int SEQUENCER_BUCKET_TEST = 46;

    /** The Processor of a lab in the arena that has the chip all the time. */
    private static final BlockPos FAST_LAB = new BlockPos(3, GridMemoryFixtures.FLOOR_Y, 11);

    private static final int FOSSILS = 3;
    private static final int NEW_FOSSILS = 61;
    private static final int HOPPER_FOSSILS = 5;

    /** Two runs of a Processor with no chip. */
    private static final int TWO_RUNS = 9_600;

    private static final int LEAVES_IN_A_STACK = 64;

    /** A quarter of an incubation. */
    private static final int QUARTER = 9_000;

    /** The live ticks that a run may have when a test sees that the line owes nothing. */
    private static final int FEW_TICKS = 20;

    private static final int SEQUENCE = 0;
    private static final int SYNTHESIS = 1;

    /** The Sequencer's stores in its save. */
    private static final List<String> STORES =
            List.of("waterLevel", "sugarLevel", "boneMatterLevel", "plantMatterLevel");

    private AwayCreditGameTests() {
        throw new AssertionError("No instances");
    }

    // The Processor.

    private static AwayCreditTrip<ProcessorBlockEntity> processor(GameTestHelper helper, int test) {
        return new AwayCreditTrip<>(
                helper,
                FIRST_REGION + test,
                BlockInit.CREATIVE_GENERATOR.get(),
                BlockInit.PROCESSOR_MACHINE,
                ProcessorBlockEntity.class,
                true);
    }

    /** Leaves three fossils for half an hour, and comes back to the Processor alone. */
    private static GameTestSequence leaveThreeFossils(
            GameTestHelper helper, AwayCreditTrip<ProcessorBlockEntity> trip) {
        return trip.leaveAndWait(
                trip.start(), TRIP, () -> stockProcessor(helper, trip.machine(), FOSSILS));
    }

    private static void addFossils(ProcessorBlockEntity processor, int count) {
        ItemStack stack = processor.getItem(ProcessorBlockEntity.SLOT_INPUT);
        processor.setItem(
                ProcessorBlockEntity.SLOT_INPUT, stack.copyWithCount(stack.getCount() + count));
    }

    private static int fossils(ProcessorBlockEntity processor) {
        return processor.getItem(ProcessorBlockEntity.SLOT_INPUT).getCount();
    }

    /** Returns the finished runs since {@link AwayLineFixtures#stockProcessor}. */
    private static int finishedRuns(ProcessorBlockEntity processor) {
        return 10 - processor.getItem(ProcessorBlockEntity.SLOT_TEST_TUBE).getCount();
    }

    private static void assertProcessor(
            GameTestHelper helper, ProcessorBlockEntity processor, int runs, int fossils) {
        helper.assertValueEqual(finishedRuns(processor), runs, "finished runs");
        helper.assertValueEqual(fossils(processor), fossils, "fossils in the slot");
        helper.assertValueEqual(
                ProcessorFixtures.progress(processor), 0, "ticks of the run after them");
    }

    /** The base case: with nothing new, the replay itself starts the second and the third run. */
    public static void aSecondRunStartsInsideAReplay(GameTestHelper helper) {
        var trip = processor(helper, 0);
        trip.clearAndSucceed(
                trip.settleAtOnce(leaveThreeFossils(helper, trip))
                        .thenExecute(() -> assertProcessor(helper, trip.machine(), FOSSILS, 0)));
    }

    /** A player fills the slot up before he goes to the generator. */
    public static void sixtyOneNewFossilsGetNoWorkOfThePast(GameTestHelper helper) {
        var trip = processor(helper, 1);
        trip.clearAndSucceed(
                trip.settleAtOnce(
                                leaveThreeFossils(helper, trip)
                                        .thenExecute(() -> addFossils(trip.machine(), NEW_FOSSILS)))
                        .thenExecute(() ->
                                assertProcessor(helper, trip.machine(), FOSSILS, NEW_FOSSILS)));
    }

    /**
     * A chunk that ticks holds a hopper, and that of the Processor beside it loads and does not
     * tick yet: the hopper fills the Processor before its first tick.
     */
    public static void aHopperThatFillsBeforeTheFirstTickGivesNoCredit(GameTestHelper helper) {
        var trip = processor(helper, 2);
        BlockEntity[] before = new BlockEntity[1];
        var left =
                trip.leave(
                                trip.start(),
                                TRIP,
                                () -> {
                                    stockProcessor(helper, trip.machine(), FOSSILS);
                                    placeHopper(helper, trip);
                                })
                        .thenExecute(() -> before[0] = trip.machine())
                        .thenWaitUntil(chunkWait(helper, () -> trip.unload(before[0])))
                        .thenWaitUntil(chunkWait(helper, () -> trip.loadFromTheEast(3)))
                        .thenExecute(() -> fillHopper(helper, trip))
                        .thenWaitUntil(chunkWait(helper, () -> trip.loadFromTheEast(2)));
        checkHopper(helper, trip, left);
    }

    /** The chunk of the Processor stays loaded and stops ticking. Then the hopper fills it. */
    public static void aHopperThatFillsAChunkThatStoppedTickingGivesNoCredit(
            GameTestHelper helper) {
        var trip = processor(helper, 3);
        BlockEntity[] before = new BlockEntity[1];
        var left =
                trip.leave(
                                trip.start(),
                                TRIP,
                                () -> {
                                    stockProcessor(helper, trip.machine(), FOSSILS);
                                    placeHopper(helper, trip);
                                    before[0] = trip.machine();
                                })
                        .thenWaitUntil(chunkWait(helper, () -> trip.loadFromTheEast(2)));
        checkHopper(
                helper,
                trip,
                trip.waitForFarEnd(left)
                        .thenExecute(() -> {
                            helper.assertTrue(
                                    trip.machine() == before[0], "the Processor left the memory");
                            fillHopper(helper, trip);
                        }));
    }

    private static void placeHopper(
            GameTestHelper helper, AwayCreditTrip<ProcessorBlockEntity> trip) {
        helper.getLevel()
                .setBlockAndUpdate(
                        trip.besideMachine(),
                        Blocks.HOPPER
                                .defaultBlockState()
                                .setValue(HopperBlock.FACING, Direction.WEST));
    }

    private static HopperBlockEntity hopper(
            GameTestHelper helper, AwayCreditTrip<ProcessorBlockEntity> trip) {
        return GridMemoryFixtures.blockEntityAt(
                helper, trip.besideMachine(), HopperBlockEntity.class);
    }

    private static void fillHopper(
            GameTestHelper helper, AwayCreditTrip<ProcessorBlockEntity> trip) {
        hopper(helper, trip)
                .setItem(0, FossilItem.pristineRexSkull().copyWithCount(HOPPER_FOSSILS));
    }

    /** Waits until the hopper is empty, and then for the replay: only the old fossils count. */
    private static void checkHopper(
            GameTestHelper helper,
            AwayCreditTrip<ProcessorBlockEntity> trip,
            GameTestSequence sequence) {
        var filled =
                sequence.thenWaitUntil(
                                () -> {
                                    helper.assertTrue(
                                            hopper(helper, trip).isEmpty(),
                                            "the hopper is not empty yet");
                                    helper.assertValueEqual(
                                            fossils(trip.machine()),
                                            FOSSILS + HOPPER_FOSSILS,
                                            "fossils before the replay");
                                })
                        .thenWaitUntil(chunkWait(helper, trip::loadMachine));
        trip.clearAndSucceed(
                trip.settleAtOnce(filled)
                        .thenExecute(() ->
                                assertProcessor(helper, trip.machine(), FOSSILS, HOPPER_FOSSILS)));
    }

    /** The clock of the Processor is older than the last feed. The raise keeps its credit. */
    public static void anOldClockThatIsRaisedKeepsTheCredit(GameTestHelper helper) {
        var trip = processor(helper, 4);
        trip.clearAndSucceed(
                trip.settleAtOnce(
                                leaveThreeFossils(helper, trip)
                                        .thenExecute(() -> {
                                            ProcessorBlockEntity processor = trip.machine();
                                            processor.setAwayClockForTests(
                                                    processor.awayClock() - TRIP);
                                            addFossils(processor, NEW_FOSSILS);
                                        }))
                        .thenExecute(() ->
                                assertProcessor(helper, trip.machine(), FOSSILS, NEW_FOSSILS)));
    }

    /**
     * Nine minutes of work are owed for ten fossils, and a diamond chip goes in. A lab that had the
     * chip all the time finishes eight runs, and this one two.
     */
    public static void aNewChipDoesNotSpeedUpThePast(GameTestHelper helper) {
        var trip = processor(helper, 5);
        Lab fast = AwayLineFixtures.compact(helper, FAST_LAB, BlockInit.CREATIVE_GENERATOR.get());
        var withChip =
                trip.start()
                        .thenExecute(() -> {
                            fast.stock(0, 10);
                            putDiamondChip(fast.processor());
                            fast.setBack(TWO_RUNS);
                        })
                        .thenWaitUntil(() ->
                                helper.assertTrue(fast.owesNothing(), "the fast lab owes time"))
                        .thenExecute(() ->
                                helper.assertValueEqual(
                                        fast.finishedRuns(), 8, "finished runs with the chip"));
        var left =
                trip.leaveAndWait(
                                withChip,
                                TWO_RUNS,
                                () -> stockProcessor(helper, trip.machine(), 10))
                        .thenExecute(() -> putDiamondChip(trip.machine()));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            assertProcessor(helper, trip.machine(), 2, 8);
                            fast.clear();
                        }));
    }

    private static void putDiamondChip(ProcessorBlockEntity processor) {
        processor.setItem(
                ProcessorBlockEntity.SLOT_CHIP_UPGRADE,
                new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
    }

    /** The tank has water for one run, and a pipe fills it in the wait. */
    public static void newWaterGetsNoRunOfThePast(GameTestHelper helper) {
        var trip = processor(helper, 6);
        int waterForOneRun = NublarConfig.processorWaterPerRunMb();
        int newWater = 4 * waterForOneRun;
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> {
                                    stockProcessor(helper, trip.machine(), FOSSILS);
                                    trip.machine().getFluidTank().setAmount(0, waterForOneRun);
                                })
                        .thenExecute(() ->
                                helper.assertValueEqual(
                                        trip.machine()
                                                .getFluidTank()
                                                .fill(0, Fluids.WATER, newWater, false),
                                        newWater,
                                        "mB of water that went in"));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            assertProcessor(helper, trip.machine(), 1, 2);
                            helper.assertValueEqual(
                                    trip.machine().waterMb(), newWater, "mB of water left");
                            helper.assertTrue(
                                    trip.machine().getFluidTank().getFluid(0) == Fluids.WATER,
                                    "the tank holds no water");
                        }));
    }

    /**
     * The tank lacks the water of three runs, too little for the bucket in the slot, and a pipe
     * fills it in the wait. Three runs of the past make room for a bucket, but not beside the new
     * water: the bucket stays full, and no water is above the tank's limit.
     */
    public static void aBucketTakenInThePastLeavesRoomForNewWater(GameTestHelper helper) {
        var trip = processor(helper, PROCESSOR_BUCKET_TEST);
        int newWater = FOSSILS * NublarConfig.processorWaterPerRunMb();
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> {
                                    ProcessorBlockEntity processor = trip.machine();
                                    stockProcessor(helper, processor, FOSSILS);
                                    processor.setItem(
                                            ProcessorBlockEntity.SLOT_WATER,
                                            new ItemStack(Items.WATER_BUCKET));
                                    FluidTank tank = processor.getFluidTank();
                                    tank.setAmount(0, tank.getCapacity(0) - newWater);
                                })
                        .thenExecute(() -> fillWithPipe(helper, trip.machine(), newWater));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            ProcessorBlockEntity processor = trip.machine();
                            assertProcessor(helper, processor, FOSSILS, 0);
                            helper.assertValueEqual(
                                    processor.waterMb(),
                                    processor.getFluidTank().getCapacity(0) - newWater,
                                    "mB of water left");
                            helper.assertTrue(
                                    processor
                                            .getItem(ProcessorBlockEntity.SLOT_WATER)
                                            .is(Items.WATER_BUCKET),
                                    "the bucket was taken in");
                        }));
    }

    private static void fillWithPipe(
            GameTestHelper helper, MachineBlockEntity machine, int waterMb) {
        helper.assertValueEqual(
                machine.getFluidTank().fill(0, Fluids.WATER, waterMb, false),
                waterMb,
                "mB of water that went in");
    }

    /** Every output slot was full all the time. The player empties them. */
    public static void emptiedOutputsGiveNoRoomForThePast(GameTestHelper helper) {
        var trip = processor(helper, 7);
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> {
                                    stockProcessor(helper, trip.machine(), FOSSILS);
                                    fillOutputs(trip.machine(), 0);
                                })
                        .thenExecute(() -> {
                            for (int i = 0; i < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; i++) {
                                takeOutput(trip.machine(), i);
                            }
                        });
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            assertProcessor(helper, trip.machine(), 0, FOSSILS);
                            for (int i = 0; i < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; i++) {
                                helper.assertTrue(
                                        output(trip.machine(), i).isEmpty(),
                                        "output slot " + i + " is not empty");
                            }
                        }));
    }

    /** The one output stack that fits the tube has room for two, and the player takes it. */
    public static void anOutputStackThatWasTakenKeepsItsRoomForThePast(GameTestHelper helper) {
        var trip = processor(helper, 8);
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> {
                                    stockProcessor(helper, trip.machine(), FOSSILS);
                                    fillOutputs(trip.machine(), 1);
                                    ItemStack tubes = trip.twinTube();
                                    tubes.setCount(tubes.getMaxStackSize() - 2);
                                    trip.machine()
                                            .setItem(ProcessorBlockEntity.OUTPUT_SLOT_START, tubes);
                                })
                        .thenExecute(() -> takeOutput(trip.machine(), 0));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            helper.assertValueEqual(
                                    finishedRuns(trip.machine()), 2, "finished runs");
                            helper.assertValueEqual(fossils(trip.machine()), 1, "fossils left");
                            helper.assertValueEqual(
                                    output(trip.machine(), 0).getCount(), 2, "tubes in the slot");
                        }));
    }

    /** Fills the output slots with stone, from the slot with this number on. */
    static void fillOutputs(ProcessorBlockEntity processor, int from) {
        for (int i = from; i < ProcessorBlockEntity.OUTPUT_SLOT_COUNT; i++) {
            processor.setItem(
                    ProcessorBlockEntity.OUTPUT_SLOT_START + i, new ItemStack(Items.STONE, 64));
        }
    }

    private static ItemStack output(ProcessorBlockEntity processor, int index) {
        return processor.getItem(ProcessorBlockEntity.OUTPUT_SLOT_START + index);
    }

    private static void takeOutput(ProcessorBlockEntity processor, int index) {
        processor.removeItem(ProcessorBlockEntity.OUTPUT_SLOT_START + index, 64);
    }

    /** The player takes two of three fossils out: the last one has its run, and nothing is lost. */
    public static void whatWasInTheMachineKeepsItsCredit(GameTestHelper helper) {
        var trip = processor(helper, 9);
        int[] inHand = new int[1];
        var left =
                leaveThreeFossils(helper, trip)
                        .thenExecute(() ->
                                inHand[0] =
                                        trip.machine()
                                                .removeItem(ProcessorBlockEntity.SLOT_INPUT, 2)
                                                .getCount());
        trip.clearAndSucceed(
                trip.settleInSlices(left)
                        .thenExecuteFor(
                                FEW_TICKS,
                                () -> {
                                    assertProcessor(helper, trip.machine(), 1, 0);
                                    helper.assertValueEqual(
                                            inHand[0] + finishedRuns(trip.machine()),
                                            FOSSILS,
                                            "fossils in the hand and in finished runs");
                                    helper.assertValueEqual(
                                            output(trip.machine(), 0).getCount(), 1, "samples");
                                }));
    }

    /** The Processor leaves the memory with the new fossils and comes back, all in one wait. */
    public static void aSecondLoadBeforeTheSettlementKeepsTheCredit(GameTestHelper helper) {
        var trip = processor(helper, 10);
        var left =
                leaveThreeFossils(helper, trip)
                        .thenExecute(() -> addFossils(trip.machine(), NEW_FOSSILS));
        trip.clearAndSucceed(
                trip.settleAtOnce(trip.reloadMachine(left))
                        .thenExecute(() ->
                                assertProcessor(helper, trip.machine(), FOSSILS, NEW_FOSSILS)));
    }

    /**
     * A chunk load brings the Processor, and before its line has a verdict a hopper fills it and
     * the game saves it. All of it happens in one tick here, as in a world whose time is frozen.
     */
    public static void aHopperBeforeTheFirstVerdictAndASaveKeepTheBaseline(GameTestHelper helper) {
        var trip = processor(helper, 11);
        var left =
                trip.leave(
                        trip.start(), TRIP, () -> stockProcessor(helper, trip.machine(), FOSSILS));
        var saved =
                left.thenExecute(() -> {
                    trip.saveAndLoadMachine();
                    assertCreditInSave(helper, trip.machine(), false);
                    addFossils(trip.machine(), NEW_FOSSILS);
                    assertCreditInSave(helper, trip.machine(), true);
                    trip.saveAndLoadMachine();
                });
        trip.clearAndSucceed(
                trip.settleAtOnce(saved)
                        .thenExecute(() ->
                                assertProcessor(helper, trip.machine(), FOSSILS, NEW_FOSSILS)));
    }

    /** A machine with an old clock that nobody touched since its load saves no credit. */
    public static void anUntouchedLoadSavesNoCredit(GameTestHelper helper) {
        var level = helper.getLevel();
        ProcessorBlockEntity processor = ProcessorFixtures.place(helper, FAST_LAB);
        stockProcessor(helper, processor, FOSSILS);
        processor.setAwayClockForTests(level.getGameTime() - TRIP);
        AwayLineFixtures.saveAndLoad(level, processor.getBlockPos());

        ProcessorBlockEntity loaded = helper.getBlockEntity(FAST_LAB, ProcessorBlockEntity.class);
        helper.assertTrue(loaded != processor, "it is the old Processor");
        assertCreditInSave(helper, loaded, false);
        addFossils(loaded, 1);
        assertCreditInSave(helper, loaded, true);
        helper.succeed();
    }

    private static CompoundTag added(GameTestHelper helper, MachineBlockEntity machine) {
        return machine.saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompoundOrEmpty("projectnublar");
    }

    private static void assertCreditInSave(
            GameTestHelper helper, MachineBlockEntity machine, boolean expected) {
        helper.assertValueEqual(
                added(helper, machine).contains(AwayCredit.SAVE_KEY),
                expected,
                "a credit in the save");
    }

    /** The budget replays the half hour in many slices, and each one keeps to the old fossils. */
    public static void theCreditHoldsOverSlices(GameTestHelper helper) {
        var trip = processor(helper, 12);
        var left =
                leaveThreeFossils(helper, trip)
                        .thenExecute(() -> addFossils(trip.machine(), NEW_FOSSILS));
        trip.clearAndSucceed(
                trip.settleInSlices(left)
                        .thenExecute(() -> {
                            int slices = trip.machine().settlements();
                            helper.assertTrue(slices >= 8, "only " + slices + " slices");
                            assertFourthRunIsNew(helper, trip.machine(), NEW_FOSSILS);
                        }));
    }

    private static void assertFourthRunIsNew(
            GameTestHelper helper, ProcessorBlockEntity processor, int fossils) {
        helper.assertValueEqual(finishedRuns(processor), FOSSILS, "finished runs");
        helper.assertValueEqual(fossils(processor), fossils, "fossils in the slot");
        int progress = ProcessorFixtures.progress(processor);
        helper.assertTrue(
                progress < FEW_TICKS, "the fourth run has " + progress + " ticks already");
    }

    /** After the first slice comes a save, the player takes ten fossils out, and a chip goes in. */
    public static void theSecondSliceGivesNoWorkToWhatCameBack(GameTestHelper helper) {
        var trip = processor(helper, 13);
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> stockProcessor(helper, trip.machine(), FOSSILS))
                        .thenExecute(() -> addFossils(trip.machine(), NEW_FOSSILS));
        var between =
                trip.loadFarEnd(left)
                        .thenWaitUntil(() ->
                                helper.assertTrue(trip.isBetweenSlices(), "no first slice yet"))
                        .thenExecute(() -> {
                            trip.saveAndLoadMachine();
                            trip.machine().removeItem(ProcessorBlockEntity.SLOT_INPUT, 10);
                            putDiamondChip(trip.machine());
                        });
        trip.clearAndSucceed(
                trip.settleInSlices(between)
                        .thenExecute(() ->
                                assertFourthRunIsNew(helper, trip.machine(), NEW_FOSSILS - 10)));
    }

    /** The run that started after the settlement goes on when a slot changes. */
    public static void aSlotChangeAfterTheCommitKeepsTheLiveRun(GameTestHelper helper) {
        var trip = processor(helper, 14);
        var left =
                leaveThreeFossils(helper, trip)
                        .thenExecute(() -> addFossils(trip.machine(), NEW_FOSSILS));
        trip.clearAndSucceed(
                trip.settleInSlices(left)
                        .thenWaitUntil(() ->
                                helper.assertValueEqual(
                                        ProcessorFixtures.progress(trip.machine()),
                                        100,
                                        "ticks of the live run"))
                        .thenExecute(() -> {
                            ProcessorBlockEntity processor = trip.machine();
                            int share = processor.tasks().getFirst().perMille();
                            putDiamondChip(processor);
                            helper.assertValueEqual(
                                    processor.tasks().getFirst().perMille(),
                                    share,
                                    "the share of the live run in thousandths");
                        }));
    }

    /** The tester command ends the run of now, so the Processor gives up the time away. */
    public static void theTesterCommandGivesUpTheOwedTime(GameTestHelper helper) {
        var trip = processor(helper, 15);
        var left =
                leaveThreeFossils(helper, trip)
                        .thenExecute(() -> {
                            helper.assertValueEqual(
                                    trip.machine().finishRunsNow(), 1, "runs at their last tick");
                            helper.assertValueEqual(
                                    trip.machine().awayClock(),
                                    helper.getLevel().getGameTime(),
                                    "the clock after the command");
                        });
        trip.clearAndSucceed(
                trip.settleInSlices(left)
                        .thenExecuteAfter(
                                1,
                                () -> {
                                    helper.assertValueEqual(
                                            finishedRuns(trip.machine()), 1, "finished runs");
                                    helper.assertValueEqual(
                                            fossils(trip.machine()), 2, "fossils left");
                                }));
    }

    // The generator.

    /** The generator waits for a far machine, and gets its first coal. */
    public static void newCoalBurnsNothingForThePast(GameTestHelper helper) {
        var trip =
                new AwayCreditTrip<>(
                        helper,
                        FIRST_REGION + 16,
                        BlockInit.BASIC_GENERATOR.get(),
                        BlockInit.PROCESSOR_MACHINE,
                        ProcessorBlockEntity.class,
                        false);
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> stockProcessor(helper, trip.machine(), FOSSILS))
                        .thenExecute(
                                () -> trip.generator().setItem(0, new ItemStack(Items.COAL, 10)));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            helper.assertValueEqual(
                                    trip.generator().countItem(Items.COAL), 10, "coal");
                            helper.assertValueEqual(
                                    trip.generator().burnTicksLeft(), 0, "ticks of a lit coal");
                            helper.assertValueEqual(
                                    finishedRuns(trip.machine()), 0, "finished runs");
                        }));
    }

    // The Incubator.

    private static AwayCreditTrip<IncubatorBlockEntity> incubator(GameTestHelper helper, int test) {
        return new AwayCreditTrip<>(
                helper,
                FIRST_REGION + test,
                BlockInit.CREATIVE_GENERATOR.get(),
                BlockInit.INCUBATOR,
                IncubatorBlockEntity.class,
                true);
    }

    /** Fills the gauge, and leaves the bed alone for a quarter of an incubation. */
    private static GameTestSequence leaveBed(
            AwayCreditTrip<IncubatorBlockEntity> trip, GameTestHelper helper, Runnable stock) {
        var filled =
                trip.start()
                        .thenExecute(() -> putLeaves(trip.machine(), LEAVES_IN_A_STACK))
                        .thenWaitUntil(
                                () -> assertPlantMatter(helper, trip.machine(), LEAVES_IN_A_STACK))
                        // The gauge holds more than one stack.
                        .thenExecute(() ->
                                putLeaves(
                                        trip.machine(),
                                        trip.machine().plantCapacity() - LEAVES_IN_A_STACK))
                        .thenWaitUntil(() ->
                                assertPlantMatter(
                                        helper, trip.machine(), trip.machine().plantCapacity()));
        return trip.leaveAndWait(filled, QUARTER, stock);
    }

    private static void putLeaves(IncubatorBlockEntity incubator, int count) {
        incubator.setItem(
                IncubatorMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, count));
    }

    private static void assertPlantMatter(
            GameTestHelper helper, IncubatorBlockEntity incubator, int units) {
        helper.assertValueEqual(
                incubator.plantMatter(), units, "units of plant matter in the gauge");
    }

    private static void putOldEgg(GameTestHelper helper, IncubatorBlockEntity incubator) {
        IncubatorFixtures.putEgg(
                helper,
                incubator,
                IncubatorFixtures.rexEgg(),
                IncubatorFixtures.MID_PX,
                IncubatorFixtures.MID_PY);
    }

    /** What a test compares of the egg of a place. */
    private record Egg(double share, int stall, EggSpot spot) {
        static Egg at(GameTestHelper helper, IncubatorBlockEntity incubator, int place) {
            return new Egg(
                    IncubatorFixtures.share(helper, incubator.getItem(place)),
                    IncubatorFixtures.count(helper, incubator, place, "stall"),
                    incubator.eggSpot(place));
        }
    }

    /** The player lays nine eggs on the bed, one of them with its own share of an incubation. */
    public static void nineNewEggsGetNoIncubationOfThePast(GameTestHelper helper) {
        var trip = incubator(helper, 17);
        Egg[] before = new Egg[IncubatorRules.EGG_PLACES];
        var left =
                leaveBed(trip, helper, () -> {})
                        .thenExecute(() -> {
                            IncubatorBlockEntity incubator = trip.machine();
                            putOldEgg(helper, incubator);
                            for (int place = 1; place < before.length; place++) {
                                incubator.setItem(
                                        place, IncubatorFixtures.rexEgg(helper, place / 10.0));
                            }
                            for (int place = 0; place < before.length; place++) {
                                before[place] = Egg.at(helper, incubator, place);
                            }
                            helper.assertTrue(before[0].spot() != null, "the first egg has a spot");
                        });
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            for (int place = 0; place < before.length; place++) {
                                helper.assertValueEqual(
                                        Egg.at(helper, trip.machine(), place),
                                        before[place],
                                        "the egg at place " + place);
                            }
                            assertPlantMatter(
                                    helper, trip.machine(), trip.machine().plantCapacity());
                        }));
    }

    /** Lays a new egg beside one that was there, and keeps what it came with. */
    private static void putNewEgg(
            GameTestHelper helper, IncubatorBlockEntity incubator, Egg[] before) {
        ItemStack egg = IncubatorFixtures.rexEgg(helper, 0.5);
        helper.assertValueEqual(
                IncubatorFixtures.putEgg(
                        helper,
                        incubator,
                        egg,
                        IncubatorFixtures.RIGHT_PX,
                        IncubatorFixtures.MID_PY),
                1,
                "the place of the new egg");
        before[0] = Egg.at(helper, incubator, 1);
    }

    private static void assertOldAndNewEgg(
            GameTestHelper helper, IncubatorBlockEntity incubator, Egg expected) {
        helper.assertValueEqual(
                Egg.at(helper, incubator, 0).share(), 0.25, "the share of the egg that was there");
        helper.assertValueEqual(Egg.at(helper, incubator, 1), expected, "the new egg");
    }

    /** The Incubator leaves the memory with the new egg before the line replays the time. */
    public static void aNewEggKeepsItsMarkThroughAnUnload(GameTestHelper helper) {
        var trip = incubator(helper, 18);
        Egg[] before = new Egg[1];
        var left =
                leaveBed(trip, helper, () -> putOldEgg(helper, trip.machine()))
                        .thenExecute(() -> putNewEgg(helper, trip.machine(), before));
        trip.clearAndSucceed(
                trip.settleAtOnce(trip.reloadMachine(left))
                        .thenExecute(() -> assertOldAndNewEgg(helper, trip.machine(), before[0])));
    }

    /** After the first slice the Incubator goes through its save. */
    public static void aNewEggKeepsItsMarkThroughASaveBetweenTwoSlices(GameTestHelper helper) {
        var trip = incubator(helper, 19);
        Egg[] before = new Egg[1];
        var left =
                leaveBed(trip, helper, () -> putOldEgg(helper, trip.machine()))
                        .thenExecute(() -> putNewEgg(helper, trip.machine(), before));
        trip.clearAndSucceed(
                trip.settleTwice(left, QUARTER)
                        .thenExecute(() -> assertOldAndNewEgg(helper, trip.machine(), before[0])));
    }

    /** A better bulb goes in: the egg has the quarter of an incubation with no bulb. */
    public static void aNewBulbDoesNotSpeedUpThePast(GameTestHelper helper) {
        var trip = incubator(helper, 20);
        var left =
                leaveBed(trip, helper, () -> putOldEgg(helper, trip.machine()))
                        .thenExecute(() ->
                                trip.machine()
                                        .setItem(
                                                IncubatorMachine.SLOT_BULB,
                                                new ItemStack(ItemInit.HOT_BULB.get())));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            helper.assertTrue(trip.machine().lampTier() > 0, "the bulb is gone");
                            helper.assertValueEqual(
                                    IncubatorFixtures.share(helper, trip.machine().getItem(0)),
                                    0.25,
                                    "the share of the egg");
                        }));
    }

    // The Sequencer.

    private static AwayCreditTrip<SequencerBlockEntity> sequencer(GameTestHelper helper, int test) {
        return new AwayCreditTrip<>(
                helper,
                FIRST_REGION + test,
                BlockInit.CREATIVE_GENERATOR.get(),
                BlockInit.SEQUENCER,
                SequencerBlockEntity.class,
                true);
    }

    /** Leaves a Sequencer that can start a synthesis; the player starts it in the wait. */
    private static GameTestSequence beginInTheWait(
            GameTestHelper helper,
            AwayCreditTrip<SequencerBlockEntity> trip,
            int ticks,
            Runnable stock) {
        var ready =
                trip.start()
                        .thenExecute(() -> SequencerMachine.rigSynthesis(trip.machine()))
                        .thenWaitUntil(() ->
                                helper.assertTrue(
                                        trip.machine().canSynth(), "it cannot start yet"));
        return trip.leaveAndWait(ready, ticks, stock)
                .thenExecute(() ->
                        helper.assertTrue(
                                trip.machine().beginSynthesis(null), "Begin did not start"));
    }

    private static String stores(GameTestHelper helper, SequencerBlockEntity sequencer) {
        CompoundTag save = sequencer.saveWithoutMetadata(helper.getLevel().registryAccess());
        return STORES.stream().map(key -> key + " " + save.getIntOr(key, -1)).toList().toString();
    }

    private static int progress(SequencerBlockEntity sequencer, int task) {
        return sequencer.tasks().get(task).progressTicks();
    }

    private static void assertNewSynthesis(
            GameTestHelper helper, SequencerBlockEntity sequencer, String stores) {
        helper.assertTrue(sequencer.isSynthesizing(), "the synthesis is off");
        helper.assertValueEqual(progress(sequencer, SYNTHESIS), 0, "ticks of the synthesis");
        helper.assertValueEqual(stores(helper, sequencer), stores, "the four stores");
    }

    /** The player presses Begin in the wait. */
    public static void aSynthesisThatStartsInTheWaitGetsNoTicksOfThePast(GameTestHelper helper) {
        var trip = sequencer(helper, 21);
        String[] before = new String[1];
        var left =
                beginInTheWait(helper, trip, TRIP, () -> {})
                        .thenExecute(() -> before[0] = stores(helper, trip.machine()));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> assertNewSynthesis(helper, trip.machine(), before[0])));
    }

    /** The Sequencer leaves the memory after Begin, before the line replays the time. */
    public static void aNewSynthesisKeepsItsMarkThroughAnUnload(GameTestHelper helper) {
        var trip = sequencer(helper, 22);
        String[] before = new String[1];
        var left =
                beginInTheWait(helper, trip, TRIP, () -> {})
                        .thenExecute(() -> before[0] = stores(helper, trip.machine()));
        trip.clearAndSucceed(
                trip.settleAtOnce(trip.reloadMachine(left))
                        .thenExecute(() -> assertNewSynthesis(helper, trip.machine(), before[0])));
    }

    /** After the first slice the Sequencer goes through its save. */
    public static void aNewSynthesisKeepsItsMarkThroughASaveBetweenTwoSlices(
            GameTestHelper helper) {
        var trip = sequencer(helper, 23);
        String[] before = new String[1];
        var left =
                beginInTheWait(helper, trip, TRIP, () -> {})
                        .thenExecute(() -> before[0] = stores(helper, trip.machine()));
        trip.clearAndSucceed(
                trip.settleTwice(left, TRIP)
                        .thenExecute(() -> assertNewSynthesis(helper, trip.machine(), before[0])));
    }

    /**
     * A sequence ran when the player left, and he starts a synthesis in the wait. Only the sequence
     * gets its time, and the Sequencer draws the energy of the sequence alone.
     */
    public static void aSequenceAndASynthesisKeepTheirOwnCredit(GameTestHelper helper) {
        var trip = sequencer(helper, 24);
        int ticks = 200;
        String[] before = new String[1];
        var left =
                beginInTheWait(
                                helper,
                                trip,
                                ticks,
                                () ->
                                        trip.machine()
                                                .setItem(
                                                        SequencerMachine.SLOT_DNA_INPUT,
                                                        SequencerMachine.rigOtherSample()))
                        .thenExecute(() -> before[0] = stores(helper, trip.machine()));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            assertNewSynthesis(helper, trip.machine(), before[0]);
                            helper.assertValueEqual(
                                    progress(trip.machine(), SEQUENCE),
                                    ticks,
                                    "ticks of the sequence");
                            helper.assertValueEqual(
                                    trip.machine().ratedDrawFePerTick(),
                                    NublarConfig.sequencerSequenceDrawFePerTick(),
                                    "FE of a replayed tick");
                        }));
    }

    /**
     * A synthesis runs, and the tank has 750 of its 1,000 mB: no room for the bucket in the slot. A
     * pipe fills the tank in the wait. The synthesis of the past takes 500 mB, and then the bucket
     * goes in. With the new water the tank is full, and not above its limit.
     */
    public static void aBucketAfterASynthesisOfThePastLeavesRoomForNewWater(GameTestHelper helper) {
        var trip = sequencer(helper, SEQUENCER_BUCKET_TEST);
        int newWater = 250;
        var running =
                trip.start()
                        .thenExecute(() -> SequencerMachine.rigSynthesis(trip.machine()))
                        .thenWaitUntil(() ->
                                helper.assertTrue(trip.machine().canSynth(), "it cannot start yet"))
                        .thenExecute(() ->
                                helper.assertTrue(
                                        trip.machine().beginSynthesis(null), "Begin did not start"))
                        .thenWaitUntil(() ->
                                helper.assertTrue(
                                        progress(trip.machine(), SYNTHESIS) > 0,
                                        "the synthesis does not run yet"));
        var left =
                trip.leaveAndWait(
                                running,
                                TRIP,
                                () -> {
                                    FluidTank tank = trip.machine().getFluidTank();
                                    tank.setAmount(0, tank.getCapacity(0) - newWater);
                                    trip.machine()
                                            .setItem(
                                                    SequencerMachine.SLOT_WATER,
                                                    new ItemStack(Items.WATER_BUCKET));
                                })
                        .thenExecute(() -> fillWithPipe(helper, trip.machine(), newWater));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            SequencerBlockEntity sequencer = trip.machine();
                            FluidTank tank = sequencer.getFluidTank();
                            helper.assertFalse(
                                    sequencer.isSynthesizing(), "the synthesis did not end");
                            helper.assertTrue(
                                    sequencer.getItem(SequencerMachine.SLOT_WATER).is(Items.BUCKET),
                                    "the bucket did not go in");
                            helper.assertValueEqual(
                                    tank.getAmount(0), tank.getCapacity(0), "mB of water left");
                        }));
    }

    /** A sequence waits at its end for room in the slot of the empty tubes. He makes room. */
    public static void aHeldSequenceStaysHeldWhenItsOutputWasEmptied(GameTestHelper helper) {
        var trip = sequencer(helper, 25);
        var held =
                trip.start()
                        .thenExecute(() -> {
                            SequencerBlockEntity sequencer = trip.machine();
                            sequencer.setItem(
                                    SequencerMachine.SLOT_STORAGE,
                                    new ItemStack(ItemInit.HARD_DRIVE.get()));
                            sequencer.setItem(
                                    SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                                    new ItemStack(Items.STONE, 64));
                            sequencer.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigSample());
                        })
                        .thenWaitUntil(() -> {
                            trip.machine().finishRunsNow();
                            helper.assertTrue(
                                    (trip.machine().issueMask()
                                                    & 1 << MachineIssue.OUTPUT_FULL.bit())
                                            != 0,
                                    "the sequence is not held yet");
                        });
        var left =
                trip.leaveAndWait(held, TRIP, () -> {})
                        .thenExecute(() ->
                                trip.machine()
                                        .removeItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, 64));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            SequencerBlockEntity sequencer = trip.machine();
                            helper.assertTrue(
                                    sequencer
                                            .saveWithoutMetadata(helper.getLevel().registryAccess())
                                            .getBooleanOr("sequence_held", false),
                                    "the sequence is not held any more");
                            helper.assertValueEqual(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).getCount(),
                                    1,
                                    "samples");
                            helper.assertTrue(
                                    sequencer
                                            .getItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT)
                                            .isEmpty(),
                                    "an empty tube of the past");
                        }));
    }

    /** The player swaps the drive of a run for another one. That one gets nothing. */
    public static void aSwappedDriveHasNoCredit(GameTestHelper helper) {
        var trip = sequencer(helper, 26);
        ItemStack newDrive = new ItemStack(ItemInit.SSD.get());
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> {
                                    trip.machine()
                                            .setItem(
                                                    SequencerMachine.SLOT_STORAGE,
                                                    new ItemStack(ItemInit.HARD_DRIVE.get()));
                                    trip.machine()
                                            .setItem(
                                                    SequencerMachine.SLOT_DNA_INPUT,
                                                    SequencerMachine.rigSample());
                                })
                        .thenExecute(() ->
                                trip.machine()
                                        .setItem(SequencerMachine.SLOT_STORAGE, newDrive.copy()));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            SequencerBlockEntity sequencer = trip.machine();
                            helper.assertValueEqual(
                                    progress(sequencer, SEQUENCE), 0, "ticks of the sequence");
                            helper.assertTrue(
                                    ItemStack.matches(
                                            sequencer.getItem(SequencerMachine.SLOT_STORAGE),
                                            newDrive),
                                    "the new drive changed");
                            helper.assertValueEqual(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).getCount(),
                                    1,
                                    "samples");
                        }));
    }

    // The Egg Printer.

    /** An egg lay in the output all the time, and the player takes it. */
    public static void aPrinterWhoseEggWasTakenPrintsNothingOfThePast(GameTestHelper helper) {
        var trip =
                new AwayCreditTrip<>(
                        helper,
                        FIRST_REGION + 27,
                        BlockInit.CREATIVE_GENERATOR.get(),
                        BlockInit.EGG_PRINTER,
                        EggPrinterBlockEntity.class,
                        true);
        ItemStack syringes =
                EggPrinterMachine.embryoSyringe(EntityInit.TYRANNOSAURUS_REX.get())
                        .copyWithCount(3);
        var left =
                trip.leaveAndWait(
                                trip.start(),
                                TRIP,
                                () -> {
                                    EggPrinterBlockEntity printer = trip.machine();
                                    printer.setItem(EggPrinterMachine.SLOT_SYRINGE, syringes);
                                    printer.setItem(
                                            EggPrinterMachine.SLOT_BONE_MEAL,
                                            new ItemStack(Items.BONE_MEAL, 64));
                                    printer.setItem(
                                            EggPrinterMachine.SLOT_EGG_OUTPUT,
                                            IncubatorFixtures.rexEgg());
                                })
                        .thenExecute(() ->
                                trip.machine().removeItem(EggPrinterMachine.SLOT_EGG_OUTPUT, 1));
        trip.clearAndSucceed(
                trip.settleAtOnce(left)
                        .thenExecute(() -> {
                            EggPrinterBlockEntity printer = trip.machine();
                            helper.assertTrue(
                                    printer.getItem(EggPrinterMachine.SLOT_EGG_OUTPUT).isEmpty(),
                                    "an egg of the past");
                            helper.assertValueEqual(
                                    printer.getItem(EggPrinterMachine.SLOT_SYRINGE).getCount(),
                                    3,
                                    "syringes");
                            helper.assertValueEqual(
                                    printer.tasks().getFirst().progressTicks(),
                                    0,
                                    "ticks of the print");
                        }));
    }
}
