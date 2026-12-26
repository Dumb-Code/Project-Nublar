package net.dumbcode.projectnublar.clientgametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Duration;
import jdk.jfr.Recording;
import net.dumbcode.projectnublar.clientgametest.ProcessorScene.Restore;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Where the time of a frame goes with 100 Gallimimus and with 100 Brachiosaurus in view: a regular
 * world, 2560 x 1440 pixels and every graphics setting at its most. {@link FramePerformance} logs
 * the lines. Each view comes a second time with a recording of the Flight Recorder, which has a
 * sample of each thread every millisecond; the files are in the run folder, {@code profile_*.jfr}.
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class CrowdProfileClientGameTest implements FabricClientGameTest {
    private static final Duration SAMPLE_PERIOD = Duration.ofMillis(1);

    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRunOptIn(getClass())) {
            CrowdCostClientGameTest.profile(context, name -> record(context, name));
        }
    }

    private static Restore record(ClientGameTestContext context, String name) {
        Path folder = context.computeOnClient(client -> client.gameDirectory.toPath());
        Recording recording = new Recording();
        recording.enable("jdk.ExecutionSample").withPeriod(SAMPLE_PERIOD);
        recording.enable("jdk.NativeMethodSample").withPeriod(SAMPLE_PERIOD);
        recording.start();
        return () -> {
            try (recording) {
                recording.stop();
                recording.dump(folder.resolve("profile_" + name + ".jfr"));
            } catch (IOException exception) {
                throw new UncheckedIOException("Cannot save the recording " + name, exception);
            }
        };
    }
}
