package net.dumbcode.projectnublar.power.rule;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Even shares of a network payment or a ride's extra energy. */
class CappedSharesTest {
    @Test
    void theSharesTogetherEqualTheTotal() {
        int[] caps = {Integer.MAX_VALUE, Integer.MAX_VALUE};
        int[] shares = new int[2];
        assertEquals(0L, CappedShares.split(3_000_000_001L, caps, shares));
        assertEquals(3_000_000_001L, (long) shares[0] + shares[1]);
        assertArrayEquals(new int[] {1_500_000_001, 1_500_000_000}, shares);
    }

    @Test
    void noShareIsAboveItsCap() {
        int[] caps = {1, 8, 10, 30};
        int[] shares = new int[4];
        assertEquals(0L, CappedShares.split(36, caps, shares));
        for (int i = 0; i < caps.length; i++) {
            assertTrue(shares[i] >= 0 && shares[i] <= caps[i]);
        }
        assertArrayEquals(new int[] {1, 8, 10, 17}, shares);
    }

    @Test
    void aSmallCapGivesAllAndTheOthersTakeTheRest() {
        int[] shares = new int[3];
        assertEquals(0L, CappedShares.split(400, new int[] {500, 25, 500}, shares));
        assertArrayEquals(new int[] {188, 25, 187}, shares);
    }

    @Test
    void theRestIsWhatTheCapsCannotHold() {
        int[] shares = new int[2];
        assertEquals(1L, CappedShares.split(200, new int[] {120, 79}, shares));
        assertArrayEquals(new int[] {120, 79}, shares);
    }

    @Test
    void aCapOfZeroGetsNothing() {
        int[] shares = {8, 8, 8};
        assertEquals(0L, CappedShares.split(5, new int[] {0, 10, 10}, shares));
        assertArrayEquals(new int[] {0, 3, 2}, shares);
    }

    @Test
    void oneFeAmongThreeGoesToTheFirst() {
        int[] shares = new int[3];
        assertEquals(0L, CappedShares.split(1, new int[] {10, 10, 10}, shares));
        assertArrayEquals(new int[] {1, 0, 0}, shares);
    }
}
