package net.dumbcode.projectnublar.clientgametest;

import static net.dumbcode.projectnublar.clientgametest.MachineAssemblyClientGameTest.require;
import static net.dumbcode.projectnublar.clientgametest.ProcessorScene.MASTER;

import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.block.entity.ProcessorBlockEntity;
import net.dumbcode.projectnublar.gametest.machine.ProcessorFixtures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;

/**
 * F1.3 P16. The server half of the machine gate (D285): four working Processors add less than 2 ms
 * to the server tick.
 *
 * <p>The test reads the server's smoothed tick time three times, 20 seconds apart, in the empty
 * flat world. Then it places four Processors with a Creative Generator each, starts their runs at
 * the normal four-minute run time and reads three times again. The gate compares the two medians.
 * At each reading of the second part all four machines must be at work, and each must have made
 * progress in nearly every tick since the reading before, so the number is never that of four idle
 * machines. The tick time holds only the server's own work: neither the wait for the next tick nor
 * the client is part of it.
 *
 * <p>No picture. The log has one line that starts with "F1.3 P16 machine gate" with the two
 * medians, the difference and the limit in milliseconds.
 */
public final class ProcessorGateClientGameTest implements FabricClientGameTest {
    private static final int MACHINES = 4;
    private static final int SPACING_BLOCKS = 4;
    private static final int READINGS = 3;
    private static final int TICKS_BETWEEN_READINGS = 400;

    /** The ticks between two readings that may pass without progress: packets and the start. */
    private static final int MISSED_TICKS = 10;

    private static final float LIMIT_MS = 2.0F;
    private static final List<BlockPos> MASTERS =
            IntStream.range(0, MACHINES)
                    .mapToObj(index -> MASTER.east(SPACING_BLOCKS * index))
                    .toList();

    @Override
    public void runTest(ClientGameTestContext context) {
        if (!ClientGameTestSelection.shouldRun(getClass())) {
            return;
        }
        try (TestSingleplayerContext world = ProcessorScene.createWorld(context)) {
            ProcessorScene scene = new ProcessorScene(context, world);
            // The first seconds of a world load chunks and compile code.
            context.waitTicks(TICKS_BETWEEN_READINGS);
            float without = median(scene, List.of());

            MASTERS.forEach(master -> {
                scene.place(master);
                scene.power(master);
            });
            world.getServer()
                    .runOnServer(server ->
                            MASTERS.forEach(master -> {
                                var machine = ProcessorScene.machine(server.overworld(), master);
                                machine.definition().rig().accept(machine);
                            }));
            world.getServer()
                    .waitFor(server ->
                            MASTERS.stream()
                                    .allMatch(master ->
                                            server.overworld().getBlockEntity(master)
                                                            instanceof ProcessorBlockEntity machine
                                                    && machine.isActive()));
            float with = median(scene, MASTERS);

            float added = with - without;
            Constants.LOG.info(
                    "F1.3 P16 machine gate: median server tick {} ms without Processors, {} ms with"
                            + " four working Processors, {} ms added, limit {} ms",
                    without,
                    with,
                    added,
                    LIMIT_MS);
            require(
                    added < LIMIT_MS,
                    "Four working Processors add " + added + " ms to the server tick");
        }
    }

    /** Returns the median of the readings, with a proof at each that the machines work. */
    private static float median(ProcessorScene scene, List<BlockPos> working) {
        var server = scene.world.getServer();
        float[] readings = new float[READINGS];
        for (int i = 0; i < READINGS; i++) {
            List<Integer> before = server.computeOnServer(s -> progress(s, working));
            scene.context.waitTicks(TICKS_BETWEEN_READINGS);
            readings[i] = server.computeOnServer(MinecraftServer::getCurrentSmoothedTickTime);
            List<Integer> after = server.computeOnServer(s -> progress(s, working));
            for (int machine = 0; machine < working.size(); machine++) {
                int worked = after.get(machine) - before.get(machine);
                require(
                        worked >= TICKS_BETWEEN_READINGS - MISSED_TICKS,
                        "Machine "
                                + machine
                                + " worked only "
                                + worked
                                + " of "
                                + TICKS_BETWEEN_READINGS
                                + " ticks before reading "
                                + i);
            }
        }
        require(
                readings[0] > 0 && readings[1] > 0 && readings[2] > 0,
                "The server gave no tick time: " + Arrays.toString(readings));
        Constants.LOG.info(
                "F1.3 P16 readings with {} Processors: {} ms",
                working.size(),
                Arrays.toString(readings));
        Arrays.sort(readings);
        return readings[READINGS / 2];
    }

    private static List<Integer> progress(MinecraftServer server, List<BlockPos> working) {
        return working.stream()
                .map(master -> {
                    var machine = ProcessorScene.machine(server.overworld(), master);
                    require(machine.isActive(), "The Processor at " + master + " does not work");
                    return ProcessorFixtures.progress(machine);
                })
                .toList();
    }
}
