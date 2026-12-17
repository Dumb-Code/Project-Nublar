package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MID_RUN_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.RULES_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SSD_KEY;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertDna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertForty;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertIssue;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.configRunTicks;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.fullTubes;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.loadedFrom;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeGenerator;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeWithSsd;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.rexTube;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.saved;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.storageName;

import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.dumbcode.projectnublar.gametest.machine.SequencerGameTests;
import net.dumbcode.projectnublar.item.SyringeItem;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.SequencerSounds;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;

/**
 * GameTests of the Sequencer's work sounds (F1.4 Task 10): the start, finished and power-down
 * events each play at their own state edge on the server, and a run that holds at its end for room
 * in the leftover slot plays no finished sound until it really ends. The Sequencer counts each
 * sound that plays ({@link SequencerBlockEntity#soundsPlayed}). The working loop plays on the
 * client only, so the server never counts it. The door sounds are in {@code
 * SequencerDoorGameTests}.
 *
 * <p>The class lives in {@code gametest} for the reason that {@link SequencingGameTests} gives, and
 * shares its places and samples through {@link SequencingFixtures}. Every test uses the herd arena
 * template and {@code minecraft:default}. {@code GameTestInit} registers the bodies, and {@code
 * ModGameTestProvider} writes their test instances.
 *
 * <p><b>Time limits</b> (the {@code max_ticks} in {@code ModGameTestProvider}): 480 for {@code
 * eachsequencerstateplaysitsownevent} (3 + 200 + 40 + 30 ticks), 320 for {@code
 * aheldrunplaysthefinishedsoundonlywhenitends} (200 + 10 + 2 ticks) and 100 for {@code
 * synthesisaloneplaysitsstartitspowerdownanditsfinishedsound} (3 + 30 + 10 + 3 ticks).
 */
public final class SequencerSoundGameTests {
    /** The ticks with no energy after which the Sequencer has set {@code NO_POWER}. */
    private static final int STALL_TICKS = 30;

    /** The ticks past a run's end by which a run with no room holds. */
    private static final int HOLD_TICKS = 10;

    /** The ticks after the leftover slot gets room by which a held run has ended. */
    private static final int HELD_END_TICKS = 2;

    private SequencerSoundGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Each work state plays its own event, once, at its edge. A tube goes into a powered Sequencer
     * with an SSD: by the third tick the start sound has played once and nothing else. When the run
     * ends, the finished sound has played once. A second tube starts the work again, which plays
     * the start sound a second time. In the middle of that run the power stops: once {@code
     * NO_POWER} is set, the power-down sound has played once, and the second run has played no
     * finished sound. The working loop never plays on the server, and with no synthesis its
     * finished sound does not play. The counts are per supplier, so the test first checks that each
     * supplier gives its own event. The synthesis sounds are in {@link
     * #synthesisAlonePlaysItsStartItsPowerDownAndItsFinishedSound}.
     */
    public static void eachSequencerStatePlaysItsOwnEvent(GameTestHelper helper) {
        assertEvent(helper, SequencerMachine.START_SOUND, SequencerSounds.START_ID);
        assertEvent(helper, SequencerMachine.WORKING_SOUND, SequencerSounds.WORKING_ID);
        assertEvent(helper, SequencerMachine.FINISHED_SOUND, SequencerSounds.FINISHED_ID);
        assertEvent(
                helper,
                SequencerMachine.SYNTHESIS_FINISHED_SOUND,
                SequencerSounds.SYNTHESIS_FINISHED_ID);
        assertEvent(helper, SequencerMachine.POWER_DOWN_SOUND, SequencerSounds.POWER_DOWN_ID);
        assertEvent(helper, SequencerMachine.DOOR_OPEN_SOUND, SequencerSounds.DOOR_OPEN_ID);
        assertEvent(helper, SequencerMachine.DOOR_CLOSE_SOUND, SequencerSounds.DOOR_CLOSE_ID);
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        ItemStack tube = rexTube();
        String id = storageName(tube);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);

        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> assertSounds(helper, sequencer, 1, 0, 0, 0, "at the start"))
                .thenExecuteAfter(
                        configRunTicks(SSD_KEY),
                        () -> {
                            assertForty(helper, sequencer, id, "after the first run");
                            assertSounds(helper, sequencer, 1, 1, 0, 0, "after the first run");
                            sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
                        })
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            assertSounds(helper, sequencer, 2, 1, 0, 0, "in the second run");
                            helper.setBlock(MASTER.east(), Blocks.AIR.defaultBlockState());
                            sequencer.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            assertIssue(helper, sequencer, MachineIssue.NO_POWER);
                            assertSounds(helper, sequencer, 2, 1, 0, 1, "with no power");
                            helper.assertValueEqual(
                                    sequencer.soundsPlayed(SequencerMachine.WORKING_SOUND),
                                    0,
                                    "working loops played on the server");
                        })
                .thenSucceed();
    }

    /**
     * A synthesis with no sample in the machine plays its own sounds: the start sound once at
     * Begin, the power-down sound once when the power goes in the middle of the run, and the
     * synthesis finished sound once when the run ends after the power is back. The work starts
     * again at that moment, which plays the start sound a second time. The finished sound of
     * sequencing never plays.
     */
    public static void synthesisAlonePlaysItsStartItsPowerDownAndItsFinishedSound(
            GameTestHelper helper) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        placeGenerator(helper, MASTER);
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.setItem(
                SequencerMachine.SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));

        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(sequencer.canSynth(), "cannot synthesize"))
                .thenExecute(() -> {
                    assertSounds(helper, sequencer, 0, 0, 0, 0, "before Begin");
                    helper.assertTrue(sequencer.beginSynthesis(null), "Begin did not start");
                })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertSounds(helper, sequencer, 1, 0, 0, 0, "after Begin");
                            helper.setBlock(MASTER.east(), Blocks.AIR.defaultBlockState());
                            sequencer.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            assertIssue(helper, sequencer, MachineIssue.NO_POWER);
                            assertSounds(helper, sequencer, 1, 0, 0, 1, "with no power");
                            placeGenerator(helper, MASTER);
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                SyringeItem.isDinoEmbryo(
                                        sequencer.getItem(SequencerMachine.SLOT_SYNTHESIS_OUTPUT)),
                                "synthesis made no dinosaur-embryo syringe"))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> assertSounds(helper, sequencer, 2, 0, 1, 1, "after the run"))
                .thenSucceed();
    }

    /**
     * A run that holds at its end plays no finished sound: a full leftover slot holds an SSD run,
     * and {@link #HOLD_TICKS} ticks past its end no finished sound has played. When a tube leaves
     * the leftover slot, the run ends and the finished sound plays once.
     */
    public static void aHeldRunPlaysTheFinishedSoundOnlyWhenItEnds(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        ItemStack tube = rexTube();
        String id = storageName(tube);
        ItemStack fullSlot = fullTubes();
        sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, fullSlot.copy());
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);

        helper.startSequence()
                .thenExecuteAfter(
                        configRunTicks(SSD_KEY) + HOLD_TICKS,
                        () -> {
                            assertIssue(helper, sequencer, MachineIssue.OUTPUT_FULL);
                            assertDna(helper, sequencer, id, 0, "while the run holds");
                            assertPlayed(
                                    helper,
                                    sequencer,
                                    SequencerMachine.FINISHED_SOUND,
                                    0,
                                    "while the run holds");
                            sequencer.setItem(
                                    SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                                    fullSlot.copyWithCount(fullSlot.getCount() - 1));
                        })
                .thenExecuteAfter(
                        HELD_END_TICKS,
                        () -> {
                            assertForty(helper, sequencer, id, "at room");
                            assertPlayed(
                                    helper,
                                    sequencer,
                                    SequencerMachine.FINISHED_SOUND,
                                    1,
                                    "after the held run ended");
                        })
                .thenSucceed();
    }

    /** An idle Sequencer plays one power-down sound as its screens turn off. */
    public static void anIdleSequencerThatLosesPowerPlaysItsPowerDownSound(GameTestHelper helper) {
        var sequencer = SequencerGameTests.placeAssembled(helper, MASTER);
        sequencer.getEnergyStorage().setEnergy(sequencer.getEnergyStorage().getCapacity());
        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertTrue(
                                    sequencer.isIdle() && sequencer.isPowered(), "powered idle");
                            assertSounds(helper, sequencer, 0, 0, 0, 0, "before power loss");
                            sequencer.getEnergyStorage().setEnergy(0);
                        })
                .thenWaitUntil(
                        () -> helper.assertTrue(!sequencer.isPowered(), "power did not fall"))
                .thenExecute(() -> {
                    helper.assertTrue(sequencer.isIdle() && !sequencer.isDark(), "idle fault");
                    assertSounds(helper, sequencer, 0, 0, 0, 1, "at power loss");
                })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            helper.assertTrue(
                                    !sequencer.isDark(), "idle Sequencer raised NO_POWER");
                            assertSounds(helper, sequencer, 0, 0, 0, 1, "after power loss");
                        })
                .thenSucceed();
    }

    /** The Processor keeps its fault-only sound rule when its idle buffer empties. */
    public static void aMachineWithoutScreensPlaysNoPowerDownWhenIdle(GameTestHelper helper) {
        var processor = ProcessorFixtures.place(helper, MASTER);
        processor.getEnergyStorage().setEnergy(processor.getEnergyStorage().getCapacity());
        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertTrue(
                                    processor.isIdle() && processor.isPowered(), "powered idle");
                            processor.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            helper.assertTrue(!processor.isPowered(), "Processor stayed powered");
                            helper.assertTrue(
                                    processor.isIdle() && !processor.isDark(), "idle fault");
                            helper.assertValueEqual(
                                    processor.powerDownSounds(), 0, "idle power-downs");
                        })
                .thenSucceed();
    }

    /** A working Sequencer plays one sound even when both the fault and power flags change. */
    public static void aJobThatStopsForLackOfPowerPlaysThePowerDownSoundOnce(
            GameTestHelper helper) {
        var sequencer = placeWithSsd(helper, MASTER);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertTrue(sequencer.isActive(), "sequencing did not start");
                            assertSounds(helper, sequencer, 1, 0, 0, 0, "before power loss");
                            helper.setBlock(MASTER.east(), Blocks.AIR.defaultBlockState());
                            sequencer.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            assertIssue(helper, sequencer, MachineIssue.NO_POWER);
                            helper.assertTrue(!sequencer.isPowered(), "sequencer stayed powered");
                            assertSounds(helper, sequencer, 1, 0, 0, 1, "after power loss");
                        })
                .thenSucceed();
    }

    /** A stalled Sequencer with enough charge for idle stays dark and silent across a load. */
    public static void aDarkSequencerWithChargeDoesNotReplayPowerDown(GameTestHelper helper) {
        var sequencer = placeWithSsd(helper, MASTER);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
        int charge = NublarConfig.machineBaseDrawFePerTick();
        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertTrue(sequencer.isActive(), "sequencing did not start");
                            helper.assertTrue(
                                    charge > 0 && charge < sequencer.powerDraw(),
                                    "the SSD must draw more than the idle threshold");
                            helper.setBlock(MASTER.east(), Blocks.AIR.defaultBlockState());
                            sequencer.getEnergyStorage().setEnergy(charge);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            assertIssue(helper, sequencer, MachineIssue.NO_POWER);
                            helper.assertValueEqual(
                                    sequencer.getEnergyStorage().getEnergy(), charge, "charge");
                            assertSounds(helper, sequencer, 1, 0, 0, 1, "before loading");
                            replaceWithLoadedCopy(helper, sequencer);
                        })
                .thenExecuteFor(
                        RULES_TICKS,
                        () -> {
                            var copy = helper.getBlockEntity(MASTER, SequencerBlockEntity.class);
                            assertSounds(helper, copy, 0, 0, 0, 0, "after loading");
                            helper.assertTrue(
                                    copy.isDark() && !copy.isPowered(), "lost the dark look");
                        })
                .thenSucceed();
    }

    /** A job still waiting for its first paid tick stays unpowered across a load. */
    public static void loadingDuringStallGraceDoesNotReplayPowerDown(GameTestHelper helper) {
        var machine = SequencerGameTests.placeAssembled(helper, MASTER);
        machine.setItem(SequencerMachine.SLOT_STORAGE, new ItemStack(ItemInit.SSD.get()));
        machine.setItem(SequencerMachine.SLOT_DNA_INPUT, rexTube());
        int charge = NublarConfig.machineBaseDrawFePerTick();
        machine.getEnergyStorage().setEnergy(charge);
        helper.startSequence()
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            helper.assertTrue(
                                    charge > 0 && charge < machine.powerDraw(),
                                    "the SSD must draw more than the idle threshold");
                            helper.assertTrue(
                                    !machine.isPowered() && !machine.isDark(),
                                    "not in the grace before NO_POWER");
                            replaceWithLoadedCopy(helper, machine);
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            var copy = helper.getBlockEntity(MASTER, SequencerBlockEntity.class);
                            assertSounds(helper, copy, 0, 0, 0, 0, "loaded during grace");
                            helper.assertValueEqual(
                                    copy.powerFlipGameTime(),
                                    SequencerBlockEntity.NO_POWER_FLIP,
                                    "power motion on load");
                            var energy = copy.getEnergyStorage();
                            energy.setEnergy(energy.getCapacity());
                        })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                helper.getBlockEntity(MASTER, SequencerBlockEntity.class)
                                        .isActive(),
                                "job did not start"))
                .thenExecute(() ->
                        replaceWithLoadedCopy(
                                helper, helper.getBlockEntity(MASTER, SequencerBlockEntity.class)))
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            var copy = helper.getBlockEntity(MASTER, SequencerBlockEntity.class);
                            helper.assertTrue(copy.isPowered() && copy.isActive(), "lost power");
                            assertSounds(helper, copy, 0, 0, 0, 0, "loaded while working");
                            helper.assertValueEqual(
                                    copy.powerFlipGameTime(),
                                    SequencerBlockEntity.NO_POWER_FLIP,
                                    "working power motion");
                        })
                .thenSucceed();
    }

    private static void replaceWithLoadedCopy(
            GameTestHelper helper, SequencerBlockEntity sequencer) {
        loadedFrom(helper, sequencer, saved(helper, sequencer));
    }

    /** Checks that a sound supplier gives the registered event with the id {@code expected}. */
    private static void assertEvent(
            GameTestHelper helper, Supplier<SoundEvent> sound, Identifier expected) {
        helper.assertValueEqual(sound.get().location(), expected, "event of the sound supplier");
    }

    /** Checks the start, sequencing-complete, synthesis-complete and power-down counts. */
    private static void assertSounds(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            int starts,
            int sequences,
            int syntheses,
            int powerDowns,
            String when) {
        assertPlayed(helper, sequencer, SequencerMachine.START_SOUND, starts, when);
        assertPlayed(helper, sequencer, SequencerMachine.FINISHED_SOUND, sequences, when);
        assertPlayed(helper, sequencer, SequencerMachine.SYNTHESIS_FINISHED_SOUND, syntheses, when);
        assertPlayed(helper, sequencer, SequencerMachine.POWER_DOWN_SOUND, powerDowns, when);
    }

    private static void assertPlayed(
            GameTestHelper helper,
            SequencerBlockEntity sequencer,
            Supplier<SoundEvent> sound,
            int count,
            String when) {
        helper.assertValueEqual(
                sequencer.soundsPlayed(sound), count, sound.get().location() + " sounds " + when);
    }
}
