package net.dumbcode.projectnublar.gametest.vehicle;

import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.world.phys.Vec3;

/**
 * A vehicle that stands is at the same place for everybody who sees it, down to the last digit. A
 * player walks against it on his own client, and the server sets him back when its own body is only
 * a hair further out. Vanilla's small move packets round the place and, by up to 1.4 degrees, the
 * yaw; at the tail of a truck that is 0.2 block.
 *
 * <p>Each test plays the packets that a player on foot got, as his client does, and looks where the
 * vehicle is for him.
 */
public final class VehicleExactPoseGameTests {
    private static final int TRACK_LENGTH = 64;

    /** A yaw that vanilla's packets cannot hold: they give -53.4. */
    private static final float UNEVEN_YAW = -52.7F;

    private static final BlockPos TRUCK_PLACE = new BlockPos(12, 1, 14);
    private static final BlockPos WATCHER = new BlockPos(20, 1, 5);

    private VehicleExactPoseGameTests() {
        throw new AssertionError("No instances");
    }

    /** The server runs this truck. It drives a curve and rolls out with the wheels turned. */
    public static void aWatcherHasTheExactPlaceAndYawOfATruckThatHasRolledOut(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity truck =
                VehicleDriveGameTests.onRoad(
                        helper, VehicleKind.TRUCK, 20.5, 11.5, UNEVEN_YAW, 0.0);
        VehicleTestRig.Connected watcher = VehicleTestRig.connectedPlayer(helper, WATCHER);
        VehicleTestRig.mockDriver(helper, truck);
        Vec3 start = truck.position();
        helper.startSequence()
                .thenExecuteAfter(2, () -> VehicleTestRig.hold(truck, CarInput.GAS | CarInput.LEFT))
                .thenExecuteAfter(20, () -> VehicleTestRig.hold(truck, CarInput.LEFT))
                .thenWaitUntil(() ->
                        helper.assertTrue(
                                truck.car().speed == 0.0, "it rolls: " + truck.car().speed))
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertDroveACurve(helper, truck, start);
                            assertSeenWhereItIs(helper, watcher, truck);
                        })
                .thenSucceed();
    }

    /** A client runs this Jeep, so its place changes between two ticks of the vehicle. */
    public static void aWatcherHasTheExactPlaceAndYawOfAJeepThatItsDriverHasParked(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, TRACK_LENGTH);
        VehicleEntity jeep =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.JEEP, 20.5, 11.5, UNEVEN_YAW, 0.0);
        VehicleTestRig.Connected watcher = VehicleTestRig.connectedPlayer(helper, WATCHER);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        Vec3 start = jeep.position();
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(15, () -> driver.honestTicks(CarInput.GAS | CarInput.LEFT, 1))
                .thenExecuteFor(12, () -> driver.honestTicks(CarInput.HANDBRAKE, 1))
                .thenExecuteFor(40, () -> driver.honestTicks(0, 1))
                .thenExecuteAfter(
                        3,
                        () -> {
                            assertDroveACurve(helper, jeep, start);
                            assertSeenWhereItIs(helper, watcher, jeep);
                            driver.player().stopRiding();
                        })
                .thenExecuteAfter(10, () -> assertSeenWhereItIs(helper, watcher, jeep))
                .thenSucceed();
    }

    /** The packet that adds it has a rounded yaw. After that a parked truck costs no packet. */
    public static void aNewWatcherOfAParkedTruckGetsItsExactYawOnceAndThenNothing(
            GameTestHelper helper) {
        VehicleEntity truck =
                VehicleTestRig.built(helper, VehicleKind.TRUCK, TRUCK_PLACE, UNEVEN_YAW);
        VehicleTestRig.Connected[] watcher = new VehicleTestRig.Connected[1];
        helper.startSequence()
                .thenExecuteAfter(
                        10, () -> watcher[0] = VehicleTestRig.connectedPlayer(helper, WATCHER))
                .thenExecuteAfter(
                        5,
                        () -> {
                            assertSeenWhereItIs(helper, watcher[0], truck);
                            helper.assertValueEqual(
                                    exactPackets(watcher[0], truck), 1, "exact packets for him");
                            watcher[0].sent().clear();
                        })
                .thenExecuteAfter(
                        40,
                        () ->
                                helper.assertValueEqual(
                                        exactPackets(watcher[0], truck),
                                        0,
                                        "exact packets of a parked truck"))
                .thenSucceed();
    }

    private static void assertDroveACurve(
            GameTestHelper helper, VehicleEntity vehicle, Vec3 start) {
        double way = vehicle.position().distanceTo(start);
        helper.assertTrue(way > 1.0, "it drove only " + way + " blocks");
        float turned = Math.abs(vehicle.getYRot() - UNEVEN_YAW);
        helper.assertTrue(turned > 3.0F, "it turned only by " + turned);
    }

    private static int exactPackets(VehicleTestRig.Connected watcher, VehicleEntity vehicle) {
        int found = 0;
        for (Packet<?> packet : watcher.sent()) {
            if (packet instanceof ClientboundEntityPositionSyncPacket sync
                    && sync.id() == vehicle.getId()) {
                found++;
            }
        }
        return found;
    }

    /** Plays the packets as {@code ClientPacketListener} does. */
    private static void assertSeenWhereItIs(
            GameTestHelper helper, VehicleTestRig.Connected watcher, VehicleEntity vehicle) {
        VecDeltaCodec place = new VecDeltaCodec();
        float yaw = Float.NaN;
        for (Packet<?> packet : watcher.sent()) {
            switch (packet) {
                case ClientboundAddEntityPacket add when add.getId() == vehicle.getId() -> {
                    place.setBase(new Vec3(add.getX(), add.getY(), add.getZ()));
                    yaw = add.getYRot();
                }
                case ClientboundMoveEntityPacket move
                        when move.getEntity(helper.getLevel()) == vehicle -> {
                    if (move.hasPosition()) {
                        place.setBase(place.decode(move.getXa(), move.getYa(), move.getZa()));
                    }
                    if (move.hasRotation()) {
                        yaw = move.getYRot();
                    }
                }
                case ClientboundEntityPositionSyncPacket sync when sync.id() == vehicle.getId() -> {
                    place.setBase(sync.values().position());
                    yaw = sync.values().yRot();
                }
                default -> {
                    // Of other entities and of the world.
                }
            }
        }
        helper.assertValueEqual(place.getBase(), vehicle.position(), "its place for the watcher");
        helper.assertValueEqual(yaw, vehicle.getYRot(), "its yaw for the watcher");
    }
}
