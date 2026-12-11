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
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeWithSsd;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.rexTube;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.storageName;

import java.util.function.Supplier;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.dumbcode.projectnublar.sequencer.SequencerSounds;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
 * eachsequencerstateplaysitsownevent} (3 + 200 + 40 + 30 ticks) and 320 for {@code
 * aheldrunplaysthefinishedsoundonlywhenitends} (200 + 10 + 2 ticks).
 */
public final class SequencerSoundGameTests {
    /** The ticks with no energy after which the Sequencer has set {@code NO_POWER}. */
    private static final int STALL_TICKS = 30;

    /** The ticks past a run's end by which a run with no room holds. */
    private static final int HOLD_TICKS = 10;

    /** The ticks after the leftover slot gets room by which a held run has ended. */
    private static final int HELD_END_TICKS = 2;

    /** Units of each solid ingredient consumed by one synthesis job. */
    private static final int SYNTHESIS_INGREDIENTS = 8;

    private SequencerSoundGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Each work state plays its own event, once, at its edge. A tube goes into a powered Sequencer
     * with an SSD: by the third tick the start sound has played once and nothing else. When the run
     * ends, the finished sound has played once. A second tube starts the work again, which plays
     * the start sound a second time. A synthesis job finishes during that second run and plays its
     * own event. In the middle of the sequencing run the power stops: once {@code NO_POWER} is set,
     * the power-down sound has played once, and the second run has played no finished sound. The
     * working loop never plays on the server. The counts are per supplier, so the test first checks
     * that each supplier gives its own event.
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
                            startSynthesis(sequencer);
                        })
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            assertSounds(helper, sequencer, 2, 1, 1, 0, "after synthesis");
                            helper.assertTrue(
                                    !sequencer
                                            .getItem(SequencerMachine.SLOT_DNA_TEST_TUBE_OUTPUT)
                                            .isEmpty(),
                                    "synthesis produced no output tube");
                            helper.setBlock(MASTER.east(), Blocks.AIR.defaultBlockState());
                            sequencer.getEnergyStorage().setEnergy(0);
                        })
                .thenExecuteAfter(
                        STALL_TICKS,
                        () -> {
                            assertIssue(helper, sequencer, MachineIssue.NO_POWER);
                            assertSounds(helper, sequencer, 2, 1, 1, 1, "with no power");
                            helper.assertValueEqual(
                                    sequencer.soundsPlayed(SequencerMachine.WORKING_SOUND),
                                    0,
                                    "working loops played on the server");
                        })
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

    private static void startSynthesis(SequencerBlockEntity sequencer) {
        sequencer.setItem(
                SequencerMachine.SLOT_CHIP, new ItemStack(ItemInit.DEV_COMPUTER_CHIP.get()));
        sequencer.setItem(SequencerMachine.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        sequencer.setItem(
                SequencerMachine.SLOT_BONE_MATTER,
                new ItemStack(Items.BONE_MEAL, SYNTHESIS_INGREDIENTS));
        sequencer.setItem(
                SequencerMachine.SLOT_SUGAR, new ItemStack(Items.SUGAR, SYNTHESIS_INGREDIENTS));
        sequencer.setItem(
                SequencerMachine.SLOT_PLANT_MATTER,
                new ItemStack(Items.OAK_LEAVES, SYNTHESIS_INGREDIENTS));
        sequencer.setItem(
                SequencerMachine.SLOT_EMPTY_TUBE_INPUT,
                new ItemStack(ItemInit.TEST_TUBE_ITEM.get()));
        sequencer.toggleSynth();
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
