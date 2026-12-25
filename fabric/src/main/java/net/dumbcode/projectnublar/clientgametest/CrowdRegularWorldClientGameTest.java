package net.dumbcode.projectnublar.clientgametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * What the herds of {@link CrowdCostClientGameTest} cost in a regular world of a fixed seed, with
 * its hills, trees, water, caves and mobs. They stand in a clearing at the place where a new player
 * starts, seen from a little above the head of a player with the land up to the horizon behind
 * them, in 2560 x 1440 pixels: on Fancy with the 16 chunks that this preset has, and with every
 * graphics option at its most and 32 chunks. {@link FramePerformance} says what each number means.
 *
 * <p>Opt-in, as it takes long: the test runs only when the selection names it.
 */
public final class CrowdRegularWorldClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRunOptIn(getClass())) {
            CrowdCostClientGameTest.regularWorld(context);
        }
    }
}
