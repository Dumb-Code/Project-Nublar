package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.entity.dinosaur.behaviour.StressBands.Band;
import org.junit.jupiter.api.Test;

/** Where a stress band rises and where it falls: threshold 50, margin 20, hysteresis 10. */
class StressBandsTest {
    @Test
    void stressRisesAt30And50AndFallsAt20And40() {
        assertEquals(Band.CALM, next(Band.CALM, 29.9));
        assertEquals(Band.UNEASY, next(Band.CALM, 30));
        assertEquals(Band.UNEASY, next(Band.UNEASY, 49.9));
        assertEquals(Band.STRESSED, next(Band.UNEASY, 50));

        assertEquals(Band.STRESSED, next(Band.STRESSED, 40.1));
        assertEquals(Band.UNEASY, next(Band.STRESSED, 40));
        assertEquals(Band.UNEASY, next(Band.UNEASY, 20.1));
        assertEquals(Band.CALM, next(Band.UNEASY, 20));
    }

    @Test
    void aJumpOfTheStressSkipsTheMiddleBand() {
        assertEquals(Band.STRESSED, next(Band.CALM, 50));
        assertEquals(Band.CALM, next(Band.STRESSED, 20));
    }

    @Test
    void aStressThatHoversAtAnEdgeChangesTheBandOnce() {
        assertEquals(1, changes(Band.CALM, 29, 31));
        assertEquals(1, changes(Band.UNEASY, 49, 51));
    }

    /** Returns how often the band changes while the stress goes between two values. */
    private static int changes(Band start, double low, double high) {
        Band band = start;
        int changes = 0;
        for (int step = 0; step < 20; step++) {
            Band next = next(band, step % 2 == 0 ? low : high);
            if (next != band) {
                changes++;
            }
            band = next;
        }
        return changes;
    }

    private static Band next(Band now, double stress) {
        return StressBands.next(now, stress, 50, 20, 10);
    }
}
