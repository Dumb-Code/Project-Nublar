package net.dumbcode.projectnublar.client.vehicle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** When the song of a car radio begins on a client. */
class CarRadioTest {
    private final CarRadio radio = new CarRadio();

    @Test
    void aSongBeginsOncePerStartOfTheRadio() {
        assertTrue(radio.isDue(1, 10.0));
        radio.noteTry(1, true);
        assertFalse(radio.isDue(1, 10.0));
        assertTrue(radio.isDue(2, 10.0), "the same disc once more, or another one");
    }

    @Test
    void aSongBeginsForWhoeverComesWithinItsReach() {
        assertFalse(radio.isDue(1, 160.0));
        assertFalse(radio.isDue(1, 68.0));
        assertTrue(radio.isDue(1, 67.9));
    }

    @Test
    void aSongThatTheEngineRefusesIsNotTriedInEachTick() {
        radio.noteTry(1, false);
        assertFalse(radio.isDue(1, 10.0));
    }

    /** Whoever gets in hears the song rise over the car in 20 ticks, and sink when he gets out. */
    @Test
    void theSongGlidesOverTheRidersAndBack() {
        double above = 0.0;
        for (int tick = 1; tick <= 20; tick++) {
            above = RadioSound.glide(above, true);
            assertEquals(0.4 * tick, above, 1.0E-9);
        }
        assertEquals(8.0, RadioSound.glide(above, true), 1.0E-9);
        assertEquals(7.6, RadioSound.glide(above, false), 1.0E-9);
        assertEquals(0.0, RadioSound.glide(0.2, false), 1.0E-9);
    }
}
