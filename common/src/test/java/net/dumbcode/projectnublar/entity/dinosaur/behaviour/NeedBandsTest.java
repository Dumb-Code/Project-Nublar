package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.entity.dinosaur.behaviour.NeedBands.Band;
import org.junit.jupiter.api.Test;

/** The band of a need at and around its two lines. */
class NeedBandsTest {
    private static final double MAXIMUM = 1000;

    @Test
    void hungerAt0751IsSatisfiedAt0749Wants0251Wants0249UrgentAndZeroHarmful() {
        assertEquals(Band.SATISFIED, hunger(751));
        assertEquals(Band.WANTS, hunger(749));
        assertEquals(Band.WANTS, hunger(251));
        assertEquals(Band.URGENT, hunger(249));
        assertEquals(Band.HARMFUL, hunger(0));
    }

    @Test
    void aShareEqualToALineIsTheBandAbove() {
        assertEquals(Band.SATISFIED, hunger(750));
        assertEquals(Band.WANTS, hunger(250));
    }

    @Test
    void staminaUsesItsOwnLines() {
        assertEquals(Band.WANTS, NeedBands.of(34, 100, 0.75, 0.33));
        assertEquals(Band.URGENT, NeedBands.of(32, 100, 0.75, 0.33));
    }

    @Test
    void aMaximumOfZeroIsHarmful() {
        assertEquals(Band.HARMFUL, NeedBands.of(10, 0, 0.75, 0.25));
        assertEquals(Band.HARMFUL, NeedBands.of(10, -1, 0.75, 0.25));
    }

    @Test
    void anUrgentLineAboveTheWantsLineIsHeldToIt() {
        assertEquals(Band.SATISFIED, NeedBands.of(60, 100, 0.5, 0.8));
        assertEquals(Band.SATISFIED, NeedBands.of(50, 100, 0.5, 0.8));
        assertEquals(Band.URGENT, NeedBands.of(49, 100, 0.5, 0.8));
    }

    private static Band hunger(double value) {
        return NeedBands.of(value, MAXIMUM, 0.75, 0.25);
    }
}
