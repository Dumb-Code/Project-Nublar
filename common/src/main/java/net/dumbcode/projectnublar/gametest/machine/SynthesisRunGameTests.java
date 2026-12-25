package net.dumbcode.projectnublar.gametest.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.platform.Services;
import net.dumbcode.projectnublar.registry.DataComponentInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundContainerSetDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluids;

/**
 * GameTests of the Sequencer's synthesis run (F1.6 Task 5): what a run takes and gives, and when it
 * takes it (D931), what a Cancel and each event in the middle of a run do, what the ingredient
 * slots take in (D932), the time and the energy of each chip, and what the menu tells the screen.
 * The cases that make or read a genome or a drive are in {@code SynthesisGameTests}: this package
 * names no type of {@code api.dinosaur} ({@code ArchitectureTest}).
 *
 * <p>Each case starts from {@link SequencerMachine#rigSynthesis}, waits until the Sequencer can
 * start, and then changes one thing. With no tank upgrade the Sequencer then holds 1,000 mB of
 * water and 16 of each matter, and one run takes 500 mB and 8 of each. A run with the dev chip
 * takes 10 ticks; a long run starts from a save that has its ticks. Every test uses the herd arena
 * template. {@code GameTestInit} registers the bodies, and {@code ModGameTestProvider} writes their
 * test instances.
 */
public final class SynthesisRunGameTests {
    /** The master cell of the Sequencer in most tests. */
    private static final BlockPos MASTER = new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The master cell of the second Sequencer of a test. */
    private static final BlockPos SECOND_MASTER =
            new BlockPos(14, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The ticks after a change by which the Sequencer has taken items in and checked its rules. */
    private static final int RULES_TICKS = 2;

    /** The ticks with no power after which the Sequencer has set {@code NO_POWER}. */
    private static final int STALL_TICKS = 30;

    /** The ticks in which a hopper would have taken an item more than once. */
    private static final int HOPPER_TICKS = 40;

    /** The size of the energy buffer, in FE. */
    private static final int FULL_BUFFER_FE = 1_000;

    /** The ticks of a run with no chip at 57 % (6,840 of 12,000). */
    private static final int FIFTY_SEVEN_PERCENT_TICKS = 6_840;

    /** Stands for a menu value that no packet carried; no value of the menu is below 0. */
    private static final int NOT_SENT = -1;

    private static final String WATER_KEY = "waterLevel";
    private static final String SUGAR_KEY = "sugarLevel";
    private static final String BONE_MATTER_KEY = "boneMatterLevel";
    private static final String PLANT_MATTER_KEY = "plantMatterLevel";
    private static final String SWITCH_KEY = "isSynthesizing";
    private static final String PROGRESS_KEY = "task_progress";

    private SynthesisRunGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A run with three bird Embryo Syringes in the slot gives one dinosaur-embryo syringe, which is
     * no bird embryo any more. It takes one syringe, 500 mB of water and 8 of each matter, and then
     * synthesis is off.
     */
    public static void aRunTurnsABirdEmbryoIntoADinoEmbryoSyringeAndTakesOneUse(
            GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper, MASTER);
        sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, SequencerGameTests.birdEmbryos(3));
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecute(() -> assertStored(helper, sequencer, 1_000, 16, "at Begin"))
                .thenWaitUntil(() -> assertSwitch(helper, sequencer, false))
                .thenExecute(() -> {
                    assertDinoEmbryo(helper, sequencer);
                    assertEmbryosLeft(helper, sequencer, 2);
                    assertStored(helper, sequencer, 500, 8, "after the run");
                })
                .thenSucceed();
    }

    /**
     * One tick before the end of a run its save still has the whole levels, the syringe is in its
     * slot and the output slot is empty. The last tick takes everything in one step.
     */
    public static void nothingLeavesATankBeforeTheLastTick(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper, MASTER);
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecuteAfter(
                        9,
                        () -> {
                            assertProgress(helper, sequencer, 9);
                            assertStored(helper, sequencer, 1_000, 16, "before the last tick");
                            assertEmbryosLeft(helper, sequencer, 1);
                            assertOutputEmpty(helper, sequencer);
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertDinoEmbryo(helper, sequencer);
                            assertEmbryosLeft(helper, sequencer, 0);
                            assertStored(helper, sequencer, 500, 8, "after the last tick");
                        })
                .thenSucceed();
    }

    /** The levels on the screen fall with the percent of the run, while the stores stay whole. */
    public static void theShownLevelsFallWhileTheRunGoesOn(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper, MASTER);
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecute(() -> assertShown(helper, sequencer, 1_000, 16, "at Begin"))
                .thenExecuteAfter(1, () -> assertShown(helper, sequencer, 950, 16, "at 10 %"))
                .thenExecuteAfter(
                        4,
                        () -> {
                            assertShown(helper, sequencer, 750, 12, "at 50 %");
                            assertStored(helper, sequencer, 1_000, 16, "at 50 %");
                        })
                .thenExecuteAfter(4, () -> assertShown(helper, sequencer, 550, 9, "at 90 %"))
                .thenExecuteAfter(1, () -> assertShown(helper, sequencer, 500, 8, "at the end"))
                .thenSucceed();
    }

    /**
     * A run with the dev chip ends at the tenth tick after Begin, and each of the ten ticks takes
     * 115 FE from the buffer. The buffer holds 1,000 FE, so the test fills it again at half time.
     */
    public static void aDevChipRunEndsAfterTenPaidTicks(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        putDevChip(sequencer);
        SequencerMachine.rigSynthesis(sequencer);
        long[] beginTime = new long[1];
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecute(() -> {
                    beginTime[0] = helper.getLevel().getGameTime();
                    assertEnergy(helper, sequencer, FULL_BUFFER_FE);
                })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertEnergy(helper, sequencer, 425);
                            sequencer.getEnergyStorage().setEnergy(FULL_BUFFER_FE);
                        })
                .thenWaitUntil(() -> assertSwitch(helper, sequencer, false))
                .thenExecute(() -> {
                    assertDinoEmbryo(helper, sequencer);
                    helper.assertValueEqual(
                            helper.getLevel().getGameTime() - beginTime[0],
                            10L,
                            "game ticks from Begin to the syringe");
                    assertEnergy(helper, sequencer, 425);
                })
                .thenSucceed();
    }

    /**
     * A run takes 12,000 ticks with no chip, 8,400 with an iron, 4,800 with a gold and 2,400 with a
     * diamond chip: the menu says so, and a run that is two ticks short of it ends two ticks later.
     */
    public static void eachChipTierSetsItsRunTime(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        GameTestSequence sequence = whenReadySave(helper, machine[0], ready);
        List<ItemStack> chips = chipsByTier();
        int[] runTicks = {12_000, 8_400, 4_800, 2_400};
        for (int tier = 0; tier < chips.size(); tier++) {
            ItemStack chip = chips.get(tier);
            int ticks = runTicks[tier];
            sequence.thenExecute(
                            () -> {
                                var setup = load(helper, ready[0]);
                                setup.setItem(SequencerMachine.SLOT_CHIP, chip);
                                CompoundTag old = save(helper, setup);
                                // An old save needs the tier of the chip already in its slot.
                                CompoundTag added = old.getCompoundOrEmpty("projectnublar");
                                added.remove("task_run_ticks");
                                added.remove("task_share");
                                machine[0] = loadRun(helper, old, ticks - 2);
                                helper.assertValueEqual(
                                        value(machine[0], SequencerBlockEntity.DATA_MAX_SYNTH_TIME),
                                        ticks,
                                        "run time in ticks with " + chip);
                            })
                    .thenExecuteAfter(
                            1,
                            () -> {
                                assertProgress(helper, machine[0], ticks - 1);
                                assertOutputEmpty(helper, machine[0]);
                            })
                    .thenExecuteAfter(1, () -> assertDinoEmbryo(helper, machine[0]));
        }
        sequence.thenSucceed();
    }

    /** The end of a run plays the synthesis finished sound once, and no sequencing sound. */
    public static void aRunPlaysTheSynthesisFinishedSoundOnce(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper, MASTER);
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecuteAfter(9, () -> assertFinishedSounds(helper, sequencer, 0))
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertDinoEmbryo(helper, sequencer);
                            assertFinishedSounds(helper, sequencer, 1);
                            helper.assertValueEqual(
                                    sequencer.soundsPlayed(SequencerMachine.FINISHED_SOUND),
                                    0,
                                    "sequencing finished sounds after the run");
                        })
                .thenSucceed();
    }

    private static void assertFinishedSounds(
            GameTestHelper helper, SequencerBlockEntity sequencer, int sounds) {
        helper.assertValueEqual(
                sequencer.soundsPlayed(SequencerMachine.SYNTHESIS_FINISHED_SOUND),
                sounds,
                "synthesis finished sounds");
    }

    /** A cancelled run does not count; each run that ends with a syringe adds one. */
    public static void theDoneCountRisesOnceForEachFinishedRun(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper, MASTER);
        sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, SequencerGameTests.birdEmbryos(2));
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecute(() -> {
                    sequencer.cancelSynthesis();
                    assertDone(helper, sequencer, 0);
                    assertBegins(helper, sequencer);
                })
                .thenWaitUntil(() -> assertSwitch(helper, sequencer, false))
                .thenExecute(() -> {
                    assertDone(helper, sequencer, 1);
                    sequencer.setItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, ItemStack.EMPTY);
                    assertBegins(helper, sequencer);
                })
                .thenWaitUntil(() -> assertSwitch(helper, sequencer, false))
                .thenExecute(() -> {
                    assertDinoEmbryo(helper, sequencer);
                    assertDone(helper, sequencer, 2);
                })
                .thenSucceed();
    }

    /** A second Begin, as a second player can send it, leaves a run and its ticks as they are. */
    public static void aLateBeginNeverCancelsARun(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithGenerator(helper, MASTER);
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertProgress(helper, sequencer, 5);
                            helper.assertTrue(
                                    !sequencer.beginSynthesis(null),
                                    "a Begin in the middle of a run says that it started one");
                            assertSwitch(helper, sequencer, true);
                            assertProgress(helper, sequencer, 5);
                        })
                .thenExecuteAfter(1, () -> assertProgress(helper, sequencer, 6))
                .thenSucceed();
    }

    /**
     * Begin needs the energy of the next tick: 20 FE for synthesis with no chip, and 40 FE while
     * the Sequencer also sequences on a Hard Drive. With one FE less the reason is "No power".
     */
    public static void beginNeedsTheDrawOfTheNextTick(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    assertBeginNeeds(helper, sequencer, 20);
                    sequencer.cancelSynthesis();
                    sequencer.getEnergyStorage().setEnergy(FULL_BUFFER_FE);
                    sequencer.setItem(
                            SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                sequencer.isActive() && sequencer.powerDraw() == 20,
                                "the Sequencer does not sequence"))
                .thenExecute(() -> assertBeginNeeds(helper, sequencer, 40))
                .thenSucceed();
    }

    /**
     * With a synthesis draw of 10,000 FE in the config, which is more than the buffer holds, Begin
     * needs a full buffer, and the first tick of the run takes all of it.
     */
    public static void aDrawAboveTheBufferNeedsAFullBuffer(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    helper.assertValueEqual(
                            sequencer.calculateEnergyConsumption(), 10_000, "the configured draw");
                    assertBeginNeeds(helper, sequencer, FULL_BUFFER_FE);
                })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertProgress(helper, sequencer, 1);
                            assertEnergy(helper, sequencer, 0);
                        })
                .thenSucceed();
    }

    /**
     * An idle Sequencer with an empty buffer says "No power". When a generator fills the buffer,
     * the reason goes, with no change of a slot between the two.
     */
    public static void anIdleMachineLosesItsNoPowerReasonWhenTheBufferFills(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> sequencer.getEnergyStorage().setEnergy(0))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertBlock(helper, sequencer, SynthesisBlock.NO_POWER);
                            helper.assertTrue(!sequencer.canSynth(), "can start with no energy");
                            MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER);
                        })
                .thenWaitUntil(() -> assertBlock(helper, sequencer, SynthesisBlock.NONE))
                .thenExecute(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenSucceed();
    }

    /** Checks that Begin refuses one FE less than {@code drawFe}, and starts with it. */
    private static void assertBeginNeeds(
            GameTestHelper helper, SequencerBlockEntity sequencer, int drawFe) {
        sequencer.getEnergyStorage().setEnergy(drawFe - 1);
        assertBlock(helper, sequencer, SynthesisBlock.NO_POWER);
        helper.assertTrue(
                !sequencer.beginSynthesis(null) && !sequencer.isSynthesizing(),
                "Begin started with " + (drawFe - 1) + " FE");
        sequencer.getEnergyStorage().setEnergy(drawFe);
        assertBlock(helper, sequencer, SynthesisBlock.NONE);
        assertBegins(helper, sequencer);
    }

    /**
     * Cancel at 57 % of a run with no chip takes 285 mB of water and 4 of each matter. The syringe
     * and the drive stay, and nothing is made.
     */
    public static void cancelAtFiftySevenPercentTakes285MilliBucketsAndFourOfEach(
            GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        whenReadySave(helper, machine[0], ready)
                .thenExecute(() -> {
                    machine[0] = loadRun(helper, ready[0], FIFTY_SEVEN_PERCENT_TICKS);
                    assertProgress(helper, machine[0], FIFTY_SEVEN_PERCENT_TICKS);
                    cancelAndCheck(helper, machine[0], 715, 12);
                })
                .thenExecuteAfter(RULES_TICKS, () -> assertCancelled(helper, machine[0], 715, 12))
                .thenSucceed();
    }

    /** Cancel still takes 57 % after a change from 6840 base ticks to 1368 diamond ticks. */
    public static void aChipSwapBeforeCancelChangesTheUsedShare(GameTestHelper helper) {
        SequencerBlockEntity rigged = placeWithGenerator(helper, MASTER);
        CompoundTag[] ready = new CompoundTag[1];
        whenReadySave(helper, rigged, ready)
                .thenExecute(() -> {
                    SequencerBlockEntity loaded =
                            loadRun(helper, ready[0], FIFTY_SEVEN_PERCENT_TICKS);
                    assertShown(helper, loaded, 715, 12, "at 57 %");
                    loaded.setItem(
                            SequencerMachine.SLOT_CHIP,
                            new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
                    assertProgress(helper, loaded, 1368);
                    assertShown(helper, loaded, 715, 12, "with the diamond chip");
                    cancelAndCheck(helper, loaded, 715, 12);
                })
                .thenSucceed();
    }

    private static void cancelAndCheck(
            GameTestHelper helper, SequencerBlockEntity sequencer, int waterMb, int matter) {
        assertSwitch(helper, sequencer, true);
        assertStored(helper, sequencer, 1_000, 16, "before the Cancel");
        ItemStack driveBefore = sequencer.getItem(SequencerMachine.SLOT_STORAGE).copy();

        sequencer.cancelSynthesis();

        assertCancelled(helper, sequencer, waterMb, matter);
        helper.assertTrue(
                ItemStack.matches(sequencer.getItem(SequencerMachine.SLOT_STORAGE), driveBefore),
                "the Cancel changed the drive");
    }

    private static void assertCancelled(
            GameTestHelper helper, SequencerBlockEntity sequencer, int waterMb, int matter) {
        assertSwitch(helper, sequencer, false);
        assertProgress(helper, sequencer, 0);
        assertStored(helper, sequencer, waterMb, matter, "after the Cancel");
        assertShown(helper, sequencer, waterMb, matter, "after the Cancel");
        assertEmbryosLeft(helper, sequencer, 1);
        assertOutputEmpty(helper, sequencer);
    }

    /**
     * An item in the output slot holds a run one tick before its end: the item, the stores and the
     * ticks stay, with {@code OUTPUT_FULL}. With the slot empty the run ends with one syringe and
     * one use.
     */
    public static void aFullOutputSlotHoldsTheRunAndKeepsTheOldResult(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper, MASTER);
        ItemStack old = SequencerMachine.rigSample();
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecuteAfter(
                        9,
                        () -> sequencer.setItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, old.copy()))
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertProgress(helper, sequencer, 9);
                            assertBlock(helper, sequencer, SynthesisBlock.OUTPUT_FULL);
                            assertIssue(helper, sequencer, MachineIssue.OUTPUT_FULL, true);
                            ItemStack kept =
                                    sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
                            helper.assertTrue(
                                    ItemStack.matches(kept, old),
                                    "the held run changed the output slot to " + kept);
                            assertEmbryosLeft(helper, sequencer, 1);
                            assertStored(helper, sequencer, 1_000, 16, "while the run holds");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_SYNTHESIS_OUTPUT, ItemStack.EMPTY);
                        })
                .thenWaitUntil(() -> assertSwitch(helper, sequencer, false))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertDinoEmbryo(helper, sequencer);
                            assertEmbryosLeft(helper, sequencer, 0);
                            assertStored(helper, sequencer, 500, 8, "after the held run");
                            assertIssue(helper, sequencer, MachineIssue.OUTPUT_FULL, false);
                        })
                .thenSucceed();
    }

    /** With no power a run stands still with its ticks and its levels, and then goes on. */
    public static void aRunWithNoPowerKeepsItsTicksAndItsLevels(GameTestHelper helper) {
        holdsAndGoesOn(
                helper,
                machine -> {
                    helper.setBlock(MASTER.east(), Blocks.AIR.defaultBlockState());
                    machine.getEnergyStorage().setEnergy(0);
                },
                SynthesisBlock.NO_POWER,
                MachineIssue.NO_POWER,
                machine -> MachineFrameworkGameTests.placeCreativeGenerator(helper, MASTER));
    }

    /** With its syringe taken out a run stands still, with {@code NO_INPUT}, and then goes on. */
    public static void aRemovedSyringeHoldsTheRunWithNoInput(GameTestHelper helper) {
        holdsAndGoesOn(
                helper,
                machine -> {
                    ItemStack taken = machine.removeItem(SequencerMachine.SLOT_EMBRYO_INPUT, 1);
                    helper.assertTrue(
                            ItemStack.matches(taken, SequencerGameTests.birdEmbryos(1)),
                            "the player took out " + taken);
                },
                SynthesisBlock.EMBRYO,
                MachineIssue.NO_INPUT,
                machine ->
                        machine.setItem(
                                SequencerMachine.SLOT_EMBRYO_INPUT,
                                SequencerGameTests.birdEmbryos(1)));
    }

    /**
     * A run at 57 % that {@code stop} stops keeps its ticks and its levels, with the reason and the
     * issue, and goes on from there after {@code start}.
     */
    private static void holdsAndGoesOn(
            GameTestHelper helper,
            Consumer<SequencerBlockEntity> stop,
            SynthesisBlock reason,
            MachineIssue issue,
            Consumer<SequencerBlockEntity> start) {
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        int heldTicks = FIFTY_SEVEN_PERCENT_TICKS + RULES_TICKS;
        whenReadySave(helper, machine[0], ready)
                .thenExecute(
                        () -> machine[0] = loadRun(helper, ready[0], FIFTY_SEVEN_PERCENT_TICKS))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertProgress(helper, machine[0], heldTicks);
                            assertBlock(helper, machine[0], SynthesisBlock.NONE);
                            assertIssue(helper, machine[0], issue, false);
                            stop.accept(machine[0]);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            assertProgress(helper, machine[0], heldTicks);
                            assertSwitch(helper, machine[0], true);
                            assertBlock(helper, machine[0], reason);
                            assertIssue(helper, machine[0], issue, true);
                            assertStored(helper, machine[0], 1_000, 16, "while the run stands");
                            assertShown(helper, machine[0], 715, 12, "while the run stands");
                            start.accept(machine[0]);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                progress(machine[0]) > heldTicks,
                                "the run does not go on; "
                                        + SequencerGameTests.readings(machine[0])))
                .thenExecute(() -> {
                    assertBlock(helper, machine[0], SynthesisBlock.NONE);
                    assertIssue(helper, machine[0], issue, false);
                })
                .thenSucceed();
    }

    /** A swap at 11,960 of 12,000 ticks leaves eight diamond ticks and costs one use. */
    public static void aSwappedChipKeepsTheTicksAndTheRunStillTakesOneUse(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        whenReadySave(helper, machine[0], ready)
                .thenExecute(() -> machine[0] = loadRun(helper, ready[0], 11_958))
                .thenExecuteAfter(
                        2,
                        () -> {
                            machine[0].setItem(
                                    SequencerMachine.SLOT_CHIP,
                                    new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
                            assertProgress(helper, machine[0], 2_392);
                        })
                .thenExecuteAfter(
                        7,
                        () -> {
                            assertProgress(helper, machine[0], 2_399);
                            assertOutputEmpty(helper, machine[0]);
                            assertStored(helper, machine[0], 1_000, 16, "before the last tick");
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            assertDinoEmbryo(helper, machine[0]);
                            assertEmbryosLeft(helper, machine[0], 0);
                            assertStored(helper, machine[0], 500, 8, "after the run");
                        })
                .thenSucceed();
    }

    /** A quarter run shows 600 diamond ticks and needs eight more ticks on the dev chip. */
    public static void synthesisAt25PercentNeeds75PercentOfTheNewTime(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        whenReadySave(helper, machine[0], ready)
                .thenExecute(() -> {
                    machine[0] = loadRun(helper, ready[0], 3000);
                    machine[0].setItem(SequencerMachine.SLOT_CHIP, chipsByTier().get(3));
                    assertProgress(helper, machine[0], 600);
                    putDevChip(machine[0]);
                    assertProgress(helper, machine[0], 3);
                })
                .thenExecuteAfter(7, () -> assertOutputEmpty(helper, machine[0]))
                .thenExecuteAfter(1, () -> assertDinoEmbryo(helper, machine[0]))
                .thenSucceed();
    }

    /** A save after 49 swaps keeps the fraction of a diamond tick that two base ticks bought. */
    public static void aHundredSynthesisChipSwapsAndASaveKeepOnlyPaidWork(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {SequencerGameTests.placeAssembled(helper, MASTER)};
        SequencerMachine.rigSynthesis(machine[0]);
        SequencerGameTests.beginWhenReady(helper, machine[0])
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertProgress(helper, machine[0], 2);
                            swapChips(machine[0], 0, 49);
                            assertProgress(helper, machine[0], 0);
                            machine[0] = load(helper, save(helper, machine[0]));
                        })
                .thenExecuteAfter(
                        2,
                        () -> {
                            swapChips(machine[0], 49, 100);
                            assertProgress(helper, machine[0], 12);
                            assertEnergy(helper, machine[0], 1000 - 2 * 20 - 2 * 115);
                            assertOutputEmpty(helper, machine[0]);
                        })
                .thenSucceed();
    }

    private static void swapChips(SequencerBlockEntity machine, int from, int to) {
        var chips = chipsByTier();
        for (int swap = from; swap < to; swap++) {
            machine.setItem(SequencerMachine.SLOT_CHIP, chips.get(swap % 2 == 0 ? 3 : 0));
        }
    }

    /** A different drive starts sequencing again even when synthesis on the same machine runs. */
    public static void aChangedDriveStillRestartsSequencing(GameTestHelper helper) {
        var sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        var task = sequencer.tasks().get(SequencerMachine.SEQUENCE_TASK);
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecute(() ->
                        sequencer.setItem(
                                SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample()))
                .thenExecuteAfter(
                        2,
                        () -> {
                            helper.assertValueEqual(task.progressTicks(), 2, "Hard Drive ticks");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_STORAGE,
                                    new ItemStack(ItemInit.SSD.get()));
                            helper.assertValueEqual(task.progressTicks(), 0, "changed drive");
                            assertProgress(helper, sequencer, 2);
                        })
                .thenExecuteAfter(
                        1, () -> helper.assertValueEqual(task.progressTicks(), 1, "first SSD tick"))
                .thenSucceed();
    }

    /**
     * With its Netherite Tank taken out in the middle of a run, the Sequencer keeps 3,000 mB and 48
     * of each matter, above its new limits. The run ends and takes 500 mB and 8 of each, as ever.
     */
    public static void aRemovedTankKeepsTheLevelsAndThePriceOfTheRun(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithDevChip(helper, MASTER)};
        machine[0].setItem(
                SequencerMachine.SLOT_TANK, new ItemStack(ItemInit.NETHERITE_TANK_UPGRADE.get()));
        CompoundTag[] ready = new CompoundTag[1];
        whenReadySave(helper, machine[0], ready)
                .thenExecute(() -> {
                    machine[0] = load(helper, withLevels(ready[0], 3_000, 48));
                    assertBegins(helper, machine[0]);
                })
                .thenExecuteAfter(
                        3,
                        () -> {
                            machine[0].setItem(SequencerMachine.SLOT_TANK, ItemStack.EMPTY);
                            assertLimits(helper, machine[0], 1_000, 16);
                        })
                .thenExecuteAfter(
                        3, () -> assertStored(helper, machine[0], 3_000, 48, "with no tank"))
                .thenWaitUntil(() -> assertSwitch(helper, machine[0], false))
                .thenExecute(() -> {
                    assertDinoEmbryo(helper, machine[0]);
                    assertStored(helper, machine[0], 2_500, 40, "after the run");
                })
                .thenSucceed();
    }

    /**
     * A water bucket empties when 500 mB or more fit, and the rest of it is lost. With room for 499
     * mB it waits with all its water.
     */
    public static void aBucketEmptiesWhenHalfABucketFitsAndWaitsWhenLessFits(
            GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        GameTestSequence sequence = whenReadySave(helper, machine[0], ready);
        for (int roomMb : new int[] {499, 500, 999, 1_000}) {
            boolean waits = roomMb == 499;
            int levelMb = 1_000 - roomMb;
            sequence.thenExecute(
                            () -> {
                                machine[0] = load(helper, withLevels(ready[0], levelMb, 0));
                                putWaterBucket(machine[0]);
                            })
                    .thenExecuteAfter(
                            RULES_TICKS,
                            () -> {
                                String when = "with room for " + roomMb + " mB";
                                assertStored(helper, machine[0], waits ? levelMb : 1_000, 0, when);
                                assertBucket(helper, machine[0], waits);
                            });
        }
        sequence.thenSucceed();
    }

    /** A water bucket that waits at a full tank goes in when an Iron Tank makes room for half. */
    public static void aBucketThatWaitedGoesInWhenABiggerTankComes(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithGenerator(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> putWaterBucket(sequencer))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertStored(helper, sequencer, 1_000, 16, "with no tank");
                            assertBucket(helper, sequencer, true);
                            sequencer.setItem(
                                    SequencerMachine.SLOT_TANK,
                                    new ItemStack(ItemInit.IRON_TANK_UPGRADE.get()));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertStored(helper, sequencer, 1_500, 16, "with the iron tank");
                            assertBucket(helper, sequencer, false);
                        })
                .thenSucceed();
    }

    /**
     * A Gold Tank taken out leaves 1,200 mB and 20 of each matter, above the limits with no tank. A
     * water bucket and 5 sugar that go into their slots in the same tick wait there. With the tank
     * back they go in.
     */
    public static void aTakenOutTankStopsTheIntakeAtOnce(GameTestHelper helper) {
        ItemStack gold = new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get());
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        machine[0].setItem(SequencerMachine.SLOT_TANK, gold.copy());
        CompoundTag[] ready = new CompoundTag[1];
        whenReadySave(helper, machine[0], ready)
                .thenExecute(() -> {
                    machine[0] = load(helper, withLevels(ready[0], 1_200, 20));
                    machine[0].setItem(SequencerMachine.SLOT_TANK, ItemStack.EMPTY);
                    putWaterBucket(machine[0]);
                    machine[0].setItem(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, 5));
                })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertStored(helper, machine[0], 1_200, 20, "with no tank");
                            assertBucket(helper, machine[0], true);
                            assertCount(helper, machine[0], SequencerMachine.SLOT_SUGAR, 5);
                            machine[0].setItem(SequencerMachine.SLOT_TANK, gold.copy());
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            String when = "with the gold tank back";
                            assertStoredLevel(helper, machine[0], WATER_KEY, 2_000, when);
                            assertStoredLevel(helper, machine[0], SUGAR_KEY, 25, when);
                            assertBucket(helper, machine[0], false);
                            assertCount(helper, machine[0], SequencerMachine.SLOT_SUGAR, 0);
                        })
                .thenSucceed();
    }

    /**
     * A hopper below the Sequencer leaves a water bucket that waits, and takes the empty bucket
     * once the water is in.
     */
    public static void aHopperTakesTheEmptyBucketAndNeverAWaterBucket(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithGenerator(helper, MASTER);
        HopperBlockEntity[] hopper = new HopperBlockEntity[1];
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    putWaterBucket(sequencer);
                    // In the floor layer, pointing at a floor block, it keeps what it pulls.
                    hopper[0] =
                            MachineFrameworkGameTests.placeHopper(
                                    helper, MASTER.below(), Direction.NORTH);
                })
                .thenExecuteAfter(
                        HOPPER_TICKS,
                        () -> {
                            assertBucket(helper, sequencer, true);
                            helper.assertTrue(hopper[0].isEmpty(), "the hopper took an item");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_TANK,
                                    new ItemStack(ItemInit.IRON_TANK_UPGRADE.get()));
                        })
                .thenWaitUntil(() ->
                        helper.assertValueEqual(
                                hopper[0].countItem(Items.BUCKET), 1, "buckets in the hopper"))
                .thenExecute(() -> {
                    assertCount(helper, sequencer, SequencerMachine.SLOT_WATER, 0);
                    assertStored(helper, sequencer, 1_500, 16, "after the bucket");
                })
                .thenSucceed();
    }

    /**
     * Three water buckets that stack, as a data pack can make them, go in one at a time. With a
     * full tank a hopper puts one into the slot and keeps two. With room for it only that one
     * empties. A stack of three from an older save waits with all its buckets.
     */
    public static void aStackOfWaterBucketsLosesNoBucket(GameTestHelper helper) {
        ItemStack buckets = new ItemStack(Items.WATER_BUCKET, 3);
        buckets.set(DataComponents.MAX_STACK_SIZE, 16);
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        HopperBlockEntity[] hopper = new HopperBlockEntity[1];
        whenReadySave(helper, machine[0], ready)
                .thenExecute(() -> {
                    machine[0].setItem(SequencerMachine.SLOT_WATER, ItemStack.EMPTY);
                    hopper[0] =
                            MachineFrameworkGameTests.placeHopper(
                                    helper, MASTER.above(2), Direction.DOWN);
                    hopper[0].setItem(0, buckets.copy());
                })
                .thenExecuteAfter(
                        HOPPER_TICKS,
                        () -> {
                            assertStored(helper, machine[0], 1_000, 16, "with a full tank");
                            assertWaterBuckets(helper, machine[0], 1, hopper[0], 2);
                            machine[0].setItem(
                                    SequencerMachine.SLOT_TANK,
                                    new ItemStack(ItemInit.IRON_TANK_UPGRADE.get()));
                        })
                .thenExecuteAfter(
                        HOPPER_TICKS,
                        () -> {
                            assertStored(helper, machine[0], 1_500, 16, "with the iron tank");
                            assertBucket(helper, machine[0], false);
                            assertWaterBuckets(helper, machine[0], 0, hopper[0], 2);

                            CompoundTag empty = withLevels(ready[0], 0, 0);
                            machine[0] = load(helper, empty);
                            machine[0].setItem(
                                    SequencerMachine.SLOT_WATER, buckets.copyWithCount(1));
                            machine[0].getItem(SequencerMachine.SLOT_WATER).grow(2);
                            machine[0] = load(helper, save(helper, machine[0]));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertStored(helper, machine[0], 0, 0, "with the old stack");
                            assertWaterBuckets(helper, machine[0], 3, hopper[0], 2);
                        })
                .thenSucceed();
    }

    private static void assertWaterBuckets(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int inSlot,
            HopperBlockEntity hopper,
            int inHopper) {
        ItemStack slot = sequencer.getItem(SequencerMachine.SLOT_WATER);
        helper.assertValueEqual(
                slot.is(Items.WATER_BUCKET) ? slot.getCount() : 0,
                inSlot,
                "water buckets in the slot");
        helper.assertValueEqual(
                hopper.countItem(Items.WATER_BUCKET), inHopper, "water buckets in the hopper");
    }

    /**
     * A bone block counts as 9 bone meal and goes in whole: at a level of 8 of 16 it waits, at a
     * level of 7 it goes in, and of two blocks only one fits into an empty store.
     */
    public static void aBoneBlockCountsNineAndWaitsUntilNineFit(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithGenerator(helper, MASTER);
        helper.assertTrue(
                sequencer.canPlaceItem(
                        SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_BLOCK)),
                "the bone matter slot refuses a bone block");
        CompoundTag[] ready = new CompoundTag[1];
        GameTestSequence sequence = whenReadySave(helper, sequencer, ready);
        intakeBoneBlocks(helper, sequence, ready, new BoneCase(8, 1, 8, 1));
        intakeBoneBlocks(helper, sequence, ready, new BoneCase(7, 1, 16, 0));
        intakeBoneBlocks(helper, sequence, ready, new BoneCase(0, 2, 9, 1));
        sequence.thenSucceed();
    }

    /** The bone matter level and the bone blocks in the slot, before and after the intake. */
    private record BoneCase(int level, int blocks, int levelAfter, int blocksAfter) {}

    private static void intakeBoneBlocks(
            GameTestHelper helper, GameTestSequence sequence, CompoundTag[] ready, BoneCase bones) {
        SequencerBlockEntity[] machine = new SequencerBlockEntity[1];
        sequence.thenExecute(
                        () -> {
                            machine[0] = load(helper, withLevels(ready[0], 0, bones.level()));
                            machine[0].setItem(
                                    SequencerMachine.SLOT_BONE_MATTER,
                                    new ItemStack(Items.BONE_BLOCK, bones.blocks()));
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertStoredLevel(
                                    helper,
                                    machine[0],
                                    BONE_MATTER_KEY,
                                    bones.levelAfter(),
                                    "in " + bones);
                            assertCount(
                                    helper,
                                    machine[0],
                                    SequencerMachine.SLOT_BONE_MATTER,
                                    bones.blocksAfter());
                        });
    }

    /** Wheat, a sapling and leaves each go into the plant matter slot and count 1. */
    public static void wheatASaplingAndLeavesCountAsPlantMatter(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        GameTestSequence sequence =
                whenReadySave(helper, machine[0], ready)
                        .thenExecute(() -> machine[0] = load(helper, withLevels(ready[0], 0, 0)));
        int level = 0;
        for (Item plant : List.of(Items.WHEAT, Items.OAK_SAPLING, Items.OAK_LEAVES)) {
            level++;
            int levelAfter = level;
            sequence.thenExecute(
                            () -> {
                                ItemStack stack = new ItemStack(plant);
                                helper.assertTrue(
                                        machine[0].canPlaceItem(
                                                SequencerMachine.SLOT_PLANT_MATTER, stack),
                                        "the plant matter slot refuses " + plant);
                                machine[0].setItem(SequencerMachine.SLOT_PLANT_MATTER, stack);
                            })
                    .thenExecuteAfter(
                            RULES_TICKS,
                            () -> {
                                assertStoredLevel(
                                        helper,
                                        machine[0],
                                        PLANT_MATTER_KEY,
                                        levelAfter,
                                        "after " + plant);
                                assertCount(
                                        helper, machine[0], SequencerMachine.SLOT_PLANT_MATTER, 0);
                            });
        }
        sequence.thenSucceed();
    }

    /**
     * The tank upgrades hold 1, 1.5, 2, 2.5 and 3 buckets of water and 16, 24, 32, 40 and 48 of
     * each matter. A pipe and full stacks fill the Sequencer up to exactly that.
     */
    public static void eachTankTierHoldsItsBucketsAndItsMatter(GameTestHelper helper) {
        List<ItemStack> tanks =
                List.of(
                        ItemStack.EMPTY,
                        new ItemStack(ItemInit.IRON_TANK_UPGRADE.get()),
                        new ItemStack(ItemInit.GOLD_TANK_UPGRADE.get()),
                        new ItemStack(ItemInit.DIAMOND_TANK_UPGRADE.get()),
                        new ItemStack(ItemInit.NETHERITE_TANK_UPGRADE.get()));
        int[] waterMb = {1_000, 1_500, 2_000, 2_500, 3_000};
        int[] matter = {16, 24, 32, 40, 48};
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        CompoundTag[] ready = new CompoundTag[1];
        GameTestSequence sequence = whenReadySave(helper, machine[0], ready);
        for (int tier = 0; tier < tanks.size(); tier++) {
            ItemStack tank = tanks.get(tier);
            int limitMb = waterMb[tier];
            int limit = matter[tier];
            sequence.thenExecute(
                            () -> {
                                machine[0] = load(helper, withLevels(ready[0], 0, 0));
                                machine[0].setItem(SequencerMachine.SLOT_TANK, tank);
                                assertLimits(helper, machine[0], limitMb, limit);
                                helper.assertValueEqual(
                                        machine[0]
                                                .getFluidTank()
                                                .fill(0, Fluids.WATER, 10_000, false),
                                        limitMb,
                                        "mB that a pipe puts in with " + tank);
                                putFullMatterStacks(machine[0]);
                            })
                    .thenExecuteAfter(
                            RULES_TICKS,
                            () -> {
                                assertStored(helper, machine[0], limitMb, limit, "with " + tank);
                                assertCount(
                                        helper,
                                        machine[0],
                                        SequencerMachine.SLOT_SUGAR,
                                        64 - limit);
                            });
        }
        sequence.thenSucceed();
    }

    /**
     * A run draws 20 FE per tick with no chip, 30 with an iron, 55 with a gold and 115 with a
     * diamond chip. An idle Sequencer, and one whose run waits for a syringe, draw nothing.
     */
    public static void eachChipTierDrawsItsFeAndOnlyWhileTheRunGoesOn(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        GameTestSequence sequence =
                helper.startSequence()
                        .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer));
        List<ItemStack> chips = chipsByTier();
        int[] drawFe = {20, 30, 55, 115};
        for (int tier = 0; tier < chips.size(); tier++) {
            ItemStack chip = chips.get(tier);
            int draw = drawFe[tier];
            int leftFe = FULL_BUFFER_FE - 2 * draw;
            sequence.thenExecute(
                            () -> {
                                sequencer.setItem(SequencerMachine.SLOT_CHIP, chip);
                                sequencer.getEnergyStorage().setEnergy(FULL_BUFFER_FE);
                            })
                    .thenExecuteAfter(
                            RULES_TICKS,
                            () -> {
                                assertDraw(helper, sequencer, 0, FULL_BUFFER_FE, "idle");
                                assertBegins(helper, sequencer);
                            })
                    .thenExecuteAfter(
                            2,
                            () -> {
                                assertDraw(helper, sequencer, draw, leftFe, "with " + chip);
                                sequencer.removeItem(SequencerMachine.SLOT_EMBRYO_INPUT, 1);
                            })
                    .thenExecuteAfter(
                            RULES_TICKS,
                            () -> {
                                assertBlock(helper, sequencer, SynthesisBlock.EMBRYO);
                                assertDraw(helper, sequencer, 0, leftFe, "while the run waits");
                                sequencer.setItem(
                                        SequencerMachine.SLOT_EMBRYO_INPUT,
                                        SequencerGameTests.birdEmbryos(1));
                                sequencer.cancelSynthesis();
                            });
        }
        sequence.thenSucceed();
    }

    /**
     * Sequencing and synthesis at once draw the sum of both: 40 FE per tick with a Hard Drive and
     * no chip, and 157 with an SSD (42) and a diamond chip (115).
     */
    public static void bothJobsDrawTheSum(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        SequencerGameTests.beginWhenReady(helper, sequencer)
                .thenExecute(() ->
                        sequencer.setItem(
                                SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample()))
                .thenExecuteAfter(
                        2,
                        () -> {
                            assertDraw(helper, sequencer, 40, 920, "with a Hard Drive, no chip");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_STORAGE,
                                    new ItemStack(ItemInit.SSD.get()));
                            sequencer.setItem(
                                    SequencerMachine.SLOT_CHIP,
                                    new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
                            sequencer.getEnergyStorage().setEnergy(FULL_BUFFER_FE);
                        })
                .thenExecuteAfter(
                        2,
                        () -> assertDraw(helper, sequencer, 157, 686, "with an SSD, diamond chip"))
                .thenSucceed();
    }

    private static void assertDraw(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int drawFe,
            int energyFe,
            String when) {
        helper.assertValueEqual(sequencer.powerDraw(), drawFe, "the draw " + when);
        helper.assertValueEqual(
                sequencer.getEnergyStorage().getEnergy(), energyFe, "the energy left " + when);
    }

    /**
     * A survival player breaks a Sequencer in the middle of a run, once at its master cell and once
     * at a part cell, with an item in each of the 11 slots. Every stack drops whole, with its
     * components and its count: the three bird Embryo Syringes, the finished syringe, the drive
     * with its DNA, the chip and the tank. The four parts drop too. The water and the matter in the
     * stores do not.
     */
    public static void aBrokenSequencerDropsEveryStackWithItsComponents(GameTestHelper helper) {
        List<SequencerBlockEntity> machines =
                List.of(placeWithDevChip(helper, MASTER), placeWithDevChip(helper, SECOND_MASTER));
        List<ItemStack> results = new ArrayList<>();
        for (SequencerBlockEntity sequencer : machines) {
            sequencer.setItem(
                    SequencerMachine.SLOT_EMBRYO_INPUT, SequencerGameTests.birdEmbryos(4));
        }
        helper.startSequence()
                .thenWaitUntil(() ->
                        machines.forEach(
                                sequencer -> SequencerGameTests.assertCanStart(helper, sequencer)))
                .thenExecute(() -> machines.forEach(sequencer -> assertBegins(helper, sequencer)))
                .thenWaitUntil(
                        () -> machines.forEach(sequencer -> assertSwitch(helper, sequencer, false)))
                .thenExecute(() -> {
                    for (SequencerBlockEntity sequencer : machines) {
                        assertDinoEmbryo(helper, sequencer);
                        results.add(
                                sequencer.removeItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, 1));
                        assertBegins(helper, sequencer);
                    }
                })
                .thenWaitUntil(() ->
                        machines.forEach(sequencer ->
                                helper.assertTrue(progress(sequencer) > 2, "no run in its middle")))
                .thenExecute(() -> {
                    fillEverySlot(machines.get(0), results.get(0));
                    fillEverySlot(machines.get(1), results.get(1));
                })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            breakAndCheck(helper, machines.get(0), MASTER);
                            breakAndCheck(helper, machines.get(1), SECOND_MASTER.above());
                        })
                .thenSucceed();
    }

    /**
     * Fills every other slot of a Sequencer in its second run. The result of the first run goes
     * back into the output slot, so the second one holds in its middle.
     */
    private static void fillEverySlot(SequencerBlockEntity sequencer, ItemStack result) {
        sequencer.setItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT, result);
        sequencer.setItem(
                SequencerMachine.SLOT_TANK, new ItemStack(ItemInit.IRON_TANK_UPGRADE.get()));
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        sequencer.setItem(
                SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, new ItemStack(ItemInit.SYRINGE.get(), 2));
        putFullMatterStacks(sequencer);
    }

    private static void breakAndCheck(
            GameTestHelper helper, SequencerBlockEntity sequencer, BlockPos cell) {
        assertSwitch(helper, sequencer, true);
        helper.assertTrue(progress(sequencer) > 0, "no run goes on before the break");
        assertEmbryosLeft(helper, sequencer, 3);
        List<ItemStack> expected = new ArrayList<>();
        for (int slot = 0; slot < SequencerMachine.SLOT_COUNT; slot++) {
            ItemStack stack = sequencer.getItem(slot);
            helper.assertTrue(!stack.isEmpty(), "slot " + slot + " is empty before the break");
            addMerged(expected, stack);
        }
        for (int part = 0; part < SequencerMachine.DEFINITION.parts().size(); part++) {
            addMerged(expected, new ItemStack(SequencerGameTests.partItem(part)));
        }

        MachineFrameworkGameTests.breakAs(helper, GameType.SURVIVAL, cell);

        helper.assertTrue(sequencer.isRemoved(), "the Sequencer still stands after the break");
        List<ItemEntity> items = helper.getEntities(EntityTypes.ITEM);
        List<ItemStack> dropped = new ArrayList<>();
        items.forEach(item -> addMerged(dropped, item.getItem()));
        items.forEach(Entity::discard);
        for (ItemStack stack : expected) {
            helper.assertTrue(
                    dropped.stream().anyMatch(drop -> ItemStack.matches(drop, stack)),
                    "a break at " + cell + " dropped " + dropped + ", with no " + stack);
        }
        helper.assertValueEqual(
                dropped.size(), expected.size(), "kinds of stacks in the drops " + dropped);
    }

    /** Adds a stack to the list, with one entry for each item and set of components. */
    private static void addMerged(List<ItemStack> stacks, ItemStack added) {
        for (ItemStack stack : stacks) {
            if (ItemStack.isSameItemSameComponents(stack, added)) {
                stack.grow(added.getCount());
                return;
            }
        }
        stacks.add(added.copy());
    }

    /**
     * A run from a save of before F1.6 has a plain test tube in the slot that now takes a bird
     * Embryo Syringe. It waits with its ticks and its levels, and the tube stays until the player
     * takes it out. With a syringe in, the run goes on.
     */
    public static void anOldRunWithATestTubeWaitsAndLosesNothing(GameTestHelper helper) {
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        SequencerBlockEntity[] machine = {placeWithGenerator(helper, MASTER)};
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, machine[0]))
                .thenExecute(() -> {
                    machine[0].setItem(SequencerMachine.SLOT_EMBRYO_INPUT, tube.copy());
                    machine[0] = loadRun(helper, save(helper, machine[0]), 5_000);
                })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertProgress(helper, machine[0], 5_000);
                            assertSwitch(helper, machine[0], true);
                            assertBlock(helper, machine[0], SynthesisBlock.EMBRYO);
                            assertIssue(helper, machine[0], MachineIssue.NO_INPUT, true);
                            assertStored(helper, machine[0], 1_000, 16, "while the old run waits");
                            ItemStack taken =
                                    machine[0].removeItem(SequencerMachine.SLOT_EMBRYO_INPUT, 1);
                            helper.assertTrue(
                                    ItemStack.matches(taken, tube), "the old tube became " + taken);
                            machine[0].setItem(
                                    SequencerMachine.SLOT_EMBRYO_INPUT,
                                    SequencerGameTests.birdEmbryos(1));
                        })
                .thenExecuteAfter(3, () -> assertProgress(helper, machine[0], 5_003))
                .thenSucceed();
    }

    /**
     * A save with 5,000 mB of water, more than any tank holds now, loads before the block entity
     * has a level, on a finished Sequencer and on one with only its base. The level stays, and a
     * pipe puts nothing in.
     */
    public static void aWaterLevelAboveTheNewLimitLoadsAndStays(GameTestHelper helper) {
        SequencerBlockEntity finished = placeWithGenerator(helper, MASTER);
        SequencerBlockEntity halfBuilt = SequencerGameTests.placeBaseOnly(helper, SECOND_MASTER);
        List<SequencerBlockEntity> loaded = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, finished))
                .thenExecute(() -> {
                    for (SequencerBlockEntity sequencer : List.of(finished, halfBuilt)) {
                        CompoundTag old = save(helper, sequencer);
                        old.putInt(WATER_KEY, 5_000);
                        loaded.add(load(helper, old));
                    }
                })
                .thenExecuteAfter(
                        5, () -> loaded.forEach(sequencer -> assertKeeps5000Mb(helper, sequencer)))
                .thenSucceed();
    }

    private static void assertKeeps5000Mb(GameTestHelper helper, SequencerBlockEntity sequencer) {
        assertStoredLevel(helper, sequencer, WATER_KEY, 5_000, "of an old world");
        helper.assertValueEqual(
                value(sequencer, SequencerBlockEntity.DATA_WATER_LEVEL),
                5_000,
                "the water level that the menu sends");
        helper.assertValueEqual(
                sequencer.getFluidTank().fill(0, Fluids.WATER, 1_000, false),
                0,
                "mB that a pipe puts in above the limit");
    }

    /**
     * The server sends to a player with the open screen what one run uses (500 mB and 8 of each
     * matter), why Begin cannot start, and how many runs ended. The packets carry them as the
     * values 16 to 21 of the menu: 5 values of the framework come first.
     */
    public static void theMenuSendsTheUsesTheReasonAndTheDoneCount(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper, MASTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    Services.PLATFORM.openMenu(player, sequencer, sequencer.getBlockPos());
                    assertSent(helper, player, 16, 500, "water of one run");
                    assertSent(helper, player, 17, 8, "sugar of one run");
                    assertSent(helper, player, 18, 8, "bone matter of one run");
                    assertSent(helper, player, 19, 8, "plant matter of one run");
                    assertSent(helper, player, 20, SynthesisBlock.NONE.id(), "reason, ready");
                    assertSent(helper, player, 21, 0, "finished runs");
                    assertSent(helper, player, 22, NOT_SENT, "value after the last one");
                    sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, ItemStack.EMPTY);
                })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertSent(
                                    helper,
                                    player,
                                    20,
                                    SynthesisBlock.EMBRYO.id(),
                                    "reason with no syringe");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_EMBRYO_INPUT,
                                    SequencerGameTests.birdEmbryos(1));
                            assertBegins(helper, sequencer);
                        })
                .thenWaitUntil(() -> assertSwitch(helper, sequencer, false))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertSent(
                                    helper,
                                    player,
                                    20,
                                    SynthesisBlock.OUTPUT_FULL.id(),
                                    "reason after the run");
                            assertSent(helper, player, 21, 1, "finished runs after the run");
                        })
                .thenSucceed();
    }

    /**
     * Lets the open menu send its changes, then checks the last value that a packet to the player
     * carried under this index.
     */
    private static void assertSent(
            GameTestHelper helper, ServerPlayer player, int index, int expected, String what) {
        player.containerMenu.broadcastChanges();
        int last = NOT_SENT;
        for (Packet<?> packet :
                ((MachineFrameworkGameTests.RecordingPacketListener) player.connection).sent()) {
            if (packet instanceof ClientboundContainerSetDataPacket data
                    && data.getContainerId() == player.containerMenu.containerId
                    && data.getId() == index) {
                last = data.getValue();
            }
        }
        helper.assertValueEqual(last, expected, "menu value " + index + ", " + what);
    }

    /** Cancel is the menu button 106: it ends a run, and on an idle Sequencer it starts none. */
    public static void cancelSynthIsItsOwnButton(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithGenerator(helper, MASTER);
        ServerPlayer player = MachineFrameworkGameTests.makeMenuPlayer(helper, MASTER);
        SequencerMenu menu = new SequencerMenu(1, player.getInventory(), sequencer);
        int cancel = SequencerMenu.MenuButton.CANCEL_SYNTH.getId();
        helper.assertValueEqual(cancel, 106, "the id of the Cancel button");
        helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    helper.assertTrue(menu.clickMenuButton(player, cancel), "the menu refuses it");
                    assertSwitch(helper, sequencer, false);
                    assertBegins(helper, sequencer);
                })
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertProgress(helper, sequencer, 5);
                            menu.clickMenuButton(player, cancel);
                            assertSwitch(helper, sequencer, false);
                            assertProgress(helper, sequencer, 0);
                            assertEmbryosLeft(helper, sequencer, 1);
                        })
                .thenSucceed();
    }

    /** Places a Sequencer that can start a run at its next tick, beside a Creative Generator. */
    private static SequencerBlockEntity placeWithGenerator(GameTestHelper helper, BlockPos master) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, master);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, master);
        SequencerMachine.rigSynthesis(sequencer);
        return sequencer;
    }

    /** As {@link #placeWithGenerator}, with the dev chip: a run takes 10 ticks. */
    private static SequencerBlockEntity placeWithDevChip(GameTestHelper helper, BlockPos master) {
        SequencerBlockEntity sequencer = placeWithGenerator(helper, master);
        putDevChip(sequencer);
        return sequencer;
    }

    private static void putDevChip(SequencerBlockEntity sequencer) {
        sequencer.setItem(
                SequencerMachine.SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
    }

    private static void putWaterBucket(SequencerBlockEntity sequencer) {
        sequencer.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
    }

    /** Puts a stack of 64 into each matter slot: more than any tank takes. */
    private static void putFullMatterStacks(SequencerBlockEntity sequencer) {
        sequencer.setItem(SequencerMachine.SLOT_BONE_MATTER, new ItemStack(Items.BONE_MEAL, 64));
        sequencer.setItem(SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, 64));
        sequencer.setItem(SequencerMachine.SLOT_PLANT_MATTER, new ItemStack(Items.OAK_LEAVES, 64));
    }

    /** No chip, then the iron, the gold and the diamond chip. */
    private static List<ItemStack> chipsByTier() {
        return List.of(
                ItemStack.EMPTY,
                new ItemStack(ItemInit.IRON_COMPUTER_CHIP.get()),
                new ItemStack(ItemInit.GOLD_COMPUTER_CHIP.get()),
                new ItemStack(ItemInit.DIAMOND_COMPUTER_CHIP.get()));
    }

    /** Waits until the Sequencer can start, then keeps its save in {@code ready[0]}. */
    private static GameTestSequence whenReadySave(
            GameTestHelper helper, SequencerBlockEntity sequencer, CompoundTag[] ready) {
        return helper.startSequence()
                .thenWaitUntil(() -> SequencerGameTests.assertCanStart(helper, sequencer))
                .thenExecute(() -> {
                    assertStored(helper, sequencer, 1_000, 16, "before the save");
                    ready[0] = save(helper, sequencer);
                });
    }

    private static CompoundTag save(GameTestHelper helper, SequencerBlockEntity sequencer) {
        return sequencer.saveWithFullMetadata(helper.getLevel().registryAccess());
    }

    /** Returns a copy of a save with other levels: {@code matter} of each matter. */
    private static CompoundTag withLevels(CompoundTag save, int waterMb, int matter) {
        CompoundTag changed = save.copy();
        changed.putInt(WATER_KEY, waterMb);
        changed.putInt(SUGAR_KEY, matter);
        changed.putInt(BONE_MATTER_KEY, matter);
        changed.putInt(PLANT_MATTER_KEY, matter);
        return changed;
    }

    /**
     * Loads a save with synthesis on at {@code ticks}. The run has no genome of its own, as one
     * from a save of before F1.6, so it takes the Edit data.
     */
    private static SequencerBlockEntity loadRun(
            GameTestHelper helper, CompoundTag save, int ticks) {
        CompoundTag changed = save.copy();
        changed.putBoolean(SWITCH_KEY, true);
        changed.putIntArray(PROGRESS_KEY, new int[] {0, ticks});
        return load(helper, changed);
    }

    /**
     * Loads a save into a new block entity, before it has a level, as a chunk does, and puts it in
     * the place of the one that was saved.
     */
    private static SequencerBlockEntity load(GameTestHelper helper, CompoundTag save) {
        ServerLevel level = helper.getLevel();
        BlockPos pos =
                new BlockPos(save.getIntOr("x", 0), save.getIntOr("y", 0), save.getIntOr("z", 0));
        BlockEntity loaded =
                BlockEntity.loadStatic(pos, level.getBlockState(pos), save, level.registryAccess());
        if (!(loaded instanceof SequencerBlockEntity sequencer)) {
            throw helper.assertionException(Component.literal("the save loaded as " + loaded));
        }
        level.setBlockEntity(sequencer);
        return sequencer;
    }

    private static int value(SequencerBlockEntity sequencer, int index) {
        return sequencer.sequencerData().get(index);
    }

    private static int progress(SequencerBlockEntity sequencer) {
        return sequencer.tasks().get(SequencerMachine.SYNTHESIS_TASK).progressTicks();
    }

    private static void assertProgress(
            GameTestHelper helper, SequencerBlockEntity sequencer, int ticks) {
        helper.assertValueEqual(progress(sequencer), ticks, "the ticks of the synthesis run");
    }

    private static void assertSwitch(
            GameTestHelper helper, SequencerBlockEntity sequencer, boolean on) {
        helper.assertValueEqual(sequencer.isSynthesizing(), on, "synthesis is switched on");
    }

    private static void assertBegins(GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertTrue(
                sequencer.beginSynthesis(null) && sequencer.isSynthesizing(),
                "Begin did not start; " + SequencerGameTests.readings(sequencer));
    }

    private static void assertBlock(
            GameTestHelper helper, SequencerBlockEntity sequencer, SynthesisBlock reason) {
        helper.assertValueEqual(sequencer.synthesisBlock(), reason, "the reason of the Sequencer");
    }

    private static void assertIssue(
            GameTestHelper helper, SequencerBlockEntity sequencer, MachineIssue issue, boolean on) {
        boolean isOn = (sequencer.issueMask() & (1 << issue.bit())) != 0;
        helper.assertValueEqual(isOn, on, "the issue " + issue + " is set");
    }

    private static void assertDone(
            GameTestHelper helper, SequencerBlockEntity sequencer, int runs) {
        helper.assertValueEqual(
                value(sequencer, SequencerBlockEntity.DATA_SYNTHESIS_DONE), runs, "finished runs");
    }

    private static void assertEnergy(
            GameTestHelper helper, SequencerBlockEntity sequencer, int energyFe) {
        helper.assertValueEqual(
                sequencer.getEnergyStorage().getEnergy(), energyFe, "the energy in the buffer");
    }

    /** Checks the levels that the Sequencer has, as its save writes them. */
    private static void assertStored(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int waterMb,
            int matter,
            String when) {
        assertStoredLevel(helper, sequencer, WATER_KEY, waterMb, when);
        assertStoredLevel(helper, sequencer, SUGAR_KEY, matter, when);
        assertStoredLevel(helper, sequencer, BONE_MATTER_KEY, matter, when);
        assertStoredLevel(helper, sequencer, PLANT_MATTER_KEY, matter, when);
    }

    private static void assertStoredLevel(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            String key,
            int level,
            String when) {
        helper.assertValueEqual(
                save(helper, sequencer).getIntOr(key, -1), level, key + " in the save " + when);
    }

    /** Checks the levels that the menu sends: the stored ones less the used share. */
    private static void assertShown(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int waterMb,
            int matter,
            String when) {
        ContainerData data = sequencer.sequencerData();
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_WATER_LEVEL), waterMb, "shown water " + when);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_SUGAR_LEVEL), matter, "shown sugar " + when);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_BONE_MATTER_LEVEL),
                matter,
                "shown bone matter " + when);
        helper.assertValueEqual(
                data.get(SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL),
                matter,
                "shown plant matter " + when);
    }

    private static void assertLimits(
            GameTestHelper helper, SequencerBlockEntity sequencer, int waterMb, int matter) {
        helper.assertValueEqual(
                value(sequencer, SequencerBlockEntity.DATA_MAX_WATER_LEVEL),
                waterMb,
                "the water limit");
        helper.assertValueEqual(
                value(sequencer, SequencerBlockEntity.DATA_MAX_PLANT_MATTER_LEVEL),
                matter,
                "the limit of each matter");
    }

    /** Checks that the water slot holds one bucket, with its water or empty. */
    private static void assertBucket(
            GameTestHelper helper, SequencerBlockEntity sequencer, boolean full) {
        ItemStack bucket = sequencer.getItem(SequencerMachine.SLOT_WATER);
        Item expected = full ? Items.WATER_BUCKET : Items.BUCKET;
        helper.assertTrue(
                ItemStack.matches(bucket, new ItemStack(expected)),
                "the water slot holds " + bucket + ", not one " + expected);
    }

    private static void assertCount(
            GameTestHelper helper, SequencerBlockEntity sequencer, int slot, int count) {
        helper.assertValueEqual(sequencer.getItem(slot).getCount(), count, "items in slot " + slot);
    }

    private static void assertEmbryosLeft(
            GameTestHelper helper, SequencerBlockEntity sequencer, int count) {
        ItemStack embryos = sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT);
        boolean matches =
                count == 0
                        ? embryos.isEmpty()
                        : ItemStack.matches(embryos, SequencerGameTests.birdEmbryos(count));
        helper.assertTrue(
                matches, "the embryo slot holds " + embryos + ", not " + count + " syringes");
    }

    private static void assertOutputEmpty(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ItemStack output = sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
        helper.assertTrue(output.isEmpty(), "the output slot holds " + output);
    }

    /** Checks that the output slot holds one syringe with a genome, which is no bird embryo. */
    private static void assertDinoEmbryo(GameTestHelper helper, SequencerBlockEntity sequencer) {
        ItemStack output = sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
        helper.assertTrue(
                output.is(ItemInit.SYRINGE.get())
                        && output.getCount() == 1
                        && output.has(DataComponentInit.DINO_DATA.get())
                        && !output.has(DataComponentInit.EMBRYO.get())
                        && !output.has(DataComponentInit.EMBRYO_DONOR.get()),
                "the output slot holds " + output + ", not one dinosaur-embryo syringe");
    }
}
