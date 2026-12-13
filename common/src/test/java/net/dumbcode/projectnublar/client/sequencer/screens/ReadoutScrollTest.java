package net.dumbcode.projectnublar.client.sequencer.screens;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ReadoutScrollTest {
    private static final double EPS = 1e-8;

    @Test
    void integratesTheRampThenCruisesAcrossFrameBoundaries() {
        ReadoutScroll scroll = new ReadoutScroll();
        scroll.step(.8, true);
        assertEquals(2, scroll.row(), EPS);
        assertEquals(5, scroll.speed(), EPS);
        scroll.step(1.2, true);
        assertEquals(8, scroll.row(), EPS);
        ReadoutScroll slowFrames = new ReadoutScroll();
        for (int i = 0; i < 8; i++) {
            slowFrames.step(.25, true);
        }
        assertEquals(scroll.row(), slowFrames.row(), EPS);
    }

    @Test
    void quarterSecondFramesGlideToTheFirstRowAndStayThere() {
        ReadoutScroll scroll = new ReadoutScroll();
        scroll.step(2, true);
        scroll.step(.9, false);
        // Halfway along the maker's cubic from row 8 to 20, with initial speed 5.
        assertEquals(15.125, scroll.row(), EPS);
        for (int i = 0; i < 3; i++) {
            double before = scroll.row();
            scroll.step(.25, false);
            assertTrue(scroll.row() >= before && scroll.row() < 20);
        }
        scroll.step(.25, false);
        assertEquals(0, scroll.row(), EPS);
        assertEquals(0, scroll.speed(), EPS);
        scroll.step(.25, false);
        assertEquals(0, scroll.row(), EPS);
    }

    @Test
    void restartDuringSettleKeepsPositionAndVelocityEvenAboveCruiseSpeed() {
        ReadoutScroll scroll = new ReadoutScroll();
        scroll.step(2, true);
        scroll.step(.9, false);
        double row = scroll.row();
        double speed = scroll.speed();
        assertTrue(speed > 5);
        scroll.step(0, true);
        assertEquals(row, scroll.row(), EPS);
        assertEquals(speed, scroll.speed(), EPS);
        scroll.step(.00001, true);
        assertEquals(speed, (scroll.row() - row) / .00001, .0001);
        scroll.step(.8, true);
        assertEquals(5, scroll.speed(), EPS);
    }

    @Test
    void stoppingNearTheSeamUsesTheNextStripWithRoomToBrake() {
        ReadoutScroll scroll = new ReadoutScroll();
        scroll.step(4, true);
        assertEquals(18, scroll.row(), EPS);
        scroll.step(.9, false);
        assertEquals(10.125, scroll.row(), EPS);
        scroll.step(.9, false);
        assertEquals(0, scroll.row(), EPS);
    }
}
