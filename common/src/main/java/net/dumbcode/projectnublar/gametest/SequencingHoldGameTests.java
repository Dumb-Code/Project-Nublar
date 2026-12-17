package net.dumbcode.projectnublar.gametest;

import static net.dumbcode.projectnublar.gametest.SequencingFixtures.FULL_PER_MILLE;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.MID_RUN_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.RULES_TICKS;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SECOND_MASTER;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SMALL_STACK;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.SSD_KEY;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertDna;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertForty;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertIssue;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.assertPlainTubes;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.configRunTicks;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.fullTubes;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.leftover;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.loadedFrom;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeHopper;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.placeWithSsd;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.progress;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.rexTube;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.samples;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.saved;
import static net.dumbcode.projectnublar.gametest.SequencingFixtures.storageName;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.gametest.machine.SequencerLookGameTests;
import net.dumbcode.projectnublar.machine.rule.MachineIssue;
import net.dumbcode.projectnublar.registry.ItemInit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/**
 * GameTests of a sequencing run that holds at its end (F1.4 Task 4): a leftover slot with no room
 * for the sample's empty item holds the run, which then draws nothing, uses no sample and raises
 * {@code OUTPUT_FULL}; the run ends as soon as the slot has room, also through a hopper; a hopper
 * that pushes the leftover item never fills the slot; and a running or held run survives a save.
 *
 * <p>The class lives in {@code gametest} for the reason that {@link SequencingGameTests} gives, and
 * shares its places and checks through {@link SequencingFixtures}. Every test uses the herd arena
 * template and {@code minecraft:default}. {@code GameTestInit} registers the bodies, and {@code
 * ModGameTestProvider} writes their test instances.
 */
public final class SequencingHoldGameTests {
    /** The ticks past a run's end by which a run with no room holds. */
    private static final int HOLD_TICKS = 10;

    /** The ticks after the leftover slot gets room by which a held run has ended. */
    private static final int HELD_END_TICKS = 2;

    private SequencingHoldGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * A full leftover slot (64 plain tubes) holds the run at its end: no item is replaced, no
     * sample is used, the drive gets nothing, {@code OUTPUT_FULL} is set and the screen shows a
     * whole run. When a tube leaves the slot, the run ends within {@link #HELD_END_TICKS} ticks,
     * not a whole run later.
     */
    public static void aFullLeftoverSlotHoldsTheRunAtItsEnd(GameTestHelper helper) {
        ItemStack fullSlot = fullTubes();
        assertHeldUntilRoom(helper, fullSlot, fullSlot.copyWithCount(fullSlot.getCount() - 1));
    }

    /**
     * A syringe in the leftover slot, with a tube sample, holds the run at its end in the same way:
     * the syringe is neither replaced nor grown. When the syringe leaves the slot, the run ends
     * within {@link #HELD_END_TICKS} ticks.
     */
    public static void anotherItemInTheLeftoverSlotHoldsTheRun(GameTestHelper helper) {
        assertHeldUntilRoom(helper, new ItemStack(ItemInit.SYRINGE.get()), ItemStack.EMPTY);
    }

    /**
     * Runs a tube sample on an SSD with {@code blocking} in the leftover slot, checks the hold,
     * then puts {@code withRoom} in the leftover slot and checks that the run ends at once.
     */
    private static void assertHeldUntilRoom(
            GameTestHelper helper, ItemStack blocking, ItemStack withRoom) {
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        ItemStack tube = rexTube();
        String id = storageName(tube);
        sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, blocking.copy());
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);

        helper.startSequence()
                .thenExecuteAfter(
                        configRunTicks(SSD_KEY)
                                + SequencerBlockEntity.ACTIVE_LOOK_TICKS
                                + HOLD_TICKS,
                        () -> {
                            assertHeld(helper, sequencer, id, blocking);
                            SequencerLookGameTests.assertAnimated(helper, sequencer);
                            sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, withRoom);
                        })
                .thenExecuteAfter(
                        HELD_END_TICKS,
                        () -> {
                            assertForty(helper, sequencer, id, "at room");
                            helper.assertTrue(
                                    sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                                    "the sample is still in the input slot");
                        })
                .thenSucceed();
    }

    /**
     * Checks a run that holds at its end: the drive has no DNA of {@code id}, the one sample is
     * still there, the leftover slot holds {@code blocking}, {@code OUTPUT_FULL} is set, the screen
     * shows a whole run and the Sequencer draws nothing.
     */
    private static void assertHeld(
            GameTestHelper helper, SequencerBlockEntity sequencer, String id, ItemStack blocking) {
        assertDna(helper, sequencer, id, 0, "while the run holds");
        helper.assertValueEqual(samples(sequencer), 1, "samples while the run holds");
        ItemStack leftover = leftover(sequencer);
        helper.assertTrue(
                ItemStack.matches(leftover, blocking),
                "the leftover slot holds " + leftover + ", not " + blocking);
        assertIssue(helper, sequencer, MachineIssue.OUTPUT_FULL);
        helper.assertValueEqual(
                progress(sequencer), FULL_PER_MILLE, "shown progress of a held run");
        var clock = sequencer.clock(SequencerMachine.SEQUENCE_TASK);
        helper.assertTrue(!clock.running() && clock.runTimeTicks() > 0, "held clock " + clock);
        helper.assertValueEqual(clock.ticksAtEdge(), clock.runTimeTicks(), "held meter ticks");
        helper.assertValueEqual(sequencer.powerDraw(), 0, "draw of a held run");
    }

    /**
     * A run held by a full leftover slot ends once a hopper under the master takes a tube out: the
     * drive gets the DNA, the sample is used, and the hopper and the leftover slot hold every tube.
     */
    public static void aHopperThatTakesTheLeftoverLetsTheRunEnd(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        ItemStack tube = rexTube();
        String id = storageName(tube);
        ItemStack fullSlot = fullTubes();
        sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, fullSlot.copy());
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube);
        // Placed once the run holds; in the floor layer, pointing at a floor block, it keeps what
        // it pulls.
        BlockPos taker = MASTER.below();

        helper.startSequence()
                .thenExecuteAfter(
                        configRunTicks(SSD_KEY) + HOLD_TICKS,
                        () -> {
                            placeHopper(helper, taker, Direction.WEST);
                            assertHeld(helper, sequencer, id, fullSlot);
                        })
                .thenWaitUntil(() -> assertForty(helper, sequencer, id, "at end"))
                .thenExecute(() -> {
                    int inSlot = leftover(sequencer).getCount();
                    int inHopper =
                            helper.getBlockEntity(taker, HopperBlockEntity.class)
                                    .countItem(ItemInit.TEST_TUBE_ITEM.get());
                    helper.assertValueEqual(
                            inSlot + inHopper,
                            fullSlot.getCount() + 1,
                            "tubes in the leftover slot and the hopper");
                    helper.assertTrue(
                            sequencer.getItem(SequencerMachine.SLOT_DNA_INPUT).isEmpty(),
                            "the sample is still in the input slot");
                })
                .thenSucceed();
    }

    /**
     * A hopper above the Sequencer that pushes plain tubes, the leftover item, never puts one into
     * the leftover slot, and no tube is lost: with 63 tubes in the leftover slot and two samples,
     * the first run ends (64 tubes) and the second holds at its end. No slot of the Sequencer takes
     * a plain tube, so every tube is in the leftover slot or in the hopper. The hopper does push:
     * its sugar goes in.
     */
    public static void aHopperThatRefillsTheLeftoverSlotNeverLosesAnItem(GameTestHelper helper) {
        SequencerBlockEntity sequencer = placeWithSsd(helper, MASTER);
        ItemStack tube = rexTube();
        String id = storageName(tube);
        ItemStack almostFull = new ItemStack(ItemInit.TEST_TUBE_ITEM.get());
        int stackLimit = almostFull.getMaxStackSize();
        almostFull.setCount(stackLimit - 1);
        sequencer.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, almostFull);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copyWithCount(2));
        HopperBlockEntity feeder = placeHopper(helper, MASTER.above(2), Direction.DOWN);
        feeder.setItem(0, new ItemStack(ItemInit.TEST_TUBE_ITEM.get(), SMALL_STACK));
        feeder.setItem(1, new ItemStack(Items.SUGAR));

        helper.startSequence()
                .thenExecuteAfter(
                        2 * configRunTicks(SSD_KEY) + HOLD_TICKS,
                        () -> {
                            ItemStack leftover = leftover(sequencer);
                            assertPlainTubes(helper, leftover, stackLimit, "the leftover slot");
                            helper.assertTrue(
                                    sequencer.getItem(SequencerMachine.SLOT_EMBRYO_INPUT).isEmpty(),
                                    "the embryo slot took a tube from the hopper");
                            helper.assertValueEqual(
                                    feeder.countItem(ItemInit.TEST_TUBE_ITEM.get()),
                                    SMALL_STACK,
                                    "tubes left in the hopper");
                            helper.assertValueEqual(
                                    feeder.countItem(Items.SUGAR), 0, "sugar left in the hopper");
                            helper.assertValueEqual(
                                    sequencer
                                            .sequencerData()
                                            .get(SequencerBlockEntity.DATA_SUGAR_LEVEL),
                                    1,
                                    "sugar in the Sequencer");
                            assertForty(helper, sequencer, id, "one run");
                            helper.assertValueEqual(samples(sequencer), 1, "samples left");
                            assertIssue(helper, sequencer, MachineIssue.OUTPUT_FULL);
                        })
                .thenSucceed();
    }

    /**
     * Two runs survive a save and a load into a fresh block entity. One is saved in the middle: the
     * fresh one has the same progress, goes on from there and ends. One is saved while it holds at
     * its end (a full leftover slot): the fresh one still holds with {@code OUTPUT_FULL}, and once
     * the leftover slot has room it ends within {@link #HELD_END_TICKS} ticks.
     */
    public static void theRunSurvivesASaveAndLoad(GameTestHelper helper) {
        int ssdTicks = configRunTicks(SSD_KEY);
        ItemStack tube = rexTube();
        String id = storageName(tube);
        SequencerBlockEntity running = placeWithSsd(helper, MASTER);
        running.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        SequencerBlockEntity held = placeWithSsd(helper, SECOND_MASTER);
        ItemStack fullSlot = fullTubes();
        held.setItem(SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT, fullSlot.copy());
        held.setItem(SequencerMachine.SLOT_DNA_INPUT, tube.copy());
        // The originals until the loads replace them: a step after a failed one still runs.
        SequencerBlockEntity[] loaded = {running, held};

        helper.startSequence()
                .thenExecuteAfter(
                        MID_RUN_TICKS,
                        () -> {
                            loaded[0] = loadedFrom(helper, running, saved(helper, running));
                            assertSameProgress(helper, running, loaded[0], "in the middle");
                        })
                .thenExecuteAfter(
                        ssdTicks - MID_RUN_TICKS + HOLD_TICKS,
                        () -> {
                            loaded[1] = loadedFrom(helper, held, saved(helper, held));
                            assertForty(helper, loaded[0], id, "loaded");
                            assertHeld(helper, held, id, fullSlot);
                            assertSameProgress(helper, held, loaded[1], "at a held end");
                        })
                .thenExecuteAfter(
                        RULES_TICKS,
                        () -> {
                            assertHeld(helper, loaded[1], id, fullSlot);
                            loaded[1].setItem(
                                    SequencerMachine.SLOT_EMPTY_VIAL_OUTPUT,
                                    fullSlot.copyWithCount(fullSlot.getCount() - 1));
                        })
                .thenExecuteAfter(
                        HELD_END_TICKS,
                        () -> assertForty(helper, loaded[1], id, "after the loaded hold got room"))
                .thenSucceed();
    }

    /** Checks that a loaded Sequencer shows the progress of the one that was saved, above 0. */
    private static void assertSameProgress(
            GameTestHelper helper,
            SequencerBlockEntity saved,
            SequencerBlockEntity loaded,
            String when) {
        helper.assertTrue(
                progress(saved) > 0 && progress(loaded) == progress(saved),
                "progress " + when + ": saved " + progress(saved) + ", loaded " + progress(loaded));
    }
}
