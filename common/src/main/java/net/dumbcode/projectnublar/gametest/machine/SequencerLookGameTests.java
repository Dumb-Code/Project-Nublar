package net.dumbcode.projectnublar.gametest.machine;

import java.util.List;
import java.util.function.Function;
import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.machine.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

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

    private SequencerLookGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Four Sequencers. Two rigged ones synthesize and sequence: one with a Creative Generator
     * beside it, one with an empty buffer and no generator. The powered one works and is not dark;
     * the unpowered one goes dark ({@code NO_POWER}) once its power stall grace ends. Both masters
     * are {@code ANIMATED}, so the renderer draws them, and a fresh block entity loaded from each
     * update tag, as a client's, reads the same flags: the renderer draws the glow mask on the
     * first and the dark texture with no glow on the second. Work changed no {@code POWERED} of the
     * working one's master.
     *
     * <p>Two idle ones have no input: one keeps its full buffer, one has an empty buffer. Neither
     * is {@code ANIMATED} or dark; the first's master is {@code POWERED} (the lit idle model), the
     * second's is not (the unlit idle model). A refill of the second turns its {@code POWERED} on
     * in one block change, and it stays idle.
     */
    public static void aPoweredSequencerIsNotDarkAndAnUnpoweredOneIs(GameTestHelper helper) {
        SequencerBlockEntity powered = placeRigged(helper, POWERED_MASTER);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, POWERED_MASTER);
        SequencerBlockEntity unpowered = placeRigged(helper, UNPOWERED_MASTER);
        unpowered.getEnergyStorage().setEnergy(0);
        SequencerBlockEntity idleLit = SequencerGameTests.placeAssembled(helper, IDLE_LIT_MASTER);
        SequencerBlockEntity idleUnlit =
                SequencerGameTests.placeAssembled(helper, IDLE_UNLIT_MASTER);
        idleUnlit.getEnergyStorage().setEnergy(0);
        int[] syncsBeforeRefill = new int[1];

        helper.startSequence()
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
                            syncsBeforeRefill[0] + 1,
                            "block updates of the idle Sequencer's power edge");
                })
                .thenSucceed();
    }

    /** Places a finished Sequencer and rigs it with both jobs' inputs, synthesis switched on. */
    private static SequencerBlockEntity placeRigged(GameTestHelper helper, BlockPos master) {
        SequencerBlockEntity sequencer = SequencerGameTests.placeAssembled(helper, master);
        SequencerMachine.DEFINITION.rig().accept(sequencer);
        sequencer.toggleSynth();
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
