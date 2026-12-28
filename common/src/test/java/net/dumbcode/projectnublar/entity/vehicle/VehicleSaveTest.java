package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The order of the parts that comes out of a save. The Wrench takes them off from the end, so a
 * part must stand behind each one that it needs.
 *
 * <p>The part bits: 0 the body; Jeep 1 to 4 the wheels, 5 the seats, 6 and 7 the doors; truck 1 to
 * 6 the wheels, 7 the cab, 8 the deck, 9 the seats, 10 and 11 the doors.
 */
class VehicleSaveTest {
    private static final int EVERY_PART = -1;

    @Test
    void anOrderInWhichThePartsCanGoOnStaysAsItIsSaved() {
        assertEquals(
                bits(0, 7, 11, 9, 3, 8, 1, 6, 2, 10, 5, 4),
                VehicleSave.partsOf(
                        VehicleSpec.TRUCK, EVERY_PART, bits(0, 7, 11, 9, 3, 8, 1, 6, 2, 10, 5, 4)));
        assertEquals(
                bits(0, 4, 1, 3),
                VehicleSave.partsOf(VehicleSpec.JEEP, 0b1_1011, bits(0, 4, 1, 3)));
    }

    @Test
    void seatsThatADamagedSaveNamesTooEarlyMoveBehindTheCabOrTheLastWheel() {
        assertEquals(
                bits(0, 3, 1, 2, 4, 5, 6, 7, 9, 8, 10, 11),
                VehicleSave.partsOf(VehicleSpec.TRUCK, EVERY_PART, bits(9, 3, 3, -1)));
        assertEquals(
                bits(0, 4, 2, 1, 3, 5, 6, 7),
                VehicleSave.partsOf(VehicleSpec.JEEP, EVERY_PART, bits(5, 0, 4, 2)));
    }

    /** No part is lost and none is made: the seats stay on and come off first. */
    @Test
    void seatsWithNoCabComeOffFirst() {
        assertEquals(
                bits(0, 1, 8, 9),
                VehicleSave.partsOf(VehicleSpec.TRUCK, 0b11_0000_0011, bits(9, 1, 8)));
    }

    /** The left door of a Jeep is off, and that of a truck; the second load has the first one. */
    @Test
    void aNewSaveWithADoorTakenOffKeepsItOff() {
        assertStaysTheSame(VehicleSpec.JEEP, 0b1011_1111, bits(0, 7, 4, 1, 3, 2, 5));
        assertStaysTheSame(
                VehicleSpec.TRUCK, 0b1011_1111_1111, bits(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 11));
        assertStaysTheSame(VehicleSpec.JEEP, 0b11_1111, bits(0, 1, 2, 3, 4, 5));
    }

    private static void assertStaysTheSame(VehicleSpec spec, int parts, List<Byte> order) {
        List<Byte> once = VehicleSave.partsOf(spec, parts, order);
        assertEquals(order, once);
        assertEquals(order, VehicleSave.partsOf(spec, parts, once), "after the second load");
    }

    /** A summoned vehicle has no parts in its data, so the load takes all parts of its kind. */
    @Test
    void aSummonedVehicleHasItsDoors() {
        assertEquals(
                bits(0, 1, 2, 3, 4, 5, 6, 7),
                VehicleSave.partsOf(VehicleSpec.JEEP, VehicleSpec.JEEP.allParts(), List.of()));
        assertEquals(
                bits(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
                VehicleSave.partsOf(VehicleSpec.TRUCK, VehicleSpec.TRUCK.allParts(), List.of()));
    }

    private static List<Byte> bits(int... bits) {
        List<Byte> list = new ArrayList<>();
        for (int bit : bits) {
            list.add((byte) bit);
        }
        return list;
    }
}
