package net.dumbcode.projectnublar.entity.vehicle.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.entity.vehicle.rule.LashRule.Deck;
import net.dumbcode.projectnublar.entity.vehicle.rule.LashRule.Place;
import org.junit.jupiter.api.Test;

/** When a vehicle on a deck is lashed, and where it is on the vehicle below it. */
class LashRuleTest {
    /** The places are floats, a few blocks from the truck. */
    private static final double TOLERANCE = 1.0E-5;

    /** The deck of the truck, and the wheels of the Jeep. */
    private static final Deck DECK = new Deck(-2.32, -10.04, 1.82, 1.94);

    private static final double[] WHEEL_FORWARD = {1.69, -1.69, 1.69, -1.69};
    private static final double[] WHEEL_LEFT = {1.08, 1.08, -1.08, -1.08};

    @Test
    void allFourWheelsOverTheDeckLashAndThreeDoNot() {
        assertTrue(isOnDeck(-6.0F, 0.0F, 1.94F, 0.0F));
        assertTrue(isOnDeck(-6.0F, 0.0F, 1.94F, 180.0F), "it looks to the rear");
        // At a slant of 10 degrees its left rear wheel is 1.36 to the left, and the next one 1.36
        // to the right.
        assertTrue(isOnDeck(-6.0F, 0.4F, 1.94F, 10.0F));
        assertFalse(isOnDeck(-6.0F, 0.5F, 1.94F, 10.0F), "one wheel is beside the deck");
        assertTrue(isOnDeck(-8.3F, 0.0F, 1.94F, 0.0F));
        assertFalse(isOnDeck(-8.4F, 0.0F, 1.94F, 0.0F), "two wheels are behind the deck");
        assertFalse(isOnDeck(-3.9F, 0.0F, 1.94F, 0.0F), "two wheels are in the cab");
        assertFalse(isOnDeck(-6.0F, 0.0F, 3.81F, 0.0F), "it is above the deck");
        assertFalse(isOnDeck(-6.0F, 0.0F, 0.0F, 0.0F), "it is under the deck");
    }

    @Test
    void thePlaceInTheFrameOfTheTruckComesBackAfterATurnOfNinetyDegrees() {
        // Six blocks behind a truck that looks to the south, and a little to its left.
        Place place =
                Place.of(
                        new DeckCarry.Pose(100.0, 200.0, 0.0),
                        64.0,
                        new DeckCarry.Pose(100.3, 194.0, 5.0),
                        65.94);

        assertEquals(-6.0, place.forward(), TOLERANCE);
        assertEquals(0.3, place.left(), TOLERANCE);
        assertEquals(1.94, place.up(), TOLERANCE);
        assertEquals(5.0, place.yaw(), TOLERANCE);
        // The truck looks to the west now: behind it is the east, and its left is the south.
        double x = place.x(100.0, 90.0);
        double z = place.z(200.0, 90.0);
        assertEquals(106.0, x, TOLERANCE);
        assertEquals(200.3, z, TOLERANCE);

        Place again =
                Place.of(
                        new DeckCarry.Pose(100.0, 200.0, 90.0),
                        64.0,
                        new DeckCarry.Pose(x, z, 95.0),
                        65.94);
        assertEquals(place.forward(), again.forward(), TOLERANCE);
        assertEquals(place.left(), again.left(), TOLERANCE);
        assertEquals(place.yaw(), again.yaw(), TOLERANCE);
    }

    private static boolean isOnDeck(float forward, float left, float up, float yaw) {
        return LashRule.isOnDeck(
                new Place(forward, left, up, yaw), WHEEL_FORWARD, WHEEL_LEFT, DECK);
    }
}
