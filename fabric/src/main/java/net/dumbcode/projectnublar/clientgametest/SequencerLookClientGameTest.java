package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;

import net.dumbcode.projectnublar.block.entity.SequencerBlockEntity;
import net.dumbcode.projectnublar.block.entity.SequencerMachine;
import net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.Fixture;
import net.dumbcode.projectnublar.machine.MachineBlock;
import net.dumbcode.projectnublar.registry.BlockInit;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * F1.4 Task 7. The Sequencer's three looks, each at noon and at midnight, seen from the front.
 *
 * <p>{@code f14_t7_idle_unpowered_noon}, {@code _midnight}: an idle Sequencer with an empty buffer
 * and no generator, drawn by the unlit idle block model (the dark texture, no glow): the housing is
 * only a little darker than with power, and the lamps and the screens are off (D540). {@code
 * f14_t7_idle_powered_noon}, {@code _midnight}: the same Sequencer with a full buffer, drawn by the
 * lit idle block model (the texture and its glow faces). {@code f14_t7_working_noon}, {@code
 * _midnight}: the same Sequencer rigged and working beside a Creative Generator, drawn by the
 * renderer with its glow mask. The status panel shows above it in each picture.
 */
public final class SequencerLookClientGameTest implements FabricClientGameTest {
    /** The master cell; the cells reach west, south and up, so the front faces north. */
    private static final BlockPos MASTER = new BlockPos(4, -60, 0);

    /** The camera command: in front of the Sequencer, looking at its middle. */
    private static final String FRONT_VIEW =
            "execute anchored eyes run tp @p 4.0 -60 -3.2 facing 4.0 -59.2 1.0";

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = Fixture.createWorld(context)) {
            Fixture fixture = new Fixture(context, world);
            world.getServer()
                    .runOnServer(server -> {
                        MachineChainClientGameTest.placeSequencer(server.overworld(), MASTER);
                        // No generator and no charge: the idle Sequencer has no power.
                        server.overworld()
                                .setBlockAndUpdate(MASTER.east(), Blocks.AIR.defaultBlockState());
                        sequencer(server.overworld()).getEnergyStorage().setEnergy(0);
                    });
            waitForIdleLook(fixture, false);
            captureNoonAndMidnight(fixture, "f14_t7_idle_unpowered");

            world.getServer()
                    .runOnServer(server -> {
                        SequencerBlockEntity sequencer = sequencer(server.overworld());
                        sequencer
                                .getEnergyStorage()
                                .setEnergy(sequencer.getEnergyStorage().getCapacity());
                    });
            waitForIdleLook(fixture, true);
            captureNoonAndMidnight(fixture, "f14_t7_idle_powered");

            world.getServer()
                    .runOnServer(server -> {
                        server.overworld()
                                .setBlockAndUpdate(
                                        MASTER.east(),
                                        BlockInit.CREATIVE_GENERATOR.get().defaultBlockState());
                        SequencerBlockEntity sequencer = sequencer(server.overworld());
                        SequencerMachine.DEFINITION.rig().accept(sequencer);
                        sequencer.toggleSynth();
                    });
            context.waitFor(client -> {
                SequencerBlockEntity sequencer = sequencer(client.level);
                return sequencer.isActive()
                        && sequencer.isPowered()
                        && !sequencer.isDark()
                        && sequencer.getBlockState().getValue(MachineBlock.ANIMATED);
            });
            captureNoonAndMidnight(fixture, "f14_t7_working");
        }
    }

    /**
     * Waits until the server and the client show the idle Sequencer drawn by its block model with
     * the given power look, and the changed chunk is drawn again.
     */
    private static void waitForIdleLook(Fixture fixture, boolean powered) {
        fixture.world.getServer().waitFor(server -> showsIdleLook(server.overworld(), powered));
        fixture.context.waitFor(client -> showsIdleLook(client.level, powered));
        fixture.world.getConnection().waitForChunksRender();
    }

    private static boolean showsIdleLook(BlockGetter level, boolean powered) {
        SequencerBlockEntity sequencer = sequencer(level);
        return !sequencer.getBlockState().getValue(MachineBlock.ANIMATED)
                && sequencer.getBlockState().getValue(MachineBlock.POWERED) == powered
                && sequencer.isPowered() == powered
                && !sequencer.isDark();
    }

    /** Takes one picture at noon and one at midnight from the front. */
    private static void captureNoonAndMidnight(Fixture fixture, String name) {
        captureAt(fixture, "noon", name + "_noon");
        captureAt(fixture, "midnight", name + "_midnight");
    }

    private static void captureAt(Fixture fixture, String time, String screenshot) {
        fixture.command("time set " + time);
        fixture.command(FRONT_VIEW);
        fixture.world.getConnection().waitForClientboundPackets();
        fixture.world.getConnection().waitForChunksRender();
        fixture.context.waitTicks(2);
        ClientGameTestScreenshots.capture(fixture.context, screenshot);
    }

    private static SequencerBlockEntity sequencer(BlockGetter level) {
        BlockEntity blockEntity = level.getBlockEntity(MASTER);
        require(blockEntity instanceof SequencerBlockEntity, "Missing the Sequencer at " + MASTER);
        return (SequencerBlockEntity) blockEntity;
    }
}
