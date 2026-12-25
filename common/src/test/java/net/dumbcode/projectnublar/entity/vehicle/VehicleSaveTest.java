package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The order of the parts that comes out of a save. The Wrench takes them off from the end, so a
 * part must stand behind each one that it needs.
 *
 * <p>The part bits: 0 the body; Jeep 1 to 4 the wheels, 5 the seats; truck 1 to 6 the wheels, 7 the
 * cab, 8 the deck, 9 the seats.
 */
class VehicleSaveTest {
    private static final int EVERY_PART = -1;

    @Test
    void anOrderInWhichThePartsCanGoOnStaysAsItIsSaved() {
        assertEquals(
                bits(0, 7, 9, 3, 8, 1, 6, 2, 5, 4),
                VehicleSave.partsOf(
                        VehicleSpec.TRUCK, EVERY_PART, bits(0, 7, 9, 3, 8, 1, 6, 2, 5, 4)));
        assertEquals(
                bits(0, 4, 1, 3),
                VehicleSave.partsOf(VehicleSpec.JEEP, 0b1_1011, bits(0, 4, 1, 3)));
    }

    @Test
    void seatsThatADamagedSaveNamesTooEarlyMoveBehindTheCabOrTheLastWheel() {
        assertEquals(
                bits(0, 3, 1, 2, 4, 5, 6, 7, 9, 8),
                VehicleSave.partsOf(VehicleSpec.TRUCK, EVERY_PART, bits(9, 3, 3, -1)));
        assertEquals(
                bits(0, 4, 2, 1, 3, 5),
                VehicleSave.partsOf(VehicleSpec.JEEP, EVERY_PART, bits(5, 0, 4, 2)));
    }

    /** No part is lost and none is made: the seats stay on and come off first. */
    @Test
    void seatsWithNoCabComeOffFirst() {
        assertEquals(
                bits(0, 1, 8, 9),
                VehicleSave.partsOf(VehicleSpec.TRUCK, 0b11_0000_0011, bits(9, 1, 8)));
    }

    private static List<Byte> bits(int... bits) {
        List<Byte> list = new ArrayList<>();
        for (int bit : bits) {
            list.add((byte) bit);
        }
        return list;
    }
}
