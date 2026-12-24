package net.dumbcode.projectnublar.clientgametest;

import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/**
 * Scene 4, part 3 (F4.3, D1189): the truck over the side edges of a ramp. The drives, the checks
 * and what a correct picture shows are those of {@link VehicleEdgeClientGameTest}; the files are
 * {@code f43_edge_truck_over}, {@code _down}, {@code _other}, {@code _fall} and {@code _tyre}. The
 * truck is long: its rear axles go over the edge long after its cab.
 */
public final class VehicleEdgeTruckClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        if (ClientGameTestSelection.shouldRun(getClass())) {
            VehicleEdgeClientGameTest.run(context, VehicleKind.TRUCK);
        }
    }
}
