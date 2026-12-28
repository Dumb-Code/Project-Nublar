package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.RULES_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.dna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.loadedFrom;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.sample;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.saved;

import java.util.List;
import java.util.UUID;
import net.dumbcode.projectnublar.api.dinosaur.DefaultBase;
import net.dumbcode.projectnublar.api.dinosaur.DinoData;
import net.dumbcode.projectnublar.api.dinosaur.DriveData;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.block.entity.SequencerMenu;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.registry.EntityInit;
import net.dumbcode.projectnublar.registry.GeneInit;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.rule.SynthesisBlock;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * GameTests of the genome and the drive of a synthesis (F1.6 Task 5): which genome a run makes
 * (D931), why Begin cannot start and in which order it says so, and what an old test tube does. The
 * run itself, its stores, its time and its energy are in {@code SynthesisRunGameTests}.
 *
 * <p>The class lives in {@code gametest} for the reason that {@link SequencingGameTests} gives.
 * Each case starts from {@link SequencerMachine#rigSynthesis}, waits until the Sequencer can start,
 * and then changes one thing. {@code GameTestInit} registers the bodies, and {@code
 * ModGameTestProvider} writes their test instances.
 */
public final class SynthesisGameTests {
    /** The ticks after Begin at which a test changes something in a run of 10 ticks. */
    private static final int MID_RUN_TICKS = 5;

    /** The speed gene of the genome at Begin, and of the genome that a player stores later. */
    private static final double FIRST_SPEED = 10;

    private static final double SECOND_SPEED = -20;

    /** The progress of an old save whose synthesis is off, in ticks. */
    private static final int OLD_PROGRESS_TICKS = 500;

    private static final String CLONE_THRESHOLD = "editing.clone_threshold";

    private static final String RUN_GENOME_KEY = "synthesisGenome";
    private static final String PROGRESS_KEY = "task_progress";

    /** The key of the base in a saved genome. */
    private static final String BASE_KEY = "baseDino";

    /**
     * Every reason why Begin cannot start, in the order in which the Sequencer names them, with the
     * change that causes it on a Sequencer that can start.
     */
    private static final List<Cause> CAUSES_IN_ORDER =
            List.of(
                    new Cause(
                            SynthesisBlock.OUTPUT_FULL,
                            (helper, machine) ->
                                    put(
                                            machine,
                                            SequencerMachine.SLOT_SYNTHESIS_OUTPUT,
                                            SyringeItem.dinoEmbryo(rexGenome(FIRST_SPEED)))),
                    new Cause(
                            SynthesisBlock.DRIVE,
                            (helper, machine) ->
                                    withNoBase(
                                            put(
                                                    machine,
                                                    SequencerMachine.SLOT_STORAGE,
                                                    ItemStack.EMPTY))),
                    new Cause(
                            SynthesisBlock.DINOSAUR,
                            (helper, machine) ->
                                    withNoBase(withDrive(machine, EntityTypes.COW, 1.0))),
                    new Cause(
                            SynthesisBlock.DNA,
                            (helper, machine) ->
                                    withNoBase(
                                            withDrive(
                                                    machine,
                                                    EntityInit.TYRANNOSAURUS_REX.get(),
                                                    0.49))),
                    new Cause(SynthesisBlock.WATER, (h, m) -> withLevel(h, m, "waterLevel", 499)),
                    new Cause(SynthesisBlock.SUGAR, (h, m) -> withLevel(h, m, "sugarLevel", 7)),
                    new Cause(
                            SynthesisBlock.BONE_MATTER,
                            (h, m) -> withLevel(h, m, "boneMatterLevel", 7)),
                    new Cause(
                            SynthesisBlock.PLANT_MATTER,
                            (h, m) -> withLevel(h, m, "plantMatterLevel", 7)),
                    new Cause(
                            SynthesisBlock.EMBRYO,
                            (helper, machine) ->
                                    put(
                                            machine,
                                            SequencerMachine.SLOT_EMBRYO_INPUT,
                                            ItemStack.EMPTY)),
                    new Cause(
                            SynthesisBlock.NO_POWER,
                            (helper, machine) -> {
                                machine.getEnergyStorage().setEnergy(0);
                                return machine;
                            }));

    private SynthesisGameTests() {
        throw new AssertionError("No instances");
    }

    /** One change of a Sequencer; it returns the Sequencer that stands there afterwards. */
    private interface Change {
        SequencerBlockEntity apply(GameTestHelper helper, SequencerBlockEntity sequencer);
    }

    /** A reason and the change that causes it. */
    private record Cause(SynthesisBlock reason, Change change) {}

    /**
     * The syringe carries the genome that the Edit tab had at Begin. An edit in the middle of the
     * run stays on the Edit tab, for the next animal.
     */
    public static void theSyringeCarriesTheGenomeOfBegin(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper);
        DinoData first = rexGenome(FIRST_SPEED);
        DinoData second = rexGenome(SECOND_SPEED);
        sequencer.setDinoData(first.copy());
        whenReady(helper, sequencer)
                .thenExecute(() -> assertBegins(helper, sequencer))
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            helper.assertTrue(sequencer.isSynthesizing(), "the run is over");
                            sequencer.setDinoData(second.copy());
                        })
                .thenWaitUntil(() -> assertOver(helper, sequencer))
                .thenExecute(() -> {
                    assertOutputGenome(helper, sequencer, first);
                    helper.assertValueEqual(sequencer.getDinoData(), second, "the Edit data");
                })
                .thenSucceed();
    }

    /**
     * A run never reads the drive: with its drive taken out and another one put in, it ends on time
     * with the genome of Begin, and both drives stay as they were.
     */
    public static void aDriveTakenOutOrSwappedDuringARunChangesNothing(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithDevChip(helper);
        DinoData genome = rexGenome(FIRST_SPEED);
        sequencer.setDinoData(genome.copy());
        ItemStack other = drive(EntityInit.VELOCIRAPTOR.get(), 0.3);
        whenReady(helper, sequencer)
                .thenExecute(() -> assertBegins(helper, sequencer))
                .thenExecuteAfter(
                        3,
                        () -> {
                            ItemStack before =
                                    sequencer.getItem(SequencerMachine.SLOT_STORAGE).copy();
                            ItemStack taken =
                                    sequencer.removeItem(SequencerMachine.SLOT_STORAGE, 1);
                            helper.assertTrue(
                                    ItemStack.matches(taken, before), "the drive became " + taken);
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertSynthesisTicks(helper, sequencer, 6);
                            put(sequencer, SequencerMachine.SLOT_STORAGE, other.copy());
                        })
                .thenExecuteAfter(
                        4,
                        () -> {
                            assertOver(helper, sequencer);
                            assertOutputGenome(helper, sequencer, genome);
                            ItemStack inSlot = sequencer.getItem(SequencerMachine.SLOT_STORAGE);
                            helper.assertTrue(
                                    ItemStack.matches(inSlot, other),
                                    "the other drive became " + inSlot);
                        })
                .thenSucceed();
    }

    /**
     * A run from a save of before F1.6 has no genome of its own. Its syringe carries the Edit data
     * of its last tick, as the test tube did.
     */
    public static void anOldRunWithNoGenomeTakesTheEditDataAtItsEnd(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithDevChip(helper)};
        DinoData second = rexGenome(SECOND_SPEED);
        machine[0].setDinoData(rexGenome(FIRST_SPEED));
        whenReady(helper, machine[0])
                .thenExecute(() -> assertBegins(helper, machine[0]))
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            CompoundTag old = saved(helper, machine[0]);
                            helper.assertTrue(
                                    old.contains(RUN_GENOME_KEY),
                                    "the save of a run has no genome");
                            old.remove(RUN_GENOME_KEY);
                            machine[0] = loadedFrom(helper, machine[0], old);
                            machine[0].setDinoData(second.copy());
                        })
                .thenWaitUntil(() -> assertOver(helper, machine[0]))
                .thenExecute(() -> assertOutputGenome(helper, machine[0], second))
                .thenSucceed();
    }

    /**
     * A run that is saved and loaded at half time goes on from its ticks and ends once, with one
     * syringe, one use and a done count of one. The syringe has the whole genome of Begin, also
     * when the Edit tab has another one at the save. A save and a load after the end change
     * nothing.
     */
    public static void aRunSavedAndLoadedEndsOnceWithOneUse(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithDevChip(helper)};
        DinoData first = rexGenome(FIRST_SPEED);
        DinoData second = rexGenome(SECOND_SPEED);
        machine[0].setDinoData(first.copy());
        whenReady(helper, machine[0])
                .thenExecute(() -> assertBegins(helper, machine[0]))
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            machine[0].setDinoData(second.copy());
                            machine[0] = loadedFrom(helper, machine[0], saved(helper, machine[0]));
                            helper.assertTrue(
                                    machine[0].isSynthesizing(), "the load ended the run");
                            assertSynthesisTicks(helper, machine[0], MID_RUN_TICKS);
                            assertValue(
                                    helper,
                                    machine[0],
                                    SequencerBlockEntity.DATA_SYNTHESIS_DONE,
                                    0);
                        })
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            assertOneRunDone(helper, machine[0], first, second);
                            assertValue(
                                    helper,
                                    machine[0],
                                    SequencerBlockEntity.DATA_SYNTHESIS_DONE,
                                    1);
                            machine[0] = loadedFrom(helper, machine[0], saved(helper, machine[0]));
                        })
                .thenExecuteAfter(
                        3 * MID_RUN_TICKS,
                        () -> {
                            assertOneRunDone(helper, machine[0], first, second);
                            assertValue(
                                    helper,
                                    machine[0],
                                    SequencerBlockEntity.DATA_SYNTHESIS_DONE,
                                    0);
                        })
                .thenSucceed();
    }

    private static void assertOneRunDone(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            DinoData genome,
            DinoData editData) {
        assertOver(helper, sequencer);
        assertSynthesisTicks(helper, sequencer, 0);
        assertOutputGenome(helper, sequencer, genome);
        helper.assertValueEqual(sequencer.getDinoData(), editData, "the Edit data");
        helper.assertTrue(
                sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT).isEmpty(),
                "the run did not use the bird Embryo Syringe");
        assertLevels(helper, sequencer, 500, 8);
    }

    /**
     * A run whose saved genome has no dinosaur base ends with nothing made and nothing taken, and
     * synthesis is off: with no base in the save, with a Cow, and with a dinosaur that is not
     * registered. The Edit data has a whole Tyrannosaurus, and the run does not take it.
     */
    public static void aRunWithABrokenGenomeTakesAndMakesNothing(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeWithDevChip(helper)};
        CompoundTag[] run = new CompoundTag[1];
        GameTestSequence sequence =
                whenReady(helper, machine[0])
                        .thenExecute(() -> {
                            assertBegins(helper, machine[0]);
                            run[0] = saved(helper, machine[0]);
                        });
        for (String base : List.of("", "minecraft:cow", "projectnublar:gone")) {
            sequence.thenExecute(
                            () -> {
                                CompoundTag save = run[0].copy();
                                CompoundTag genome = save.getCompoundOrEmpty(RUN_GENOME_KEY);
                                helper.assertTrue(
                                        genome.contains(BASE_KEY),
                                        "the genome of the run has no base");
                                if (base.isEmpty()) {
                                    genome.remove(BASE_KEY);
                                } else {
                                    genome.putString(BASE_KEY, base);
                                }
                                machine[0] = loadedFrom(helper, machine[0], save);
                                helper.assertTrue(
                                        machine[0].isSynthesizing(), "the load ended the run");
                            })
                    .thenExecuteAfter(
                            3 * MID_RUN_TICKS, () -> assertNothingMade(helper, machine[0]));
        }
        sequence.thenSucceed();
    }

    private static void assertNothingMade(GameTestHelper helper, SequencerBlockEntity sequencer) {
        assertOver(helper, sequencer);
        ItemStack output = sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
        helper.assertTrue(output.isEmpty(), "the broken run made " + output);
        ItemStack embryo = sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT);
        helper.assertTrue(
                ItemStack.matches(embryo, SequencerGameTests.birdEmbryos(1)),
                "the embryo slot holds " + embryo);
        assertLevels(helper, sequencer, 1_000, 16);
        assertValue(helper, sequencer, SequencerBlockEntity.DATA_SYNTHESIS_DONE, 0);
        helper.assertValueEqual(
                sequencer.soundsPlayed(SequencerMachine.SYNTHESIS_FINISHED_SOUND),
                0,
                "synthesis finished sounds");
    }

    /**
     * Each thing that is missing alone gives its own reason. Then the test takes them away one by
     * one, from the last reason of the list to the first, and puts none back: the Sequencer always
     * names the first one that holds.
     */
    public static void beginNamesEachReasonInItsOrder(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeRigged(helper)};
        CompoundTag[] ready = new CompoundTag[1];
        GameTestSequence sequence =
                whenReady(helper, machine[0])
                        .thenExecute(() -> ready[0] = saved(helper, machine[0]));
        for (Cause cause : CAUSES_IN_ORDER) {
            fromSave(helper, sequence, machine, ready);
            causeReason(helper, sequence, machine, cause);
        }
        fromSave(helper, sequence, machine, ready);
        for (Cause cause : CAUSES_IN_ORDER.reversed()) {
            causeReason(helper, sequence, machine, cause);
        }
        sequence.thenSucceed();
    }

    /**
     * Begin with a reason changes nothing: for each reason the save of the Sequencer without its
     * clock is the same before and after it, with its slots, its drive, its Edit data, its levels,
     * its energy and the ticks of an old run. The Edit data has no dinosaur, and Begin gives it the
     * drive's only when it starts.
     */
    public static void beginWithAReasonChangesNothing(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeRigged(helper)};
        CompoundTag[] ready = new CompoundTag[1];
        GameTestSequence sequence =
                whenReady(helper, machine[0])
                        .thenExecute(() -> {
                            CompoundTag save = saved(helper, withNoBase(machine[0]));
                            save.putIntArray(PROGRESS_KEY, new int[] {0, OLD_PROGRESS_TICKS});
                            ready[0] = save;
                        });
        for (Cause cause : CAUSES_IN_ORDER) {
            CompoundTag[] before = new CompoundTag[1];
            fromSave(helper, sequence, machine, ready);
            causeReason(helper, sequence, machine, cause);
            sequence.thenExecute(
                            () -> {
                                before[0] = saved(helper, machine[0]);
                                helper.assertTrue(
                                        !machine[0].beginSynthesis(null),
                                        "Begin started with the reason " + cause.reason());
                                assertSameSave(helper, machine[0], before[0], cause);
                            })
                    .thenExecuteAfter(
                            RULES_TICKS,
                            () -> assertSameSave(helper, machine[0], before[0], cause));
        }
        fromSave(helper, sequence, machine, ready);
        sequence.thenExecute(
                        () -> {
                            assertBegins(helper, machine[0]);
                            helper.assertValueEqual(
                                    machine[0].getDinoData().getBaseDino(),
                                    EntityInit.TYRANNOSAURUS_REX.get(),
                                    "the dinosaur of the Edit data after Begin");
                            assertSynthesisTicks(helper, machine[0], 0);
                        })
                .thenSucceed();
    }

    private static void assertSameSave(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            CompoundTag before,
            Cause cause) {
        helper.assertValueEqual(
                withoutClock(saved(helper, sequencer)),
                withoutClock(before),
                "the Sequencer with " + cause.reason());
    }

    /** Returns a copy of the save without the machine's clock, which moves on in each tick. */
    private static CompoundTag withoutClock(CompoundTag save) {
        CompoundTag copy = save.copy();
        copy.getCompoundOrEmpty("projectnublar").remove("away_clock");
        return copy;
    }

    /** Adds the steps that load the save and wait until that Sequencer can start. */
    private static void fromSave(
            GameTestHelper helper,
            GameTestSequence sequence,
            SequencerBlockEntity[] machine,
            CompoundTag[] ready) {
        sequence.thenExecute(() -> machine[0] = loadedFrom(helper, machine[0], ready[0]))
                .thenExecuteAfter(
                        RULES_TICKS, () -> assertReason(helper, machine[0], SynthesisBlock.NONE));
    }

    /** Adds the steps that make the change and check that the Sequencer names its reason. */
    private static void causeReason(
            GameTestHelper helper,
            GameTestSequence sequence,
            SequencerBlockEntity[] machine,
            Cause cause) {
        sequence.thenExecute(() -> machine[0] = cause.change().apply(helper, machine[0]))
                .thenExecuteAfter(
                        RULES_TICKS, () -> assertReason(helper, machine[0], cause.reason()));
    }

    /**
     * With 49 % of the Tyrannosaurus on the drive, below the clone threshold of 50 %, Begin says
     * that DNA is missing and starts nothing. With 50 % the same Sequencer starts.
     */
    public static void aGenomeBelowTheCloneThresholdCannotStart(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeRigged(helper);
        EntityType<?> rex = EntityInit.TYRANNOSAURUS_REX.get();
        whenReady(helper, sequencer)
                .thenExecute(() -> withDrive(sequencer, rex, 0.49))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertReason(helper, sequencer, SynthesisBlock.DNA);
                            helper.assertTrue(
                                    !sequencer.beginSynthesis(null) && !sequencer.isSynthesizing(),
                                    "Begin started with 49 % DNA");
                            withDrive(sequencer, rex, 0.5);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertReason(helper, sequencer, SynthesisBlock.NONE);
                            assertBegins(helper, sequencer);
                        })
                .thenSucceed();
    }

    /**
     * With a clone threshold of 0 % in the server file, a drive with no Tyrannosaurus DNA still
     * gives no Tyrannosaurus; 1 % is enough. The file has the value for one step of this test only,
     * so no other test of the batch reads it.
     */
    public static void aSpeciesThatIsNotOnTheDriveCannotStartAtAThresholdOfZero(
            GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeRigged(helper);
        ModConfigSpec.IntValue threshold =
                NublarConfig.SERVER_SPEC.getValues().get(CLONE_THRESHOLD);
        whenReady(helper, sequencer)
                .thenExecute(() -> {
                    int before = threshold.getAsInt();
                    threshold.set(0);
                    try {
                        withDrive(sequencer, EntityInit.VELOCIRAPTOR.get(), 1.0);
                        helper.assertTrue(
                                !sequencer.beginSynthesis(null) && !sequencer.isSynthesizing(),
                                "Begin started a Tyrannosaurus with only Velociraptor DNA");
                        withDrive(sequencer, EntityInit.TYRANNOSAURUS_REX.get(), 0.01);
                        assertBegins(helper, sequencer);
                    } finally {
                        threshold.set(before);
                    }
                })
                .thenSucceed();
    }

    /**
     * The embryo slot takes a bird Embryo Syringe, by hand and from a hopper. It takes no empty
     * syringe, no DNA syringe, no dinosaur-embryo syringe and no test tube.
     */
    public static void slotSevenTakesOnlyABirdEmbryoSyringe(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeRigged(helper);
        sequencer.setItem(SequencerMachine.SLOT_EMBRYO_INPUT, ItemStack.EMPTY);
        assertEmbryoSlotTakes(helper, sequencer, SequencerGameTests.birdEmbryos(1), true);
        for (ItemStack refused :
                List.of(
                        new ItemStack(ItemInit.SYRINGE.get()),
                        sample(ItemInit.SYRINGE.get(), dna(EntityTypes.CHICKEN, 0.5)),
                        SyringeItem.dinoEmbryo(rexGenome(FIRST_SPEED)),
                        new ItemStack(ItemInit.TEST_TUBE_ITEM.get()),
                        SequencerMachine.rigSample())) {
            assertEmbryoSlotTakes(helper, sequencer, refused, false);
        }
        helper.succeed();
    }

    private static void assertEmbryoSlotTakes(
            GameTestHelper helper, SequencerBlockEntity sequencer, ItemStack stack, boolean takes) {
        int slot = SequencerMachine.SLOT_EMBRYO_INPUT;
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Slot menuSlot = new SequencerMenu(1, player.getInventory(), sequencer).getSlot(slot);
        helper.assertValueEqual(menuSlot.mayPlace(stack), takes, "a player puts in " + stack);
        helper.assertValueEqual(
                sequencer.canPlaceItemThroughFace(slot, stack, Direction.NORTH),
                takes,
                "a hopper puts in " + stack);
    }

    /**
     * A save with a finished test tube from before F1.6 in the output slot loads with the tube and
     * its genome, and Begin is off. When the player takes it out, the Sequencer can start.
     */
    public static void anOldTubeInTheOutputSlotBlocksBeginUntilItIsTaken(GameTestHelper helper) {
        SequencerBlockEntity[] machine = {placeRigged(helper)};
        ItemStack tube = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        rexGenome(FIRST_SPEED).saveTo(tube);
        int slot = SequencerMachine.SLOT_SYNTHESIS_OUTPUT;
        whenReady(helper, machine[0])
                .thenExecute(() -> {
                    put(machine[0], slot, tube.copy());
                    machine[0] = loadedFrom(helper, machine[0], saved(helper, machine[0]));
                })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertReason(helper, machine[0], SynthesisBlock.OUTPUT_FULL);
                            helper.assertTrue(
                                    !machine[0].beginSynthesis(null),
                                    "Begin started over an old tube");
                            assertPlayerTakes(helper, machine[0], slot, tube);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertReason(helper, machine[0], SynthesisBlock.NONE);
                            assertBegins(helper, machine[0]);
                        })
                .thenSucceed();
    }

    /** Checks that the slot holds the stack, and that a shift-click gives it to the player. */
    private static void assertPlayerTakes(
            GameTestHelper helper, SequencerBlockEntity sequencer, int slot, ItemStack stack) {
        helper.assertTrue(
                ItemStack.matches(sequencer.getItem(slot), stack),
                "slot " + slot + " holds " + sequencer.getItem(slot) + ", not " + stack);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        SequencerMenu menu = new SequencerMenu(1, player.getInventory(), sequencer);
        menu.clicked(slot, 0, ContainerInput.QUICK_MOVE, player);
        helper.assertTrue(
                sequencer.getItem(slot).isEmpty() && player.getInventory().contains(stack),
                "the player did not get " + stack);
    }

    /** Places a Sequencer that can start a run at its next tick, on its own full buffer. */
    private static SequencerBlockEntity placeRigged(GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        return sequencer;
    }

    /** As {@link #placeRigged}, with a generator and the dev chip: a run takes 10 ticks. */
    private static SequencerBlockEntity placeWithDevChip(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeRigged(helper);
        placeGenerator(helper, MASTER);
        return put(
                sequencer,
                SequencerMachine.SLOT_CHIP,
                new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
    }

    private static GameTestSequence whenReady(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        return helper.startSequence()
                .thenWaitUntil(() -> assertReason(helper, sequencer, SynthesisBlock.NONE));
    }

    private static SequencerBlockEntity put(
            SequencerBlockEntity sequencer, int slot, ItemStack stack) {
        sequencer.setItem(slot, stack);
        return sequencer;
    }

    private static SequencerBlockEntity withDrive(
            SequencerBlockEntity sequencer, EntityType<?> species, double fraction) {
        return put(sequencer, SequencerMachine.SLOT_STORAGE, drive(species, fraction));
    }

    /** Gives the Sequencer the Edit data of one that no edit has touched: it names no dinosaur. */
    private static SequencerBlockEntity withNoBase(SequencerBlockEntity sequencer) {
        sequencer.setDinoData(new DinoData());
        return sequencer;
    }

    /** Loads the Sequencer's save with another level of one store. */
    private static SequencerBlockEntity withLevel(
            GameTestHelper helper, SequencerBlockEntity sequencer, String key, int level) {
        CompoundTag save = saved(helper, sequencer);
        helper.assertTrue(save.contains(key), "the save has no " + key);
        save.putInt(key, level);
        return loadedFrom(helper, sequencer, save);
    }

    /** Returns a Hard Drive with an id and DNA of one species. */
    private static ItemStack drive(EntityType<?> species, double fraction) {
        ItemStack drive = new ItemStack(ItemInit.HARD_DRIVE.get());
        DriveData.EMPTY.withSample(dna(species, fraction)).withId(UUID.randomUUID()).saveTo(drive);
        return drive;
    }

    private static DinoData rexGenome(double speed) {
        DinoData genome = DefaultBase.cleanGenome(EntityInit.TYRANNOSAURUS_REX.get());
        genome.setGeneValue(GeneInit.SPEED.get(), speed);
        return genome;
    }

    private static void assertReason(
            GameTestHelper helper, SequencerBlockEntity sequencer, SynthesisBlock reason) {
        helper.assertValueEqual(sequencer.synthesisBlock(), reason, "the reason of the Sequencer");
    }

    private static void assertBegins(GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertTrue(
                sequencer.beginSynthesis(null) && sequencer.isSynthesizing(),
                "Begin did not start; the reason is " + sequencer.synthesisBlock());
    }

    private static void assertOver(GameTestHelper helper, SequencerBlockEntity sequencer) {
        helper.assertTrue(!sequencer.isSynthesizing(), "the run goes on");
    }

    private static void assertSynthesisTicks(
            GameTestHelper helper, SequencerBlockEntity sequencer, int ticks) {
        assertValue(helper, sequencer, SequencerBlockEntity.DATA_SYNTH_TIME, ticks);
    }

    /** Checks the four levels of a Sequencer with no run: {@code matter} of each matter. */
    private static void assertLevels(
            GameTestHelper helper, SequencerBlockEntity sequencer, int waterMb, int matter) {
        assertValue(helper, sequencer, SequencerBlockEntity.DATA_WATER_LEVEL, waterMb);
        assertValue(helper, sequencer, SequencerBlockEntity.DATA_SUGAR_LEVEL, matter);
        assertValue(helper, sequencer, SequencerBlockEntity.DATA_BONE_MATTER_LEVEL, matter);
        assertValue(helper, sequencer, SequencerBlockEntity.DATA_PLANT_MATTER_LEVEL, matter);
    }

    private static void assertValue(
            GameTestHelper helper, SequencerBlockEntity sequencer, int index, int expected) {
        helper.assertValueEqual(
                sequencer.sequencerData().get(index), expected, "the Sequencer's value " + index);
    }

    /** Checks that the output slot holds one dinosaur-embryo syringe with this genome. */
    private static void assertOutputGenome(
            GameTestHelper helper, SequencerBlockEntity sequencer, DinoData genome) {
        ItemStack output = sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT);
        helper.assertTrue(
                SyringeItem.isDinoEmbryo(output) && output.getCount() == 1,
                "the output slot holds " + output + ", not one dinosaur-embryo syringe");
        helper.assertValueEqual(DinoData.fromStack(output), genome, "the genome of the syringe");
    }
}
