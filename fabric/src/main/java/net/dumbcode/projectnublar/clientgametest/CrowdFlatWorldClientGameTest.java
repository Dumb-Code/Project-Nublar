package net.dumbcode.projectnublar.clientgametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * The walks and the stages of {@link CrowdRegularWorldClientGameTest} in the flat world of the
 * client tests, with the same window, graphics and camera.
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class CrowdFlatWorldClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRunOptIn(getClass())) {
            CrowdCostClientGameTest.flatWorld(context);
        }
    }
}
