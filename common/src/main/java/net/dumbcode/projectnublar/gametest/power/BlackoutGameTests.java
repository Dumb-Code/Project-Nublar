package net.dumbcode.projectnublar.gametest.power;

import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.chunkWait;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.fillBuffer;
import static net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.isLoaded;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.networkAt;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeConsumer;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.power.PowerFlowFixtures.work;
import static net.dumbcode.projectnublar.gametest.power.PowerNetworkGameTests.placeAssembledTestMachine;

import net.dumbcode.projectnublar.block.entity.EggPrinterBlockEntity;
import net.dumbcode.projectnublar.block.entity.EggPrinterMachine;
import net.dumbcode.projectnublar.block.entity.GeneratorBlockEntity;
import net.dumbcode.projectnublar.block.entity.IncubatorBlockEntity;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.config.RuleReloads;
import net.dumbcode.projectnublar.gametest.machine.AllowedTick;
import net.dumbcode.projectnublar.gametest.machine.EggPrinterFixtures;
import net.dumbcode.projectnublar.gametest.machine.IncubatorFixtures;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.gametest.machine.TestMachine;
import net.dumbcode.projectnublar.gametest.machine.TestMachineBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.TestMachineInit;
import net.dumbcode.projectnublar.gametest.power.GridMemoryFixtures.SplitRun;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.power.PowerNetworkManager;
import net.dumbcode.projectnublar.power.rule.LineWait.Verdict;
import net.dumbcode.projectnublar.printer.rule.EggShow;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Blackouts, outside cables and machines that sleep after the last power change. */
public final class BlackoutGameTests {
    private static final BlockPos MASTER = new BlockPos(6, 1, 6);
    private static final BlockPos CABLE = MASTER.east();
    private static final BlockPos GENERATOR = CABLE.east();
    private static final int RECOVERY_REGION = 13;
    private static final int MEMORY_REGION = 14;
    private static final int REMOVAL_REGION = 15;

    private BlackoutGameTests() {}

    /** A full, sleeping Sequencer gets exactly five seconds on a tripped line. */
    public static void anIdleSequencerWithAFullBufferOnATrippedLineIsLitFor100TicksAndThenDark(
            GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        var load = liveLine(helper);
        int[] checks = new int[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertLive(helper, machine))
                .thenExecuteAfter(100, () -> checks[0] = machine.edgeChecks())
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertValueEqual(
                                    machine.edgeChecks(), checks[0], "idle work steps");
                            assertLook(helper, machine, false);
                            assertFull(helper, machine);
                            trip(helper, load);
                        })
                .thenWaitUntil(() -> assertTripped(helper))
                .thenExecuteFor(100, () -> assertLit(helper, machine))
                .thenExecute(() -> assertLit(helper, machine))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertDark(helper, machine);
                            assertRoomForOneFe(helper, machine);
                            helper.assertValueEqual(
                                    machine.soundsPlayed(SequencerMachine.POWER_DOWN_SOUND),
                                    1,
                                    "turn-off");
                            // The full rig would also supply the missing FE.
                            machine.setItem(
                                    SequencerMachine.SLOT_STORAGE,
                                    new ItemStack(ItemInit.HARD_DRIVE.get()));
                            machine.setItem(
                                    SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigSample());
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertWaiting(helper, machine);
                            assertRoomForOneFe(helper, machine);
                            helper.assertValueEqual(
                                    machine.soundsPlayed(SequencerMachine.START_SOUND),
                                    0,
                                    "false start");
                        })
                .thenSucceed();
    }

    /** The line restores the missing FE when the overload ends. */
    public static void itIsLitInTheTickAfterTheLineIsBack(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        var load = liveLine(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertLive(helper, machine))
                .thenExecute(() -> trip(helper, load))
                .thenWaitUntil(() -> assertDark(helper, machine))
                .thenExecute(() -> load.setRatedDrawFePerTick(10))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                networkAt(helper, CABLE).isPowered(), "line still tripped"))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertLit(helper, machine);
                            assertFull(helper, machine);
                            assertLine(helper, machine, "lit");
                        })
                .thenSucceed();
    }

    /** A stored charge lights a machine with no line indefinitely. */
    public static void anIdleSequencerWithAFullBufferAndNoLineStaysLit(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, machine))
                .thenExecuteFor(200, () -> assertLit(helper, machine))
                .thenExecute(() -> assertLine(helper, machine, "none"))
                .thenSucceed();
    }

    /** A lone conduit puts a charged machine on a dark line. */
    public static void aCableWithNoGeneratorIsADarkLine(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> assertLit(helper, machine))
                .thenExecute(() -> cable(helper))
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertLine(helper, machine, "dark");
                            assertLit(helper, machine);
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            assertDark(helper, machine);
                            // A second, live line wins. Removing it leaves the original dead cable.
                            fillBuffer(placeGenerator(helper, MASTER.north()));
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertLit(helper, machine);
                            assertLine(helper, machine, "lit");
                            helper.setBlock(MASTER.north(), Blocks.AIR);
                        })
                .thenExecuteAfter(2, () -> assertLine(helper, machine, "dark"))
                .thenExecuteAfter(100, () -> assertDark(helper, machine))
                .thenSucceed();
    }

    /** An empty machine does not get the grace on first contact with a dead line. */
    public static void aNewMachineBesideADeadCableDoesNotLightFor5Seconds(GameTestHelper helper) {
        cable(helper);
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        machine.getEnergyStorage().setEnergy(0);
        helper.startSequence()
                .thenExecuteAfter(2, () -> assertDark(helper, machine))
                .thenExecuteFor(100, () -> assertDark(helper, machine))
                .thenSucceed();
    }

    /** The last part of a machine with no supply shows No power without a power loss. */
    public static void aMachineBuiltFromItsPartsBesideADeadCableIsDarkAtOnce(
            GameTestHelper helper) {
        cable(helper);
        placePart(helper, MASTER.below(), TestMachine.BASE);
        var machine = helper.getBlockEntity(MASTER, TestMachineBlockEntity.class);
        helper.startSequence()
                .thenWaitUntil(() -> assertLine(helper, machine, "dark"))
                .thenExecute(() -> {
                    helper.assertFalse(machine.isAssembled(), "base already complete");
                    helper.assertFalse(machine.isDark(), "unfinished machine showed No power");
                    placePart(helper, MASTER, TestMachine.TOP);
                    helper.assertTrue(machine.isAssembled(), "top missing");
                    assertDark(helper, machine);
                })
                .thenExecuteFor(125, () -> assertDark(helper, machine))
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.puffs(), 0, "loss puffs");
                    helper.assertValueEqual(machine.powerDownSounds(), 0, "turn-off");
                })
                .thenSucceed();
    }

    private static void placePart(GameTestHelper helper, BlockPos target, int part) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var stack = new ItemStack(TestMachineInit.MACHINE.partItems().get(part).get());
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(target);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
        stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(player.getMainHandItem().isEmpty(), "part was not consumed");
    }

    /** A waiting Processor keeps its rated demand, with no work step in 200 ticks. */
    public static void aProcessorWithAWaitingJobDoesNoWorkStepInTheDark(GameTestHelper helper) {
        var machine = processor(helper);
        int[] checks = new int[1];
        settledInDark(helper, machine)
                .thenExecute(() -> {
                    assertWaiting(helper, machine);
                    assertLine(helper, machine, "dark");
                    checks[0] = machine.edgeChecks();
                })
                .thenExecuteAfter(
                        200,
                        () -> {
                            assertWaiting(helper, machine);
                            assertLook(helper, machine, true);
                            helper.assertValueEqual(
                                    machine.edgeChecks() - checks[0], 0, "work steps");
                        })
                .thenSucceed();
    }

    /** A live line wakes a sleeping Processor with its original job. */
    public static void itStartsAgainOnPower(GameTestHelper helper) {
        var machine = processor(helper);
        settledInDark(helper, machine)
                .thenExecute(() -> {
                    assertWaiting(helper, machine);
                    fillBuffer(placeGenerator(helper, GENERATOR));
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                networkAt(helper, CABLE).isPowered(), "generator gave no power"))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertLit(helper, machine);
                            helper.assertTrue(machine.isActive(), "Processor did not start");
                            helper.assertValueEqual(ProcessorFixtures.progress(machine), 1, "work");
                        })
                .thenSucceed();
    }

    /** One change of input and one config change each wake the loop once in a separate batch. */
    public static void anInputAndAChangedSettingEachCostOneRulesCheckInTheDark(
            GameTestHelper helper) {
        var machine = placeAssembledTestMachine(helper, MASTER);
        cable(helper);
        machine.getEnergyStorage().setEnergy(0);
        addWork(machine);
        settledInDark(helper, machine)
                .thenExecute(() -> {
                    assertWaiting(helper, machine);
                    int checks = machine.edgeChecks();
                    machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE, 2));
                    checkOnce(helper, machine, checks);
                    changeDraw(helper, machine);
                })
                .thenSucceed();
    }

    private static void changeDraw(GameTestHelper helper, TestMachineBlockEntity machine) {
        ModConfigSpec.IntValue draw =
                NublarConfig.COMMON_SPEC.getValues().get("power.machine_base_draw_fe_per_tick");
        int before = draw.getAsInt();
        int checks = machine.edgeChecks();
        try {
            draw.set(21);
            RuleReloads.changed();
            checkOnce(helper, machine, checks);
            helper.assertValueEqual(machine.ratedDrawFePerTick(), 21, "new rated draw");
        } finally {
            draw.set(before);
            RuleReloads.changed();
        }
    }

    private static void checkOnce(GameTestHelper helper, MachineBlockEntity machine, int checks) {
        for (int i = 0; i < 3; i++) {
            AllowedTick.allow(machine, helper.getLevel());
            MachineBlockEntity.serverTick(
                    helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        }
        helper.assertValueEqual(machine.edgeChecks() - checks, 1, "steps after one change");
        assertWaiting(helper, machine);
    }

    /** A running Sequencer loses power with part of its work done. */
    public static void aWaitingSequencerShowsItsStillModel60TicksAfterItWentDark(
            GameTestHelper helper) {
        var machine = sequencerJob(helper);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(machine.isActive(), "no sequencing"))
                .thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> assertWaiting(helper, machine))
                .thenExecuteAfter(59, () -> assertLook(helper, machine, true))
                .thenExecuteAfter(1, () -> assertStillDark(helper, machine))
                .thenSucceed();
    }

    /** The dark timer also starts when the powered flag was always off. */
    public static void aWaitingSequencerThatNeverHadPowerAlsoKeepsItsLookFor60Ticks(
            GameTestHelper helper) {
        var machine = sequencerJob(helper);
        machine.getEnergyStorage().setEnergy(0);
        helper.startSequence()
                .thenWaitUntil(() -> assertWaiting(helper, machine))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                machine.powerFlipGameTime(), -1L, "unexpected power edge"))
                .thenExecuteAfter(59, () -> assertLook(helper, machine, true))
                .thenExecuteAfter(1, () -> assertStillDark(helper, machine))
                .thenSucceed();
    }

    /** A save during the turn-off restores the dark still model without a second turn-off. */
    public static void afterALoadInTheDarkTheStillModelShowsAtOnceAndNoTurnOffPlays(
            GameTestHelper helper) {
        var machine = sequencerJob(helper);
        SequencerBlockEntity[] loaded = new SequencerBlockEntity[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(machine.isActive(), "no sequencing"))
                .thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> assertWaiting(helper, machine))
                .thenExecute(() -> {
                    assertLook(helper, machine, true);
                    helper.assertValueEqual(
                            machine.soundsPlayed(SequencerMachine.POWER_DOWN_SOUND), 1, "loss");
                    loaded[0] = reload(helper, machine, SequencerBlockEntity.class);
                })
                .thenExecuteAfter(1, () -> assertStillDark(helper, loaded[0]))
                .thenExecuteFor(
                        65,
                        () ->
                                helper.assertValueEqual(
                                        loaded[0].soundsPlayed(SequencerMachine.POWER_DOWN_SOUND),
                                        0,
                                        "replay"))
                .thenSucceed();
    }

    /** A waiting print at zero leaves no egg for the renderer to show. */
    public static void aPrinterWhoseJobWaitsWithNoProgressIsAnimatedAtTick59AndStillAtTick60(
            GameTestHelper helper) {
        var printer = printerJob(helper);
        printer.getEnergyStorage().setEnergy(0);
        helper.startSequence()
                .thenWaitUntil(() -> assertWaiting(helper, printer))
                .thenExecuteAfter(59, () -> assertLook(helper, printer, true))
                .thenExecuteAfter(
                        1,
                        () -> {
                            helper.assertValueEqual(
                                    EggPrinterFixtures.progress(printer), 0, "progress");
                            assertStillDark(helper, printer);
                        })
                .thenSucceed();
    }

    /** A print in progress stays visible at rest without further work steps. */
    public static void aPrinterWithAHalfMadeEggKeepsItsRendererAtTick59AndAtTick60(
            GameTestHelper helper) {
        var printer = printerJob(helper);
        int[] checks = new int[1];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(EggPrinterFixtures.progress(printer) > 0, "no print"))
                .thenExecute(() -> printer.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> assertWaiting(helper, printer))
                .thenExecuteAfter(59, () -> assertEgg(helper, printer, EggShow.PRINTING))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertEgg(helper, printer, EggShow.PRINTING);
                            checks[0] = printer.edgeChecks();
                        })
                .thenExecuteAfter(
                        200,
                        () -> {
                            assertEgg(helper, printer, EggShow.PRINTING);
                            helper.assertValueEqual(
                                    printer.edgeChecks() - checks[0], 0, "work steps");
                        })
                .thenSucceed();
    }

    /** The finished egg stays on the platform in a blackout. */
    public static void aPrinterWithAnEggInItsOutputKeepsItsRendererInTheDark(
            GameTestHelper helper) {
        var printer = EggPrinterFixtures.place(helper, MASTER);
        printer.setItem(EggPrinterMachine.SLOT_EGG_OUTPUT, IncubatorFixtures.rexEgg());
        cable(helper);
        settledInDark(helper, printer)
                .thenExecute(() -> assertEgg(helper, printer, EggShow.READY))
                .thenSucceed();
    }

    /** A stalled egg still loses one tick of its life each tick in the dark. */
    public static void anIncubatorInTheDarkStillCountsItsStalledEgg(GameTestHelper helper) {
        var machine = IncubatorFixtures.place(helper, MASTER);
        machine.definition().rig().accept(machine);
        machine.getEnergyStorage().setEnergy(0);
        int[] stall = new int[1];
        settledInDark(helper, machine)
                .thenExecute(() -> {
                    assertWaiting(helper, machine);
                    stall[0] = stalledTicks(helper, machine);
                    helper.assertTrue(stall[0] > 0, "no stalled egg");
                })
                .thenExecuteAfter(
                        200,
                        () -> {
                            assertWaiting(helper, machine);
                            helper.assertValueEqual(
                                    stalledTicks(helper, machine) - stall[0], 200, "stalled ticks");
                        })
                .thenSucceed();
    }

    private static int stalledTicks(GameTestHelper helper, IncubatorBlockEntity machine) {
        return added(helper, machine)
                .getListOrEmpty("eggs")
                .getCompoundOrEmpty(0)
                .getIntOr("stall", -1);
    }

    /** A cable outside the network can keep the buffer full even on a dead line. */
    public static void aMachineFedByAnOutsideCableBesideADeadNublarCableStaysLit(
            GameTestHelper helper) {
        var machine = emptyOnCable(helper);
        helper.startSequence()
                .thenExecuteAfter(
                        3,
                        () -> {
                            outsideFill(helper, machine);
                            addWork(machine);
                        })
                .thenExecuteAfter(1, () -> assertLit(helper, machine))
                .thenExecuteFor(
                        150,
                        () -> {
                            helper.assertTrue(machine.isActive(), "outside supply stopped working");
                            outsideFill(helper, machine);
                        })
                .thenExecute(() -> {
                    assertLine(helper, machine, "dark");
                    assertOutside(helper, machine, true);
                    helper.assertTrue(work(machine) > 100, "failed to work past five seconds");
                })
                .thenSucceed();
    }

    /** A rise through the storage alone wakes a dark idle machine. */
    public static void
            aDarkIdleMachineBesideADeadNublarCableLightsWhenOutsidePowerComesWithNoOtherChange(
                    GameTestHelper helper) {
        var machine = emptyOnCable(helper);
        settledInDark(helper, machine)
                .thenExecute(() -> outsideFill(helper, machine))
                .thenExecuteAfter(1, () -> assertOutsideRecovery(helper, machine))
                .thenSucceed();
    }

    /** The first outside push can light a machine that was full when the line went dark. */
    public static void aFullIdleMachineInTheDarkLightsWhenAnOutsideCableFeedsIt(
            GameTestHelper helper) {
        var machine = placeAssembledTestMachine(helper, MASTER);
        assertFull(helper, machine);
        cable(helper);
        helper.startSequence()
                .thenWaitUntil(() -> assertDark(helper, machine))
                .thenExecute(() -> {
                    assertLine(helper, machine, "dark");
                    helper.assertValueEqual(machine.getEnergyStorage().fill(2, false), 1, "FE in");
                })
                .thenExecuteAfter(1, () -> assertOutsideRecovery(helper, machine))
                .thenSucceed();
    }

    /** A new job waits for the outside cable and then runs beyond the five seconds. */
    public static void aJobPutIntoAFullDarkMachineRunsOnAnOutsideCable(GameTestHelper helper) {
        var machine = placeAssembledTestMachine(helper, MASTER);
        assertFull(helper, machine);
        cable(helper);
        settledInDark(helper, machine)
                .thenExecute(() -> addWork(machine))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertWaiting(helper, machine);
                            helper.assertValueEqual(work(machine), 0L, "work before the feed");
                            outsideFill(helper, machine);
                        })
                .thenExecuteAfter(1, () -> helper.assertValueEqual(work(machine), 1L, "first tick"))
                .thenExecuteFor(110, () -> outsideFill(helper, machine))
                .thenExecute(() -> {
                    assertLit(helper, machine);
                    assertOutside(helper, machine, true);
                    helper.assertValueEqual(work(machine), 111L, "paid work");
                })
                .thenSucceed();
    }

    /** A full machine needs its recovery saved even though the network cannot insert energy. */
    public static void aRecoveryWithAFullBufferIsSaved(GameTestHelper helper) {
        var run = SplitRun.forceLoad(helper, RECOVERY_REGION, 3);
        int index = 8; // The first machine position in the chunk east of home.
        TestMachineBlockEntity[] before = new TestMachineBlockEntity[1];
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    run.placeGenerator();
                    before[0] = run.placeMachine(index);
                })
                .thenWaitUntil(() -> assertDark(helper, before[0]))
                .thenExecute(() -> {
                    assertRoomForOneFe(helper, before[0]);
                    // Supply the last FE through the network API before testing the LIT notice.
                    helper.assertValueEqual(before[0].fill(1), 1, "last FE before recovery");
                })
                .thenExecuteAfter(
                        65,
                        () -> {
                            assertDark(helper, before[0]);
                            assertFull(helper, before[0]);
                            run.level.getChunkAt(before[0].getBlockPos()).tryMarkSaved();
                            // Only the generator in a separate chunk changes. No fill can land.
                            fillBuffer(run.generator());
                        })
                .thenExecuteAfter(1, () -> checkRecoverySaved(helper, before[0]))
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertLit(helper, before[0]);
                            assertFull(helper, before[0]);
                            release(run);
                        })
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                before[0].isRemoved()
                                                        && !isLoaded(run.level, run.away),
                                                "machine or generator did not unload")))
                // Keep the generator away so the network cannot repair a bad save.
                .thenExecute(() -> forceHome(run, true))
                .thenWaitUntil(waitForChunk(run, run.home.x() + 1))
                .thenExecute(() -> {
                    run.assertAwayNotLoaded();
                    var after = loadedMachine(helper, before[0]);
                    AwayLineFixtures.assertVerdict(helper, after.getBlockPos(), Verdict.WAIT);
                    assertLine(helper, after, "lit");
                    assertLit(helper, after);
                    assertFull(helper, after);
                    run.setAwayForced(true);
                })
                .thenWaitUntil(chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> {
                    run.clearMachine(index, loadedMachine(helper, before[0]));
                    run.clear(0, null);
                })
                .thenSucceed();
    }

    private static void checkRecoverySaved(GameTestHelper helper, MachineBlockEntity machine) {
        var chunk = helper.getLevel().getChunkAt(machine.getBlockPos());
        try {
            helper.assertTrue(chunk.isUnsaved(), "no save requested on recovery");
            assertLine(helper, machine, "lit");
            helper.assertFalse(machine.isDark(), "recovery left No power set");
        } finally {
            chunk.markUnsaved();
        }
    }

    /** A disconnected outside cable leaves only five seconds of paid work. */
    public static void whenTheOutsideCableGoesARunStartsAndStopsAfterTheGraceAndTheMachineIsDark(
            GameTestHelper helper) {
        outsideRun(helper, false);
    }

    /** A reload preserves the outside feed and the forty ticks already paid. */
    public static void theSameWithASaveAndALoadInBetween(GameTestHelper helper) {
        outsideRun(helper, true);
    }

    private static void outsideRun(GameTestHelper helper, boolean save) {
        TestMachineBlockEntity[] machine = {emptyOnCable(helper)};
        settledInDark(helper, machine[0])
                .thenExecute(() -> outsideFill(helper, machine[0]))
                .thenExecuteAfter(1, () -> assertOutsideRecovery(helper, machine[0]))
                .thenExecute(() -> addWork(machine[0]))
                .thenExecuteAfter(
                        40,
                        () -> {
                            helper.assertValueEqual(work(machine[0]), 40L, "first paid ticks");
                            if (save) {
                                machine[0] =
                                        reload(helper, machine[0], TestMachineBlockEntity.class);
                                assertLine(helper, machine[0], "dark");
                                assertOutside(helper, machine[0], true);
                            }
                        })
                .thenExecuteAfter(
                        60,
                        () -> {
                            assertLit(helper, machine[0]);
                            helper.assertValueEqual(work(machine[0]), 100L, "last paid tick");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertWaiting(helper, machine[0]);
                            assertOutside(helper, machine[0], false);
                            helper.assertValueEqual(work(machine[0]), 100L, "work after grace");
                            machine[0].setItem(TestMachine.SLOT_INPUT, ItemStack.EMPTY);
                        })
                .thenExecuteAfter(1, () -> assertDark(helper, machine[0]))
                .thenSucceed();
    }

    /** An idle, full buffer spends no ticks of outside power. */
    public static void aFullMachineThatDrawsNothingStaysLitAfterTheOutsideCableGoes(
            GameTestHelper helper) {
        var machine = emptyOnCable(helper);
        settledInDark(helper, machine)
                .thenExecute(() -> outsideFill(helper, machine))
                .thenExecuteAfter(1, () -> assertLit(helper, machine))
                .thenExecuteFor(200, () -> assertLit(helper, machine))
                .thenExecute(() -> {
                    assertOutsideRecovery(helper, machine);
                    fillBuffer(placeGenerator(helper, GENERATOR));
                })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertLine(helper, machine, "lit");
                            assertOutside(helper, machine, false);
                        })
                .thenSucceed();
    }

    /** A silent line in grid memory leaves the saved dark state alone. */
    public static void aSaveAndLoadInTheDarkWithTheGeneratorAwayStaysDark(GameTestHelper helper) {
        var run = SplitRun.forceLoad(helper, MEMORY_REGION, 3);
        TestMachineBlockEntity[] machine = new TestMachineBlockEntity[1];
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    run.placeRun();
                    run.placeGenerator();
                    machine[0] = run.placeMachine();
                })
                .thenWaitUntil(() -> assertDark(helper, machine[0]))
                .thenExecute(() -> run.setAwayForced(false))
                .thenWaitUntil(chunkWait(helper, run::assertAwayNotLoaded))
                .thenWaitUntil(() ->
                        helper.assertTrue(run.assertNetwork().holdsGridMemory(), "no grid memory"))
                .thenExecute(() -> {
                    assertRoomForOneFe(helper, machine[0]);
                    // A surplus after a capacity cut stays in the buffer.
                    machine[0].getEnergyStorage().setEnergy(6_001);
                    machine[0] = reload(helper, machine[0], TestMachineBlockEntity.class);
                    helper.assertValueEqual(
                            machine[0].getEnergyStorage().getEnergy(), 6_001, "surplus");
                    // A save from before the one-FE rule can still have a full buffer.
                    machine[0].getEnergyStorage().setEnergy(TestMachine.ENERGY_CAPACITY_FE);
                    machine[0] = reload(helper, machine[0], TestMachineBlockEntity.class);
                    assertRoomForOneFe(helper, machine[0]);
                })
                .thenExecuteAfter(
                        125,
                        () -> {
                            helper.assertTrue(run.assertNetwork().holdsGridMemory(), "memory lost");
                            AwayLineFixtures.assertVerdict(
                                    helper, machine[0].getBlockPos(), Verdict.WAIT);
                            assertLine(helper, machine[0], "dark");
                            assertDark(helper, machine[0]);
                            assertRoomForOneFe(helper, machine[0]);
                            run.setAwayForced(true);
                        })
                .thenWaitUntil(chunkWait(helper, run::assertAllLoaded))
                .thenExecute(() -> run.clear(0, machine[0]))
                .thenSucceed();
    }

    /** A saved dark machine loads after its only conduit was removed across the chunk border. */
    public static void aCableRemovedWhileTheMachineWasUnloadedLeavesTheMachineOnNoLine(
            GameTestHelper helper) {
        var run = SplitRun.forceLoad(helper, REMOVAL_REGION, 3);
        int index = run.runLength() - 8; // The first block in the generator's chunk.
        BlockPos cable = run.runStart.east(index - 1).south();
        TestMachineBlockEntity[] before = new TestMachineBlockEntity[1];
        helper.startSequence()
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecute(() -> {
                    before[0] = run.placeMachine(index);
                    run.level.setBlockAndUpdate(
                            cable, BlockInit.POWER_CONDUIT.get().defaultBlockState());
                })
                .thenWaitUntil(() -> assertDark(helper, before[0]))
                // Drop both tickets so the machine really leaves memory.
                .thenExecute(() -> release(run))
                .thenWaitUntil(
                        chunkWait(
                                helper,
                                () ->
                                        helper.assertTrue(
                                                before[0].isRemoved(), "machine still in memory")))
                .thenExecute(() -> forceHome(run, true))
                .thenWaitUntil(waitForChunk(run, run.away.x() - 1))
                .thenExecute(() -> {
                    run.assertAwayNotLoaded();
                    run.level.setBlock(
                            cable,
                            Blocks.AIR.defaultBlockState(),
                            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                })
                .thenExecuteAfter(
                        3,
                        () -> {
                            run.assertAwayNotLoaded();
                            helper.assertTrue(
                                    PowerNetworkManager.get(run.level).networkOf(cable) == null,
                                    "old line still present");
                            run.setAwayForced(true);
                        })
                .thenWaitUntil(chunkWait(helper, run::assertReadyForPlacement))
                .thenExecuteAfter(
                        65,
                        () -> {
                            var machine = loadedMachine(helper, before[0]);
                            assertLine(helper, machine, "none");
                            assertLit(helper, machine);
                            run.clearMachine(index, machine);
                            release(run);
                        })
                .thenSucceed();
    }

    /** The button and the server both refuse Begin with enough charge in a blackout. */
    public static void beginOnADarkSequencerSaysNoPower(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(machine);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(machine.canSynth(), "Begin unavailable"))
                .thenExecute(() -> cable(helper))
                .thenWaitUntil(() -> assertDark(helper, machine))
                .thenExecute(() -> {
                    assertRoomForOneFe(helper, machine);
                    helper.assertValueEqual(
                            machine.synthesisBlock(), SynthesisBlock.NO_POWER, "Begin reason");
                    helper.assertFalse(machine.beginSynthesis(null), "Begin accepted");
                    helper.assertFalse(machine.isSynthesizing(), "synthesis started");
                    fillBuffer(placeGenerator(helper, GENERATOR));
                })
                .thenWaitUntil(() -> helper.assertTrue(machine.canSynth(), "Begin still blocked"))
                .thenExecute(() ->
                        helper.assertTrue(machine.beginSynthesis(null), "Begin refused with power"))
                .thenSucceed();
    }

    /** The working machine still pays exactly 100 ticks after a trip. */
    public static void aWorkingMachineOnATrippedLineStopsAfter5SecondsAsBefore(
            GameTestHelper helper) {
        var machine = placeAssembledTestMachine(helper, MASTER);
        addWork(machine);
        var load = liveLine(helper);
        long[] start = new long[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertLive(helper, machine))
                .thenExecuteAfter(
                        5,
                        () -> {
                            helper.assertTrue(machine.isActive(), "work never started");
                            trip(helper, load);
                        })
                .thenWaitUntil(() -> assertTripped(helper))
                .thenExecute(() -> start[0] = work(machine))
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertTrue(machine.isActive(), "stopped early");
                            helper.assertValueEqual(work(machine) - start[0], 100L, "paid ticks");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertWaiting(helper, machine);
                            helper.assertValueEqual(work(machine) - start[0], 100L, "extra work");
                        })
                .thenSucceed();
    }

    private static TestConsumerBlockEntity liveLine(GameTestHelper helper) {
        cable(helper);
        var generator = placeGenerator(helper, GENERATOR);
        fillBuffer(generator);
        generator.setItem(0, new ItemStack(Items.COAL, 2));
        return placeConsumer(helper, GENERATOR.east());
    }

    private static void cable(GameTestHelper helper) {
        helper.setBlock(CABLE, BlockInit.POWER_CONDUIT.get());
    }

    private static void assertLive(GameTestHelper helper, MachineBlockEntity machine) {
        var line = networkAt(helper, CABLE);
        helper.assertTrue(
                line.hasEndpoint(machine.getBlockPos()) && line.isPowered(), "no live line");
        assertLit(helper, machine);
        assertLine(helper, machine, "lit");
    }

    private static void trip(GameTestHelper helper, TestConsumerBlockEntity load) {
        var line = networkAt(helper, CABLE);
        helper.assertTrue(line.supplyFePerTick() > 0, "no supply to overload");
        load.setRatedDrawFePerTick(line.supplyFePerTick() + 10);
    }

    private static void assertTripped(GameTestHelper helper) {
        var generator = helper.getBlockEntity(GENERATOR, GeneratorBlockEntity.class);
        helper.assertTrue(generator.isTripped(), "generator did not trip");
        helper.assertFalse(networkAt(helper, CABLE).isPowered(), "tripped line gives power");
    }

    private static ProcessorBlockEntity processor(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, MASTER);
        machine.definition().rig().accept(machine);
        machine.getEnergyStorage().setEnergy(0);
        cable(helper);
        return machine;
    }

    private static SequencerBlockEntity sequencerJob(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        machine.definition().rig().accept(machine);
        return machine;
    }

    private static EggPrinterBlockEntity printerJob(GameTestHelper helper) {
        var machine = EggPrinterFixtures.place(helper, MASTER);
        machine.definition().rig().accept(machine);
        return machine;
    }

    private static TestMachineBlockEntity emptyOnCable(GameTestHelper helper) {
        var machine = placeAssembledTestMachine(helper, MASTER);
        machine.getEnergyStorage().setEnergy(0);
        cable(helper);
        return machine;
    }

    private static void addWork(TestMachineBlockEntity machine) {
        machine.setItem(TestMachine.SLOT_INPUT, new ItemStack(Items.COBBLESTONE));
    }

    private static void outsideFill(GameTestHelper helper, MachineBlockEntity machine) {
        var storage = machine.getEnergyStorage();
        helper.assertTrue(storage.fill(storage.getCapacity(), false) > 0, "outside fill refused");
    }

    private static void assertOutsideRecovery(GameTestHelper helper, MachineBlockEntity machine) {
        assertLit(helper, machine);
        assertFull(helper, machine);
        assertOutside(helper, machine, true);
    }

    private static GameTestSequence settledInDark(
            GameTestHelper helper, MachineBlockEntity machine) {
        return helper.startSequence()
                .thenWaitUntil(() -> assertDark(helper, machine))
                .thenExecuteAfter(65, () -> assertDark(helper, machine));
    }

    private static void assertLit(GameTestHelper helper, MachineBlockEntity machine) {
        helper.assertTrue(machine.isPowered() && !machine.isDark(), "expected power");
    }

    private static void assertDark(GameTestHelper helper, MachineBlockEntity machine) {
        helper.assertTrue(
                machine.isDark() && !machine.isPowered() && !machine.isActive(),
                "expected No power and no light");
    }

    private static void assertWaiting(GameTestHelper helper, MachineBlockEntity machine) {
        assertDark(helper, machine);
        helper.assertTrue(!machine.isIdle() && machine.ratedDrawFePerTick() > 0, "no waiting job");
    }

    private static void assertFull(GameTestHelper helper, MachineBlockEntity machine) {
        var storage = machine.getEnergyStorage();
        helper.assertValueEqual(storage.getEnergy(), storage.getCapacity(), "full charge");
    }

    private static void assertRoomForOneFe(GameTestHelper helper, MachineBlockEntity machine) {
        var storage = machine.getEnergyStorage();
        helper.assertValueEqual(storage.getCapacity() - storage.getEnergy(), 1, "room in FE");
    }

    private static void assertLook(
            GameTestHelper helper, MachineBlockEntity machine, boolean animated) {
        helper.assertValueEqual(
                machine.getBlockState().getValue(MachineBlock.ANIMATED), animated, "renderer");
    }

    private static void assertStillDark(GameTestHelper helper, MachineBlockEntity machine) {
        assertWaiting(helper, machine);
        assertLook(helper, machine, false);
        helper.assertFalse(machine.getBlockState().getValue(MachineBlock.POWERED), "lit model");
    }

    private static void assertEgg(
            GameTestHelper helper, EggPrinterBlockEntity printer, EggShow expected) {
        assertDark(helper, printer);
        assertLook(helper, printer, true);
        helper.assertValueEqual(printer.eggShow(), expected, "visible egg");
    }

    private static CompoundTag added(GameTestHelper helper, MachineBlockEntity machine) {
        return machine.saveWithoutMetadata(helper.getLevel().registryAccess())
                .getCompoundOrEmpty("projectnublar");
    }

    private static void assertLine(
            GameTestHelper helper, MachineBlockEntity machine, String expected) {
        helper.assertValueEqual(
                added(helper, machine).getStringOr("power_line", ""), expected, "saved line");
    }

    private static void assertOutside(
            GameTestHelper helper, MachineBlockEntity machine, boolean expected) {
        helper.assertValueEqual(
                added(helper, machine).getBooleanOr("outside_fed", !expected),
                expected,
                "saved outside feed");
    }

    private static <T extends MachineBlockEntity> T reload(
            GameTestHelper helper, T machine, Class<T> type) {
        var registries = helper.getLevel().registryAccess();
        var copy =
                BlockEntity.loadStatic(
                        machine.getBlockPos(),
                        machine.getBlockState(),
                        machine.saveWithFullMetadata(registries),
                        registries);
        helper.assertTrue(type.isInstance(copy) && copy != machine, "machine did not reload");
        helper.getLevel().setBlockEntity(copy);
        return type.cast(copy);
    }

    private static TestMachineBlockEntity loadedMachine(
            GameTestHelper helper, TestMachineBlockEntity before) {
        var machine =
                GridMemoryFixtures.blockEntityAt(
                        helper, before.getBlockPos(), TestMachineBlockEntity.class);
        helper.assertTrue(machine != before, "original machine still in memory");
        return machine;
    }

    private static void forceHome(SplitRun run, boolean forced) {
        run.level.setChunkForced(run.home.x(), run.home.z(), forced);
    }

    private static Runnable waitForChunk(SplitRun run, int x) {
        var chunk = new ChunkPos(x, run.home.z());
        return chunkWait(
                run.helper,
                () -> run.helper.assertTrue(isLoaded(run.level, chunk), "waiting for " + chunk));
    }

    private static void release(SplitRun run) {
        forceHome(run, false);
        run.setAwayForced(false);
    }
}
