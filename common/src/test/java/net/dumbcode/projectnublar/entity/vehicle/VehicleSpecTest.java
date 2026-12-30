package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.dumbcode.projectnublar.entity.api.ParkVehicle;
import net.dumbcode.projectnublar.entity.vehicle.rule.CarModel;
import net.dumbcode.projectnublar.entity.vehicle.rule.VehicleHandling;
import org.junit.jupiter.api.Test;

/** The measures of the Jeep and the truck against the exported models and against each other. */
class VehicleSpecTest {
    /** The table gives two decimals, and the models were measured to three. */
    private static final double MEASURE = 0.02;

    private static final double EXACT = 1.0E-9;

    /** A yaw is a float, so a turned place is this exact, in blocks. */
    private static final double TURNED = 1.0E-6;

    /** A save file names a part by its bit, so no bit of a part may ever move. */
    @Test
    void theDoorBitsComeAfterTheSeatsAndNoOldBitMoves() {
        VehicleSpec jeep = VehicleSpec.JEEP;
        assertEquals(8, jeep.partCount());
        assertEquals(0b1111_1111, jeep.allParts());
        assertEquals(4, jeep.wheelCount());
        assertEquals(1, jeep.wheelBit(0));
        assertEquals(4, jeep.wheelBit(3));
        assertEquals(5, jeep.seatsBit());
        assertEquals(6, jeep.doorBit(true));
        assertEquals(7, jeep.doorBit(false));
        assertEquals(-1, jeep.cabBit());
        assertEquals(-1, jeep.deckBit());

        VehicleSpec truck = VehicleSpec.TRUCK;
        assertEquals(12, truck.partCount());
        assertEquals(0b1111_1111_1111, truck.allParts());
        assertEquals(6, truck.wheelCount());
        assertEquals(1, truck.wheelBit(0));
        assertEquals(6, truck.wheelBit(5));
        assertEquals(7, truck.cabBit());
        assertEquals(8, truck.deckBit());
        assertEquals(9, truck.seatsBit());
        assertEquals(10, truck.doorBit(true));
        assertEquals(11, truck.doorBit(false));
    }

    @Test
    void aVehicleWithNoDoorIsComplete() {
        VehicleSpec jeep = VehicleSpec.JEEP;
        assertEquals(0b11_1111, jeep.requiredParts());
        assertTrue(jeep.isComplete(0b11_1111));
        assertTrue(jeep.isComplete(0b1011_1111), "a Jeep with one door");
        assertTrue(jeep.isComplete(jeep.allParts()));
        assertFalse(jeep.isComplete(0b1101_1111), "a Jeep with no seats is not finished");

        VehicleSpec truck = VehicleSpec.TRUCK;
        assertEquals(0b11_1111_1111, truck.requiredParts());
        assertTrue(truck.isComplete(0b11_1111_1111));
        assertFalse(truck.isComplete(0b11_1111), "a truck needs more parts than a Jeep");
        assertFalse(truck.isComplete(0b1110_1111_1111), "a truck with no deck is not finished");
    }

    @Test
    void aTruckDoorNeedsTheCabAndAJeepDoorTheBody() {
        for (boolean left : new boolean[] {true, false}) {
            assertEquals(0b1, VehicleSpec.JEEP.needs(VehicleSpec.JEEP.doorBit(left)));
            assertEquals(0b1000_0001, VehicleSpec.TRUCK.needs(VehicleSpec.TRUCK.doorBit(left)));
        }
        assertEquals(0b1_1111, VehicleSpec.JEEP.needs(5), "the seats need no door");
        assertEquals(0b1000_0001, VehicleSpec.TRUCK.needs(9), "the seats need no door");
    }

    @Test
    void theFrontSlicesOfATruckWithNoCabAreOnePointNineHigh() {
        VehicleSpec truck = VehicleSpec.TRUCK;
        int chassis = 0b00_0111_1111;
        int withCab = 0b00_1111_1111;
        assertFalse(truck.closedRoof(1, chassis));
        assertTrue(truck.closedRoof(1, withCab));
        for (int index = 0; index < 14; index++) {
            VehicleSpec.Section section = truck.sections().get(index);
            boolean cab = index < 4;
            assertEquals(cab ? 1.9 : 1.94, section.top(false), EXACT, "section " + index);
            assertEquals(cab ? 3.81 : 1.94, section.top(true), EXACT, "section " + index);
            assertEquals(cab ? 0.4 : 0.9, section.bottom(), EXACT, "section " + index);
        }
        assertEquals(1.9, truck.topAt(0.0, false), EXACT);
        assertEquals(3.81, truck.topAt(0.0, true), EXACT);
        assertEquals(1.94, truck.topAt(-9.0, true), EXACT);
    }

    /** Bits 1 to 4 are the wheels of a Jeep, bits 1 to 6 those of a truck. */
    @Test
    void everySectionReachesTheGroundUntilTheLastWheelIsOn() {
        assertFalse(VehicleSpec.JEEP.hasAllWheels(0b00_0001));
        assertFalse(VehicleSpec.JEEP.hasAllWheels(0b11_1011), "one wheel in the middle is missing");
        assertTrue(VehicleSpec.JEEP.hasAllWheels(0b01_1111), "the seats do not count");
        assertFalse(VehicleSpec.TRUCK.hasAllWheels(0b11_1011_1111), "the last wheel is missing");
        assertTrue(VehicleSpec.TRUCK.hasAllWheels(0b00_0111_1111), "cab and deck do not count");
        for (VehicleSpec spec : List.of(VehicleSpec.JEEP, VehicleSpec.TRUCK)) {
            for (VehicleSpec.Section section : spec.sections()) {
                assertEquals(0.0, section.bottom(false), EXACT);
                assertTrue(section.bottom(true) >= 0.4, "nothing passes under " + section);
            }
        }
        assertEquals(0.9, VehicleSpec.TRUCK.sections().getLast().bottom(true), EXACT);
    }

    @Test
    void onlyTheSoftTopClosesTheJeepAndRaisesItsRearSlices() {
        VehicleSpec jeep = VehicleSpec.JEEP;
        assertFalse(jeep.closedRoof(1, 0b11_1111));
        assertTrue(jeep.closedRoof(2, 0b11_1111));
        assertFalse(jeep.closedRoof(3, 0b11_1111));
        assertEquals(1.75, jeep.topAt(2.0, true), EXACT, "the hood");
        assertEquals(2.66, jeep.topAt(-2.0, true), EXACT, "the closed roof");
        assertEquals(1.75, jeep.topAt(-2.0, false), EXACT, "the open rear");
        assertEquals(1.14, jeep.seatUp(0, 1), EXACT);
        assertEquals(1.12, jeep.seatUp(0, 2), EXACT);
        assertEquals(1.12, jeep.seatUp(1, 2), EXACT);
    }

    @Test
    void theSectionsOfEachVehicleCoverItsLengthAndWidthWithNoGap() {
        assertCovers(VehicleSpec.JEEP, 8);
        assertCovers(VehicleSpec.TRUCK, 14);
    }

    @Test
    void theWheelbaseIsTheDistanceOfItsAxles() {
        VehicleSpec jeep = VehicleSpec.JEEP;
        assertEquals(1.69 + 1.69, jeep.wheelbase(), MEASURE);
        assertEquals(-1.69, jeep.rearPoint(), EXACT);
        assertEquals(1.69 + 1.69, jeep.baseline(), MEASURE);

        // The truck turns about the middle of its two rear axles, at -6.00 and -7.82.
        VehicleSpec truck = VehicleSpec.TRUCK;
        assertEquals(-6.91, truck.rearPoint(), EXACT);
        assertEquals(-0.50 + 6.91, truck.wheelbase(), EXACT);
        assertEquals(-0.50 + 7.82, truck.baseline(), EXACT);
    }

    @Test
    void theWheelsStandInTheOrderOfTheirBonesAndOnlyTheFrontOnesSteer() {
        double[] forward = VehicleSpec.TRUCK.wheelForward();
        double[] left = VehicleSpec.TRUCK.wheelLeft();
        double[] expectedForward = {-0.50, -6.00, -7.82, -0.50, -6.00, -7.82};
        boolean[] steers = {true, false, false, true, false, false};
        for (int wheel = 0; wheel < 6; wheel++) {
            assertEquals(expectedForward[wheel], forward[wheel], EXACT, "wheel " + wheel);
            assertEquals(wheel < 3 ? 1.37 : -1.37, left[wheel], EXACT, "wheel " + wheel);
            assertEquals(steers[wheel], VehicleSpec.TRUCK.steers(wheel), "wheel " + wheel);
        }
        assertTrue(VehicleSpec.JEEP.steers(0));
        assertFalse(VehicleSpec.JEEP.steers(1));
        assertTrue(VehicleSpec.JEEP.steers(2));
        assertFalse(VehicleSpec.JEEP.steers(3));
    }

    @Test
    void theJeepHasFourSeatsAndTheTruckTwo() {
        assertEquals(4, VehicleSpec.JEEP.seats().size());
        assertEquals(2, VehicleSpec.TRUCK.seats().size());
    }

    /** A save file names a seat by its number, so seat 2 stays the one behind the driver. */
    @Test
    void theTwoRearSeatsAreSideBySideZeroPointNineFourApart() {
        List<VehicleSpec.Point> seats = VehicleSpec.JEEP.seats();
        VehicleSpec.Point rearLeft = seats.get(2);
        VehicleSpec.Point rearRight = seats.get(3);
        assertEquals(0.47, rearLeft.left(), EXACT);
        assertEquals(0.94, rearLeft.left() - rearRight.left(), EXACT);
        for (int seat = 2; seat < 4; seat++) {
            assertEquals(-1.67, seats.get(seat).forward(), EXACT, "seat " + seat);
            assertEquals(1.38, VehicleSpec.JEEP.seatUp(seat, 1), EXACT, "seat " + seat);
            assertEquals(1.32, VehicleSpec.JEEP.seatUp(seat, 2), EXACT, "seat " + seat);
        }
    }

    @Test
    void everySeatIsInsideTheBody() {
        for (VehicleSpec spec : List.of(VehicleSpec.JEEP, VehicleSpec.TRUCK)) {
            // Two players sit side by side, and a player is 0.6 wide.
            for (int seat = 0; seat < spec.seats().size(); seat += 2) {
                VehicleSpec.Point left = spec.seats().get(seat);
                VehicleSpec.Point right = spec.seats().get(seat + 1);
                assertEquals(left.forward(), right.forward(), EXACT, "seat " + seat);
                assertEquals(left.left(), -right.left(), EXACT, "seat " + seat);
                assertTrue(left.left() - right.left() > 0.6, "seat " + seat);
            }
            for (VehicleSpec.Point seat : spec.seats()) {
                assertTrue(seat.forward() < spec.nose() && seat.forward() > spec.tail());
                assertTrue(Math.abs(seat.left()) < spec.bodyWidth() / 2.0);
                assertTrue(seat.up() > spec.wheelRadius() && seat.up() < spec.height(1));
            }
            assertTrue(spec.seats().getFirst().left() > 0.0, "the driver sits on the left");
        }
    }

    @Test
    void theTruckHasNoWinch() {
        assertNull(VehicleSpec.TRUCK.winchPoint());
        assertEquals(0.0, VehicleHandling.TRUCK_START.extras().winchRange(), EXACT);
        assertNotNull(VehicleSpec.JEEP.winchPoint());
        assertEquals(VehicleSpec.JEEP.nose(), VehicleSpec.JEEP.winchPoint().forward(), EXACT);
    }

    @Test
    void onlyTheTwoJeepsWithRollBarsOrASoftTopHaveRoofLamps() {
        assertEquals(4, VehicleSpec.JEEP.roofLamps(1).size());
        assertEquals(VehicleSpec.JEEP.roofLamps(1), VehicleSpec.JEEP.roofLamps(2));
        assertEquals(List.of(), VehicleSpec.JEEP.roofLamps(3));
        assertEquals(List.of(), VehicleSpec.TRUCK.roofLamps(1));
    }

    /** Yaw 0 looks to the south, where east is to the left; yaw 90 looks to the west. */
    @Test
    void aPlaceOnTheVehicleTurnsWithItsYaw() {
        assertEquals(0.5, VehicleSpec.offsetX(2.0, 0.5, 0.0F), EXACT);
        assertEquals(2.0, VehicleSpec.offsetZ(2.0, 0.5, 0.0F), EXACT);
        assertEquals(-2.0, VehicleSpec.offsetX(2.0, 0.5, 90.0F), EXACT);
        assertEquals(0.5, VehicleSpec.offsetZ(2.0, 0.5, 90.0F), EXACT);
    }

    /** A place 2 blocks ahead and half a block to the left, seen from the world and back. */
    @Test
    void aPlaceInTheWorldTurnsBackIntoTheVehiclesFrame() {
        assertBothWays(0.0F, 0.5, 2.0);
        assertBothWays(90.0F, -2.0, 0.5);
        // The sine of this yaw is -0.6 and its cosine is -0.8.
        assertBothWays(-143.1301F, 0.8, -1.9);
    }

    private static void assertBothWays(float yaw, double x, double z) {
        assertEquals(2.0, VehicleSpec.forwardOf(x, z, yaw), TURNED, "forward at yaw " + yaw);
        assertEquals(0.5, VehicleSpec.leftOf(x, z, yaw), TURNED, "left at yaw " + yaw);
        assertEquals(x, VehicleSpec.offsetX(2.0, 0.5, yaw), TURNED, "x at yaw " + yaw);
        assertEquals(z, VehicleSpec.offsetZ(2.0, 0.5, yaw), TURNED, "z at yaw " + yaw);
    }

    /** A path search looks for the vehicles that stand so near ({@code ParkedVehicles}). */
    @Test
    void noSolidBoxReachesFartherThanAPathSearchLooks() {
        for (VehicleSpec spec : List.of(VehicleSpec.JEEP, VehicleSpec.TRUCK)) {
            for (VehicleSpec.Section section : spec.sections()) {
                double middle = Math.hypot(section.forward(), section.left());
                assertTrue(middle + section.size() / 2.0 <= ParkVehicle.REACH_BLOCKS);
            }
        }
    }

    /** {@code ClientPacketListener.handleEntityEvent} keeps 21, 35 and 63 for vanilla entities. */
    @Test
    void noEntityEventIdIsOneThatTheVanillaClientKeeps() {
        List<Byte> ids =
                List.of(
                        VehicleEntity.EVENT_DOOR_LEFT,
                        VehicleEntity.EVENT_DOOR_RIGHT,
                        VehicleEntity.EVENT_LANDING,
                        VehicleEntity.EVENT_BAD_LANDING);
        assertEquals(4, ids.stream().distinct().count());
        for (byte kept : new byte[] {21, 35, 63}) {
            assertFalse(ids.contains(kept), "the client keeps the event " + kept);
        }
    }

    @Test
    void theServersOwnBitsAreNoDriverBits() {
        int lowest = 2 * CarModel.AIR - 1;
        assertEquals(lowest | CarModel.SIDE_FALL, VehicleEntity.DRIVER_BITS);
        assertEquals(16, Integer.bitCount(VehicleEntity.DRIVER_BITS));
        int serverBits = VehicleEntity.LIGHTS | VehicleEntity.WINCH_PULL | VehicleEntity.RADIO_ON;
        assertEquals(3, Integer.bitCount(serverBits));
        assertEquals(0, serverBits & VehicleEntity.DRIVER_BITS);
    }

    /** Checks the outer edges, and that neither the slices nor the two sides leave a gap. */
    private static void assertCovers(VehicleSpec spec, int count) {
        List<VehicleSpec.Section> sections = spec.sections();
        assertEquals(count, sections.size());
        for (int index = 0; index < count; index += 2) {
            VehicleSpec.Section left = sections.get(index);
            VehicleSpec.Section right = sections.get(index + 1);
            double half = left.size() / 2.0;
            assertEquals(left.forward(), right.forward(), EXACT, "slice " + index / 2);
            assertTrue(left.left() - half < right.left() + half, "a gap between the sides");
            assertTrue(left.left() + half >= spec.bodyWidth() / 2.0 - MEASURE, "the left edge");
            assertTrue(right.left() - half <= -spec.bodyWidth() / 2.0 + MEASURE, "the right edge");
            if (index + 2 < count) {
                VehicleSpec.Section next = sections.get(index + 2);
                assertTrue(
                        next.forward() + half > left.forward() - half,
                        "a gap behind slice " + index / 2);
            }
        }
        VehicleSpec.Section first = sections.getFirst();
        VehicleSpec.Section last = sections.getLast();
        assertEquals(spec.nose(), first.forward() + first.size() / 2.0, MEASURE, "the nose");
        assertEquals(spec.tail(), last.forward() - last.size() / 2.0, MEASURE, "the tail");
        assertEquals(spec.length(), spec.nose() - spec.tail(), MEASURE, "the length");
    }
}
