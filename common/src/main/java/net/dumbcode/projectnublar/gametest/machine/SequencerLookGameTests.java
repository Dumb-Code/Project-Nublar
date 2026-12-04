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
 * the lit look (the texture with the glow mask) or the dark look (the dark texture, no glow). The
 * renderer reads the master's {@code ANIMATED} from the block state and the dark flag from the
 * update tag; the idle block model always shows the lit look.
 *
 * <p>Every test uses the herd arena template and {@code minecraft:default}. {@code GameTestInit}
 * registers the bodies, and {@code ModGameTestProvider} writes their test instances. The class
 * lives beside {@code SequencerGameTests}, so it names no package that this package does not
 * already depend on ({@code ArchitectureTest}).
 */
public final class SequencerLookGameTests {
    /** The master cell of the Sequencer with a Creative Generator beside it. */
    private static final BlockPos POWERED_MASTER =
            new BlockPos(6, MachineFrameworkGameTests.FLOOR_Y, 6);

    /** The master cell of the Sequencer with no power, far from the generator. */
    private static final BlockPos UNPOWERED_MASTER =
            new BlockPos(12, MachineFrameworkGameTests.FLOOR_Y, 6);

    private SequencerLookGameTests() {
        throw new AssertionError("No instances");
    }

    /**
     * Two rigged Sequencers synthesize and sequence: one with a Creative Generator beside it, one
     * with an empty buffer and no generator. The powered one works and is not dark; the unpowered
     * one goes dark ({@code NO_POWER}) once its power stall grace ends. Both masters are {@code
     * ANIMATED}, so the renderer draws them, and a fresh block entity loaded from each update tag,
     * as a client's, reads the same dark flag: the renderer draws the glow mask on the first and
     * the dark texture with no glow on the second.
     */
    public static void aPoweredSequencerIsNotDarkAndAnUnpoweredOneIs(GameTestHelper helper) {
        SequencerBlockEntity powered = placeRigged(helper, POWERED_MASTER);
        MachineFrameworkGameTests.placeCreativeGenerator(helper, POWERED_MASTER);
        SequencerBlockEntity unpowered = placeRigged(helper, UNPOWERED_MASTER);
        unpowered.getEnergyStorage().setEnergy(0);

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
     * loaded from its update tag reads the given dark flag, as the server's does.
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
}
