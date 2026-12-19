package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import net.dumbcode.projectnublar.sequencer.rule.ScreenTimes;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.TagValueInput;

/**
 * GameTests of the Sequencer's looks (F1.4 Task 7): the synced values from which its renderer picks
 * the lit look (the texture with the glow mask) or the dark look (the dark texture, no glow), and
 * the block state from which an idle Sequencer's block model picks its lit or unlit look. The
 * renderer reads the master's {@code ANIMATED} from the block state and the powered and dark flags
 * from the update tag; the idle block model reads the master's {@code POWERED}.
 *
 * <p>Every test uses the herd arena template and {@code minecraft:default}. {@code GameTestInit}
 * registers the bodies, and {@code ModGameTestProvider} writes their test instances. The class
 * lives beside {@code SequencerGameTests}, so it names no package that this package does not
 * already depend on ({@code ArchitectureTest}).
 */
public final class SequencerLookGameTests {
    /** The master cell of the working Sequencer with a Creative Generator beside it. */
    private static final BlockPos POWERED_MASTER =
            new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The master cell of the Sequencer with work to do and no power, far from the generator. */
    private static final BlockPos UNPOWERED_MASTER =
            new BlockPos(12, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The master cell of the idle Sequencer with a full buffer. */
    private static final BlockPos IDLE_LIT_MASTER =
            new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 14);

    /** The master cell of the idle Sequencer with an empty buffer. */
    private static final BlockPos IDLE_UNLIT_MASTER =
            new BlockPos(12, MachineFrameworkGameTests.FLOOR_Y, 14);

    private static final String POWER_FLIP_TAG = "power_flip_time";

    private SequencerLookGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Four Sequencers. Two synthesize and sequence: one with a Creative Generator beside it, one
     * with no generator, whose buffer then empties. The powered one works and is not dark; the
     * unpowered one goes dark ({@code NO_POWER}) once its power stall grace ends. Both masters are
     * {@code ANIMATED}, so the renderer draws them, and a fresh block entity loaded from each
     * update tag, as a client's, reads the same flags: the renderer draws the glow mask on the
     * first and the dark texture with no glow on the second. Work changed no {@code POWERED} of the
     * working one's master.
     *
     * <p>Two idle ones have no input: one keeps its full buffer, one has an empty buffer. Neither
     * is {@code ANIMATED} or dark; the first's master is {@code POWERED} (the lit idle model), the
     * second's is not (the unlit idle model). A refill of the second turns its {@code POWERED} on
     * after two block changes. The renderer opens the screens on the edge, then the lit idle model
     * takes over at the end of the power-up.
     */
    public static void aPoweredSequencerIsNotDarkAndAnUnpoweredOneIs(GameTestHelper helper) {
        SequencerBlockEntity powered = placeRigged(helper, POWERED_MASTER);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, POWERED_MASTER);
        SequencerBlockEntity unpowered = placeRigged(helper, UNPOWERED_MASTER);
        SequencerBlockEntity idleLit = SequencerGameTests.placeAssembled(helper, IDLE_LIT_MASTER);
        SequencerBlockEntity idleUnlit =
                SequencerGameTests.placeAssembled(helper, IDLE_UNLIT_MASTER);
        idleUnlit.getEnergyStorage().setEnergy(0);
        int[] syncsBeforeRefill = new int[1];

        helper.startSequence()
                .thenWaitUntil(() -> {
                    SequencerGameTests.assertCanStart(helper, powered);
                    SequencerGameTests.assertCanStart(helper, unpowered);
                })
                .thenExecute(() -> {
                    helper.assertTrue(
                            powered.beginSynthesis(null) && unpowered.beginSynthesis(null),
                            "a Sequencer that can start did not begin");
                    unpowered.getEnergyStorage().setEnergy(0);
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                unpowered.isDark(), "the Sequencer with no power is not dark"))
                .thenExecute(() -> {
                    helper.assertTrue(
                            powered.isActive() && powered.isPowered(),
                            "the Sequencer with a generator does not work");
                    assertClientLook(helper, powered, false);
                    assertClientLook(helper, unpowered, true);
                    helper.assertTrue(
                            !powered.getBlockState().getValue(MachineBlock.POWERED),
                            "work changed POWERED of the working Sequencer's master");
                    assertIdleLook(helper, idleLit, true);
                    assertIdleLook(helper, idleUnlit, false);
                    syncsBeforeRefill[0] = idleUnlit.syncsSent();
                    idleUnlit
                            .getEnergyStorage()
                            .setEnergy(idleUnlit.getEnergyStorage().getCapacity());
                })
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                idleUnlit.getBlockState().getValue(MachineBlock.POWERED),
                                "the refilled idle Sequencer's master is not POWERED"))
                .thenExecute(() -> {
                    assertIdleLook(helper, idleUnlit, true);
                    helper.assertValueEqual(
                            idleUnlit.syncsSent(),
                            syncsBeforeRefill[0] + 2,
                            "block updates of the idle Sequencer's power edge");
                })
                .thenSucceed();
    }

    /**
     * Keeps a paused job visible past the work linger and throughout a later power-up and meter
     * load.
     */
    public static void aPoweredSequencerWithHeldProgressStaysAnimated(GameTestHelper helper) {
        SequencerBlockEntity machine = startSequencing(helper);
        pauseAfterProgress(helper, machine)
                .thenExecuteAfter(
                        MachineBlockEntity.ACTIVE_LOOK_TICKS,
                        () -> {
                            assertAnimated(helper, machine);
                            machine.getEnergyStorage().setEnergy(0);
                        })
                .thenWaitUntil(() -> assertIdleLook(helper, machine, false))
                .thenExecute(() ->
                        machine.getEnergyStorage()
                                .setEnergy(machine.getEnergyStorage().getCapacity()))
                .thenWaitUntil(() -> helper.assertTrue(machine.isPowered(), "power did not return"))
                .thenExecuteFor(
                        ScreenTimes.POWER_UP + ScreenTimes.METER_LOAD,
                        () -> assertAnimated(helper, machine))
                .thenExecute(() -> assertAnimated(helper, machine))
                .thenSucceed();
    }

    /** Draws every tick of an idle turn-off, then switches to the unlit idle model. */
    public static void anIdleSequencerThatLosesPowerIsAnimatedForTheTurnOffThenShowsTheUnlitModel(
            GameTestHelper helper) {
        SequencerBlockEntity machine = SequencerGameTests.placeAssembled(helper, IDLE_LIT_MASTER);
        helper.startSequence()
                .thenWaitUntil(() -> assertIdleLook(helper, machine, true))
                .thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> helper.assertTrue(!machine.isPowered(), "power did not fall"))
                .thenExecuteFor(ScreenTimes.TURN_OFF, () -> assertAnimated(helper, machine))
                .thenExecute(() -> assertIdleLook(helper, machine, false))
                .thenSucceed();
    }

    /** Draws every tick of an idle power-up, then switches to the lit idle model. */
    public static void powerBackKeepsTheSequencerAnimatedForThePowerUp(GameTestHelper helper) {
        SequencerBlockEntity machine = SequencerGameTests.placeAssembled(helper, IDLE_UNLIT_MASTER);
        machine.getEnergyStorage().setEnergy(0);
        helper.startSequence()
                .thenExecuteAfter(
                        ScreenTimes.TURN_OFF,
                        () -> {
                            assertIdleLook(helper, machine, false);
                            machine.getEnergyStorage()
                                    .setEnergy(machine.getEnergyStorage().getCapacity());
                        })
                .thenWaitUntil(() -> helper.assertTrue(machine.isPowered(), "power did not rise"))
                .thenExecute(() ->
                        helper.assertValueEqual(
                                machine.powerFlipGameTime(),
                                helper.getLevel().getGameTime(),
                                "tick of the power-up"))
                .thenExecuteFor(ScreenTimes.POWER_UP, () -> assertAnimated(helper, machine))
                .thenExecute(() -> {
                    assertIdleLook(helper, machine, true);
                    helper.assertValueEqual(
                            helper.getLevel().getGameTime() - machine.powerFlipGameTime(),
                            (long) ScreenTimes.POWER_UP,
                            "age of the settled power-up");
                })
                .thenSucceed();
    }

    /**
     * Sends the server's edge tick to clients and starts a saved machine or an older tag with no
     * edge.
     */
    public static void thePowerFlipTimeIsInTheUpdateTagAndNotInTheSave(GameTestHelper helper) {
        SequencerBlockEntity machine = SequencerGameTests.placeAssembled(helper, IDLE_LIT_MASTER);
        SequencerBlockEntity copy =
                new SequencerBlockEntity(machine.getBlockPos(), machine.getBlockState());
        helper.startSequence()
                .thenWaitUntil(() -> assertIdleLook(helper, machine, true))
                .thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> helper.assertTrue(!machine.isPowered(), "power did not fall"))
                .thenExecute(() -> {
                    var registries = helper.getLevel().registryAccess();
                    CompoundTag update = machine.getUpdateTag(registries);
                    CompoundTag sync = update.getCompoundOrEmpty("sync");
                    helper.assertValueEqual(
                            sync.getLongOr(POWER_FLIP_TAG, MachineBlockEntity.NO_POWER_FLIP),
                            helper.getLevel().getGameTime(),
                            "server tick of the power cut");
                    helper.assertValueEqual(
                            copy.powerFlipGameTime(),
                            MachineBlockEntity.NO_POWER_FLIP,
                            "new machine's flip");
                    loadTag(helper, copy, update);
                    helper.assertValueEqual(
                            copy.powerFlipGameTime(),
                            machine.powerFlipGameTime(),
                            "client tick of the power cut");
                    CompoundTag save = machine.saveWithoutMetadata(registries);
                    helper.assertTrue(
                            !save.contains(POWER_FLIP_TAG) && !save.contains("sync"),
                            "power flip in the save");
                    loadTag(helper, copy, save);
                    helper.assertValueEqual(
                            copy.powerFlipGameTime(),
                            MachineBlockEntity.NO_POWER_FLIP,
                            "loaded machine's flip");
                    loadTag(helper, copy, update);
                    sync.remove(POWER_FLIP_TAG);
                    loadTag(helper, copy, update);
                    helper.assertValueEqual(
                            copy.powerFlipGameTime(),
                            MachineBlockEntity.NO_POWER_FLIP,
                            "older update tag's flip");
                })
                .thenSucceed();
    }

    /** Counts both block-state changes and tag-only updates across a steady powered pause. */
    public static void aSequencerWithHeldProgressSendsNoUpdatePerTick(GameTestHelper helper) {
        SequencerBlockEntity machine = startSequencing(helper);
        int[] sent = new int[1];
        pauseAfterProgress(helper, machine)
                .thenExecuteAfter(
                        MachineBlockEntity.SYNC_DELAY_TICKS, () -> sent[0] = machine.syncsSent())
                .thenExecuteAfter(
                        MachineBlockEntity.ACTIVE_LOOK_TICKS,
                        () ->
                                helper.assertValueEqual(
                                        machine.syncsSent(),
                                        sent[0],
                                        "updates while progress held"))
                .thenSucceed();
    }

    /** Freezes the clock on a power cut and advances the same job on the first paid tick. */
    public static void aStoppedJobKeepsItsProgressInItsClock(GameTestHelper helper) {
        SequencerBlockEntity machine = startSequencing(helper);
        int task = SequencerMachine.SEQUENCE_TASK;
        int[] held = new int[1];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                machine.tasks().get(task).progressTicks() > 0, "job did not start"))
                .thenExecute(() -> machine.getEnergyStorage().setEnergy(0))
                .thenWaitUntil(() -> helper.assertTrue(machine.isDark(), "job did not stall"))
                .thenExecute(() -> {
                    held[0] = machine.tasks().get(task).progressTicks();
                    RunClock clock = machine.clock(task);
                    helper.assertTrue(!clock.running() && held[0] > 0, "stopped clock at " + clock);
                    helper.assertValueEqual(clock.ticksAtEdge(), held[0], "clock's held progress");
                    SequencerBlockEntity copy =
                            new SequencerBlockEntity(
                                    machine.getBlockPos(), machine.getBlockState());
                    MachineFrameworkGameTests.assertUpdateTagRoundTrip(
                            helper, machine, copy, List.of(m -> m.clock(task)));
                    machine.getEnergyStorage().setEnergy(machine.getEnergyStorage().getCapacity());
                })
                .thenExecuteAfter(
                        1,
                        () ->
                                helper.assertValueEqual(
                                        machine.tasks().get(task).progressTicks(),
                                        held[0] + 1,
                                        "progress on the first tick with power"))
                .thenSucceed();
    }

    /** Power returns to a stalled job without changing the master's animated block state. */
    public static void aWorkingSequencerSyncsItsPowerFlipImmediately(GameTestHelper helper) {
        var machine = startSequencing(helper);
        machine.getEnergyStorage().setEnergy(0);
        assertImmediatePowerSync(helper, machine, true);
    }

    /** Even an idle Processor stays animated, so the flip itself must send its update. */
    public static void aProcessorSyncsItsPowerFlipImmediately(GameTestHelper helper) {
        var machine = ProcessorFixtures.place(helper, POWERED_MASTER);
        machine.getEnergyStorage().setEnergy(0);
        assertImmediatePowerSync(helper, machine, false);
    }

    private static void assertImmediatePowerSync(
            GameTestHelper helper, MachineBlockEntity machine, boolean working) {
        int[] before = new int[1];
        helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                !machine.isPowered() && machine.isDark() == working,
                                "before power-up"))
                .thenExecuteAfter(
                        MachineBlockEntity.SYNC_DELAY_TICKS + 1,
                        () -> {
                            helper.assertTrue(
                                    machine.getBlockState().getValue(MachineBlock.ANIMATED),
                                    "renderer off before the flip");
                            before[0] = machine.syncsSent();
                            var energy = machine.getEnergyStorage();
                            energy.setEnergy(energy.getCapacity());
                        })
                .thenWaitUntil(() -> helper.assertTrue(machine.isPowered(), "power did not rise"))
                .thenExecute(() -> {
                    helper.assertValueEqual(machine.isActive(), working, "work at the flip");
                    helper.assertValueEqual(
                            machine.syncsSent(), before[0] + 1, "syncs at the flip");
                    var sync =
                            machine.getUpdateTag(helper.getLevel().registryAccess())
                                    .getCompoundOrEmpty("sync");
                    helper.assertValueEqual(
                            sync.getLongOr(POWER_FLIP_TAG, MachineBlockEntity.NO_POWER_FLIP),
                            helper.getLevel().getGameTime(),
                            "tick of the synced flip");
                })
                .thenExecuteAfter(
                        MachineBlockEntity.SYNC_DELAY_TICKS + 1,
                        () ->
                                helper.assertValueEqual(
                                        machine.syncsSent(), before[0] + 1, "duplicate flip sync"))
                .thenSucceed();
    }

    private static SequencerBlockEntity startSequencing(GameTestHelper helper) {
        SequencerBlockEntity machine = SequencerGameTests.placeAssembled(helper, POWERED_MASTER);
        SequencerMachine.DEFINITION.rig().accept(machine);
        return machine;
    }

    private static GameTestSequence pauseAfterProgress(
            GameTestHelper helper, SequencerBlockEntity machine) {
        int task = SequencerMachine.SEQUENCE_TASK;
        return helper.startSequence()
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                machine.tasks().get(task).progressTicks() > 0, "job did not start"))
                .thenExecute(
                        () -> machine.setItem(SequencerMachine.SLOT_DNA_INPUT, ItemStack.EMPTY))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                !machine.isActive()
                                        && machine.isPowered()
                                        && machine.tasks().get(task).progressTicks() > 0,
                                "no powered pause with progress"));
    }

    /** Checks that the renderer still draws the Sequencer, including during a held run. */
    public static void assertAnimated(GameTestHelper helper, SequencerBlockEntity machine) {
        helper.assertTrue(
                machine.getBlockState().getValue(MachineBlock.ANIMATED), "renderer is off");
    }

    private static void loadTag(GameTestHelper helper, SequencerBlockEntity copy, CompoundTag tag) {
        copy.loadWithComponents(
                TagValueInput.create(
                        ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), tag));
    }

    /** Places a finished Sequencer with the inputs of both jobs; its synthesis is still off. */
    private static SequencerBlockEntity placeRigged(GameTestHelper helper, BlockPos master) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, master);
        SequencerMachine.rigSynthesis(sequencer);
        sequencer.setItem(SequencerMachine.SLOT_DNA_INPUT, SequencerMachine.rigOtherSample());
        return sequencer;
    }

    /**
     * Checks that the renderer draws the Sequencer ({@code ANIMATED}) and that a fresh block entity
     * loaded from its update tag reads the given dark flag and the same powered flag, as the
     * server's does.
     */
    private static void assertClientLook(
            GameTestHelper helper, SequencerBlockEntity sequencer, boolean dark) {
        String which = dark ? "the Sequencer with no power" : "the powered Sequencer";
        helper.assertTrue(
                sequencer.getBlockState().getValue(MachineBlock.ANIMATED),
                "the renderer does not draw " + which);
        helper.assertTrue(sequencer.isDark() == dark, which + ": dark is " + sequencer.isDark());
        SequencerBlockEntity client =
                new SequencerBlockEntity(sequencer.getBlockPos(), sequencer.getBlockState());
        List<Function<MachineBlockEntity, Object>> readers =
                List.of(MachineBlockEntity::isDark, MachineBlockEntity::isPowered);
        MachineFrameworkGameTests.assertUpdateTagRoundTrip(helper, sequencer, client, readers);
    }

    /**
     * Checks that the block model draws the idle Sequencer (no {@code ANIMATED}, not dark) and that
     * its master's {@code POWERED} and its powered flag both equal {@code lit}.
     */
    private static void assertIdleLook(
            GameTestHelper helper, SequencerBlockEntity sequencer, boolean lit) {
        String which = lit ? "the idle Sequencer with power" : "the idle Sequencer with no power";
        helper.assertTrue(
                !sequencer.getBlockState().getValue(MachineBlock.ANIMATED) && !sequencer.isDark(),
                "the block model does not draw " + which);
        helper.assertTrue(
                sequencer.getBlockState().getValue(MachineBlock.POWERED) == lit
                        && sequencer.isPowered() == lit,
                which
                        + ": POWERED is "
                        + sequencer.getBlockState().getValue(MachineBlock.POWERED)
                        + ", powered flag "
                        + sequencer.isPowered());
    }
}
