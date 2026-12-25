package net.dumbcode.projectnublar.entity.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * With which speed a Jeep hits when its driver's packets come late. The server measures a move over
 * the ticks since the move before, so the first one after a gap looks slow.
 */
class VehicleContactsTest {
    private static final double EXACT = 1.0E-9;
    private static final double TOP_SPEED = 28.0;

    private final VehicleContacts.State contacts = new VehicleContacts.State();

    /** One block is left to a Triceratops, and six packets come together: a clipped one first. */
    @Test
    void aJeepThatAWallAnimalStopsAfterAGapHitsWithTheSpeedOfItsApproach() {
        contacts.takeSpeed(TOP_SPEED, 100);
        assertEquals(28.0, contacts.takeSpeed(20.0 * 1.0 / 6.0, 106), EXACT);
    }

    /** The first late packet has the whole way of a tick, 1.4 blocks, and the second one hits. */
    @Test
    void theSecondLatePacketHitsWithTheFullSpeedToo() {
        contacts.takeSpeed(TOP_SPEED, 100);
        assertEquals(28.0, contacts.takeSpeed(20.0 * 1.4 / 6.0, 106), EXACT);
        assertEquals(28.0, contacts.takeSpeed(10.0, 106), EXACT);
    }

    /** A car at rest sends its place in each tick too. */
    @Test
    void aJeepThatStoodBeforeTheGapIsSlowAfterIt() {
        contacts.takeSpeed(TOP_SPEED, 100);
        assertEquals(28.0, contacts.takeSpeed(0.0, 101), EXACT);
        assertEquals(0.0, contacts.takeSpeed(0.0, 102), EXACT);
        assertEquals(0.5, contacts.takeSpeed(0.5, 108), EXACT);
    }

    /** After more than 10 ticks the server's guard has let the car stand too. */
    @Test
    void theSpeedBeforeALongGapIsForgotten() {
        contacts.takeSpeed(TOP_SPEED, 100);
        assertEquals(28.0, contacts.takeSpeed(1.0, 110), EXACT);

        VehicleContacts.State other = new VehicleContacts.State();
        other.takeSpeed(TOP_SPEED, 100);
        assertEquals(1.0, other.takeSpeed(1.0, 111), EXACT);
    }

    /** A Jeep that brakes behind a gap does not keep the speed from before it. */
    @Test
    void aJeepThatBrakesAfterTheGapHitsWithWhatIsLeft() {
        contacts.takeSpeed(TOP_SPEED, 100);
        contacts.takeSpeed(20.0 * 0.7 / 5.0, 105);
        assertEquals(14.0, contacts.takeSpeed(12.0, 105), EXACT);
        assertEquals(12.0, contacts.takeSpeed(-10.0, 105), EXACT);
    }
}
