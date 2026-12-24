package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The camera of somebody who stands on a deck, while the truck turns. */
class DeckRideTest {
    /** The view has the whole turn of the tick already; the truck is drawn on its way to it. */
    @Test
    void theCameraTurnsWithTheDrawnTruckFromTickToTick() {
        assertEquals(-4.0F, DeckRide.viewTurn(4.0F, 0.0F));
        assertEquals(-3.0F, DeckRide.viewTurn(4.0F, 0.25F));
        assertEquals(1.0F, DeckRide.viewTurn(-4.0F, 0.75F));
        assertEquals(0.0F, DeckRide.viewTurn(4.0F, 1.0F));
    }
}
