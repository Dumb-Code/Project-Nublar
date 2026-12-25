package net.dumbcode.projectnublar.client.renderer.detail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The distance at which an animal looks to be, by the field of view. */
class SeenDistanceTest {
    @Test
    void atAFieldOfViewOfSevenAHundredBlocksAreSeenAsTen() {
        assertEquals(10, SeenDistance.seen(100, 7), 1e-6);
    }

    @Test
    void atNinetyTheSeenDistanceIsTheRealOne() {
        assertEquals(100, SeenDistance.seen(100, 90), 1e-9);
        assertEquals(100, SeenDistance.seen(100, 70), 1e-9);
    }
}
