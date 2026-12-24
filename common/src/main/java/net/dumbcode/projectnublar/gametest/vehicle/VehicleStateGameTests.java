package net.dumbcode.projectnublar.gametest.vehicle;

import java.util.ArrayList;
import java.util.List;
import net.dumbcode.projectnublar.Constants;
import net.dumbcode.projectnublar.entity.vehicle.VehicleEntity;
import net.dumbcode.projectnublar.entity.vehicle.VehicleKind;
import net.dumbcode.projectnublar.entity.vehicle.VehicleSeats;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarInput;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.network.c2s.VehicleStatePayload;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundMoveEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/**
 * The GameTests of what a driver's client tells about his car, and of the packets that a second
 * player, the observer, gets of it (F4.3). A state packet goes through the payload's own handler,
 * as it does when it comes from a client.
 */
public final class VehicleStateGameTests {
    private static final BlockPos MIDDLE = new BlockPos(12, 1, 12);
    private static final BlockPos BESIDE = new BlockPos(4, 1, 4);

    /** Gas in a charged drift to the left: a mix of bits that no other synced value has. */
    private static final int DRIFTING =
            CarModel.GAS | CarModel.STEER_LEFT | CarModel.DRIFT_LEFT | CarModel.CHARGE_SMALL;

    private VehicleStateGameTests() {
        throw new AssertionError("No instances");
    }

    public static void theDriversStateReachesAnObserverAsBitsAndRoll(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected observer = VehicleTestRig.connectedPlayer(helper, BESIDE);
        helper.startSequence()
                .thenWaitUntil(() -> assertSees(helper, observer, jeep))
                .thenExecuteAfter(
                        2,
                        () -> {
                            observer.sent().clear();
                            tell(driver, jeep, DRIFTING, 12.5F, VehicleStatePayload.NO_LANDING);
                            helper.assertValueEqual(driverBits(jeep), DRIFTING, "the bits");
                            helper.assertValueEqual(jeep.roll(), 12.5F, "the roll");
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            List<Object> values = syncedValues(observer, jeep);
                            helper.assertTrue(
                                    hasDriverBits(values, DRIFTING), "he got no bits: " + values);
                            helper.assertTrue(values.contains(12.5F), "he got no roll: " + values);
                            // The state stays until the driver tells a new one.
                            helper.assertValueEqual(driverBits(jeep), DRIFTING, "the bits later");
                        })
                .thenSucceed();
    }

    public static void aStatePacketOfAPassengerOrFromOutsideChangesNothing(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected passenger = VehicleTestRig.connectedPlayer(helper, BESIDE);
        VehicleTestRig.Connected outside = VehicleTestRig.connectedPlayer(helper, BESIDE.east(2));
        jeep.setRider(1, passenger.player());
        tell(driver, jeep, CarModel.GAS, 0.0F, VehicleStatePayload.NO_LANDING);

        tell(passenger, jeep, DRIFTING, 20.0F, VehicleStatePayload.NO_LANDING);
        tell(outside, jeep, DRIFTING, 20.0F, VehicleStatePayload.NO_LANDING);
        helper.assertValueEqual(driverBits(jeep), CarModel.GAS, "the bits of the driver");
        helper.assertValueEqual(jeep.roll(), 0.0F, "the roll of the driver");
        helper.succeed();
    }

    public static void aRollOfNinetyDegreesIsClamped(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        tell(driver, jeep, CarModel.AIR, 90.0F, VehicleStatePayload.NO_LANDING);
        helper.assertValueEqual(jeep.roll(), 32.0F, "the roll to the left");
        tell(driver, jeep, CarModel.AIR, -90.0F, VehicleStatePayload.NO_LANDING);
        helper.assertValueEqual(jeep.roll(), -32.0F, "the roll to the right");
        helper.succeed();
    }

    /** Nine packets that a slow connection brings at once cost the observer one packet. */
    public static void nineStatePacketsInOneTickEndWithTheLastOne(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected observer = VehicleTestRig.connectedPlayer(helper, BESIDE);
        helper.startSequence()
                .thenWaitUntil(() -> assertSees(helper, observer, jeep))
                .thenExecuteAfter(
                        2,
                        () -> {
                            observer.sent().clear();
                            for (int packet = 1; packet <= 8; packet++) {
                                tell(driver, jeep, packet, packet, VehicleStatePayload.NO_LANDING);
                            }
                            tell(driver, jeep, DRIFTING, 9.0F, VehicleStatePayload.NO_LANDING);
                            helper.assertValueEqual(driverBits(jeep), DRIFTING, "the bits");
                            helper.assertValueEqual(jeep.roll(), 9.0F, "the roll");
                        })
                .thenExecuteAfter(
                        3,
                        () -> {
                            long packets =
                                    observer.sent().stream()
                                            .filter(packet -> hasDataOf(packet, jeep))
                                            .count();
                            helper.assertValueEqual(packets, 1L, "data packets of the Jeep");
                            List<Object> values = syncedValues(observer, jeep);
                            helper.assertTrue(
                                    hasDriverBits(values, DRIFTING) && values.contains(9.0F),
                                    "he got " + values);
                        })
                .thenSucceed();
    }

    public static void aBadLandingInTheStateReachesAnObserverAsItsEvent(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected observer = VehicleTestRig.connectedPlayer(helper, BESIDE);
        helper.startSequence()
                .thenWaitUntil(() -> assertSees(helper, observer, jeep))
                .thenExecuteAfter(
                        2,
                        () -> {
                            observer.sent().clear();
                            tell(driver, jeep, 0, 0.0F, VehicleStatePayload.NO_LANDING);
                            assertEvents(helper, observer, jeep, List.of());
                            tell(driver, jeep, 0, 0.0F, VehicleStatePayload.BAD_LANDING);
                            assertEvents(helper, observer, jeep, List.of((byte) 67));
                        })
                .thenExecuteAfter(
                        1,
                        () -> {
                            tell(driver, jeep, 0, 0.0F, VehicleStatePayload.GOOD_LANDING);
                            assertEvents(helper, observer, jeep, List.of((byte) 67, (byte) 66));
                        })
                .thenSucceed();
    }

    /** A changed client cannot fill the ears of everybody near; its other values still count. */
    public static void nineLandingsInOneTickReachAnObserverAsTheFirstOne(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        VehicleTestRig.Connected observer = VehicleTestRig.connectedPlayer(helper, BESIDE);
        helper.startSequence()
                .thenWaitUntil(() -> assertSees(helper, observer, jeep))
                .thenExecuteAfter(
                        2,
                        () -> {
                            observer.sent().clear();
                            tell(driver, jeep, 0, 0.0F, VehicleStatePayload.BAD_LANDING);
                            for (int packet = 2; packet <= 9; packet++) {
                                tell(driver, jeep, packet, 0.0F, VehicleStatePayload.GOOD_LANDING);
                            }
                            assertEvents(helper, observer, jeep, List.of((byte) 67));
                            helper.assertValueEqual(driverBits(jeep), 9, "the bits");
                        })
                .thenSucceed();
    }

    /** Seats 0 and 2 are on the left side of a Jeep, and 1 and 3 on the right one. */
    public static void gettingInAndOutMovesTheDoorOfTheSeatsSide(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected observer = VehicleTestRig.connectedPlayer(helper, BESIDE);
        helper.startSequence()
                .thenWaitUntil(() -> assertSees(helper, observer, jeep))
                .thenExecute(() -> {
                    observer.sent().clear();
                    Player[] players = new Player[4];
                    for (int seat = 0; seat < players.length; seat++) {
                        players[seat] = helper.makeMockPlayer(GameType.SURVIVAL);
                        VehicleSeats.board(jeep, players[seat]);
                    }
                    byte left = 64;
                    byte right = 65;
                    assertEvents(helper, observer, jeep, List.of(left, right, left, right));

                    observer.sent().clear();
                    players[2].stopRiding();
                    // A change of the seat inside the car moves no door: he gets out rear left.
                    VehicleSeats.next(jeep, players[1]);
                    players[1].stopRiding();
                    players[3].stopRiding();
                    players[0].stopRiding();
                    assertEvents(helper, observer, jeep, List.of(left, left, right, left));
                })
                .thenSucceed();
    }

    /** Also under the soft top, where the rear seats are lower. The Jeep looks to the south. */
    public static void eachRearRiderOfAJeepGetsOutOnHisOwnSide(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        for (int variation = 1; variation <= 2; variation++) {
            jeep.setVariation(variation);
            assertGetsOutAt(helper, jeep, 2, new Vec3(1.985, 0.0, -1.67));
            assertGetsOutAt(helper, jeep, 3, new Vec3(-1.985, 0.0, -1.67));
        }
        helper.succeed();
    }

    private static void assertGetsOutAt(
            GameTestHelper helper, VehicleEntity jeep, int seat, Vec3 expected) {
        Player rider = helper.makeMockPlayer(GameType.SURVIVAL);
        jeep.setRider(seat, rider);
        helper.assertValueEqual(jeep.seatOf(rider), seat, "his seat");
        rider.stopRiding();
        Vec3 found = rider.position().subtract(jeep.position());
        helper.assertTrue(
                found.closerThan(expected, 1.0E-4),
                "from seat " + seat + " he gets out at " + found + ", not at " + expected);
    }

    /** The lights belong to the server: a driver's packet switches them neither on nor off. */
    public static void theStateDoesNotChangeTheLightsBit(GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 0.0F);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        boolean before = jeep.flag(VehicleEntity.LIGHTS);
        int withLights = DRIFTING | VehicleEntity.LIGHTS;
        tell(driver, jeep, withLights, 0.0F, VehicleStatePayload.NO_LANDING);
        helper.assertValueEqual(jeep.flag(VehicleEntity.LIGHTS), before, "the lights");

        writeFlags(helper, jeep, withLights);
        tell(driver, jeep, CarModel.GAS, 0.0F, VehicleStatePayload.NO_LANDING);
        helper.assertTrue(jeep.flag(VehicleEntity.LIGHTS), "the state put the lights out");
        helper.assertValueEqual(driverBits(jeep), CarModel.GAS, "the bits of the driver");
        helper.succeed();
    }

    /**
     * He holds the gas for a second, which gives about 12 blocks per second at a top speed of 28,
     * and gets out. The server goes on from the speed that it measured itself.
     */
    public static void aConnectedDriverWhoGetsOutAtSpeedLeavesAJeepThatRollsOnTheSameWay(
            GameTestHelper helper) {
        VehicleDriveGameTests.layRoad(helper, 64);
        VehicleEntity jeep =
                VehicleDriveGameTests.onRoad(helper, VehicleKind.JEEP, 8.5, 12.5, -90.0F, 0.0);
        VehicleTestRig.Connected driver = VehicleTestRig.connectedDriver(helper, jeep);
        double[] leftAt = new double[1];
        helper.startSequence()
                .thenIdle(2)
                .thenExecuteFor(20, () -> driver.honestTicks(CarInput.GAS, 1))
                .thenExecute(() -> {
                    leftAt[0] = VehicleDriveGameTests.place(helper, jeep).x;
                    helper.assertTrue(leftAt[0] > 14.0, "he drove only to x " + leftAt[0]);
                    driver.player().stopRiding();
                    helper.assertTrue(jeep.driver() == null, "he is still in");
                })
                .thenExecuteAfter(
                        2,
                        () -> {
                            double speed = jeep.car().speed;
                            helper.assertTrue(
                                    speed > 10.5 && speed < 12.2, "it rolls on at " + speed);
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertValueEqual(jeep.car().speed, 0.0, "the speed at the end");
                            Vec3 end = VehicleDriveGameTests.place(helper, jeep);
                            double way = end.x - leftAt[0];
                            helper.assertTrue(way > 19.0 && way < 26.0, "it rolled on for " + way);
                            helper.assertTrue(
                                    Math.abs(end.z - 12.5) < 1.0E-3, "it left its line: " + end);
                        })
                .thenSucceed();
    }

    /** Vanilla sends the place of a still entity now and then; it must be the same place. */
    public static void aParkedJeepSendsNoNublarPayloadAndNoChangedPlaceInAHundredTicks(
            GameTestHelper helper) {
        VehicleEntity jeep = VehicleTestRig.built(helper, VehicleKind.JEEP, MIDDLE, 30.0F);
        VehicleTestRig.Connected observer = VehicleTestRig.connectedPlayer(helper, BESIDE);
        Vec3[] parkedAt = new Vec3[1];
        helper.startSequence()
                .thenWaitUntil(() -> assertSees(helper, observer, jeep))
                .thenExecuteAfter(
                        20,
                        () -> {
                            observer.sent().clear();
                            parkedAt[0] = jeep.position();
                        })
                .thenExecuteAfter(
                        100,
                        () -> {
                            helper.assertTrue(
                                    jeep.position().equals(parkedAt[0]), "the Jeep has moved");
                            for (Packet<?> packet : observer.sent()) {
                                assertTellsNothingNew(helper, packet, jeep, parkedAt[0]);
                            }
                        })
                .thenSucceed();
    }

    // ---- Helpers ----

    /** Sends a state as the client of a player does. */
    private static void tell(
            VehicleTestRig.Connected sender,
            VehicleEntity vehicle,
            int bits,
            float roll,
            byte landing) {
        new VehicleStatePayload(vehicle.getId(), bits, roll, landing).handle(sender.player());
    }

    private static int driverBits(VehicleEntity vehicle) {
        return vehicle.flags() & VehicleEntity.DRIVER_BITS;
    }

    /** Tells if a player got these driver bits; the lights and the winch have bits of their own. */
    private static boolean hasDriverBits(List<Object> values, int bits) {
        return values.stream()
                .anyMatch(
                        value ->
                                value instanceof Integer flags
                                        && (flags & VehicleEntity.DRIVER_BITS) == bits);
    }

    private static void assertSees(
            GameTestHelper helper, VehicleTestRig.Connected observer, VehicleEntity vehicle) {
        helper.assertTrue(
                observer.sent().stream()
                        .anyMatch(packet ->
                                packet instanceof ClientboundAddEntityPacket add
                                        && add.getId() == vehicle.getId()),
                "the observer does not see the vehicle yet");
    }

    private static boolean hasDataOf(Packet<?> packet, VehicleEntity vehicle) {
        return packet instanceof ClientboundSetEntityDataPacket data
                && data.id() == vehicle.getId();
    }

    /** Returns every synced value of a vehicle that a player got. */
    private static List<Object> syncedValues(
            VehicleTestRig.Connected player, VehicleEntity vehicle) {
        List<Object> values = new ArrayList<>();
        for (Packet<?> packet : player.sent()) {
            if (packet instanceof ClientboundSetEntityDataPacket data
                    && data.id() == vehicle.getId()) {
                data.packedItems().forEach(item -> values.add(item.value()));
            }
        }
        return values;
    }

    /** Checks the ids of all events of a vehicle that a player got, the oldest first. */
    private static void assertEvents(
            GameTestHelper helper,
            VehicleTestRig.Connected player,
            VehicleEntity vehicle,
            List<Byte> expected) {
        List<Byte> events = new ArrayList<>();
        for (Packet<?> packet : player.sent()) {
            if (packet instanceof ClientboundEntityEventPacket event
                    && event.getEntity(helper.getLevel()) == vehicle) {
                events.add(event.getEventId());
            }
        }
        helper.assertValueEqual(events, expected, "the events of the vehicle");
    }

    /**
     * Writes all state bits at once, as a client does with a data packet. Nothing outside the
     * vehicles can switch the server's own bits.
     */
    private static void writeFlags(GameTestHelper helper, VehicleEntity vehicle, int wanted) {
        Integer now = vehicle.flags();
        for (SynchedEntityData.DataValue<?> item : vehicle.getEntityData().getNonDefaultValues()) {
            if (now.equals(item.value())) {
                vehicle.getEntityData().assignValues(List.of(withValue(item, wanted)));
                helper.assertValueEqual(vehicle.flags(), wanted, "the state bits of the test");
                return;
            }
        }
        helper.fail("no synced value holds the state bits " + now);
    }

    /** The caller has seen that the value is a whole number, so the cast is safe. */
    @SuppressWarnings("unchecked")
    private static SynchedEntityData.DataValue<Integer> withValue(
            SynchedEntityData.DataValue<?> item, int value) {
        SynchedEntityData.DataValue<Integer> number = (SynchedEntityData.DataValue<Integer>) item;
        return new SynchedEntityData.DataValue<>(number.id(), number.serializer(), value);
    }

    private static void assertTellsNothingNew(
            GameTestHelper helper, Packet<?> packet, VehicleEntity vehicle, Vec3 place) {
        switch (packet) {
            case ClientboundCustomPayloadPacket custom -> {
                // The payloads of the vehicles; other parts of the mod may talk to a player.
                String id = custom.payload().type().id().toString();
                helper.assertFalse(
                        id.startsWith(Constants.MODID + ":vehicle"), "the payload " + id);
            }
            case ClientboundMoveEntityPacket move
                    when move.getEntity(helper.getLevel()) == vehicle -> {
                helper.assertTrue(
                        move.getXa() == 0 && move.getYa() == 0 && move.getZa() == 0,
                        "a packet moves the parked Jeep");
                helper.assertFalse(move.hasRotation(), "a packet turns the parked Jeep");
            }
            case ClientboundEntityPositionSyncPacket sync when sync.id() == vehicle.getId() ->
                    helper.assertTrue(
                            sync.values().position().equals(place),
                            "the Jeep is told to be at " + sync.values().position());
            case ClientboundSetEntityDataPacket data when data.id() == vehicle.getId() ->
                    helper.fail("the parked Jeep has a new state: " + data.packedItems());
            default -> {
                // Of other entities and of the world.
            }
        }
    }
}
