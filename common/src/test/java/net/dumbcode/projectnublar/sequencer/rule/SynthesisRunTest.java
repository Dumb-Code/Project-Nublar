package net.dumbcode.projectnublar.sequencer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** What a synthesis run takes from its stores and what the stores take in, in default amounts. */
class SynthesisRunTest {

    /** 57 % of a base run of 10 minutes is 6,840 of 12,000 ticks. */
    @Test
    void aCancelAtFiftySevenPercentUsesFourOfEightAndTwoHundredEightyFiveOfFiveHundred() {
        assertEquals(4, SynthesisRun.used(8, 6840, 12_000));
        assertEquals(285, SynthesisRun.used(500, 6840, 12_000));
    }

    @Test
    void aFinishedRunUsesExactlyOneUse() {
        assertEquals(8, SynthesisRun.used(8, 12_000, 12_000));
        assertEquals(500, SynthesisRun.used(500, 12_000, 12_000));
        assertEquals(7, SynthesisRun.used(8, 11_999, 12_000), "the last tick is still open");
    }

    @Test
    void ticksAboveTheRunTimeCountAsTheRunTime() {
        assertEquals(8, SynthesisRun.used(8, 12_000, 2400));
        assertEquals(500, SynthesisRun.used(500, 2401, 2400));
    }

    @Test
    void noTicksUseNothing() {
        assertEquals(0, SynthesisRun.used(500, 0, 12_000));
        assertEquals(0, SynthesisRun.used(500, -1, 12_000));
    }

    /** The product of the use and the ticks is 3,200,000,000, which is above the int range. */
    @Test
    void aLargeProductDoesNotOverflow() {
        assertEquals(16_000, SynthesisRun.used(32_000, 100_000, 200_000));
    }

    @Test
    void aRunTimeBelowOneTickThrows() {
        assertThrows(IllegalArgumentException.class, () -> SynthesisRun.used(8, 0, 0));
    }

    @Test
    void theShownLevelIsNeverBelowZero() {
        assertEquals(715, SynthesisRun.shown(1000, 500, 6840, 12_000));
        assertEquals(0, SynthesisRun.shown(100, 500, 6840, 12_000));
    }

    /** The same 2,400 ticks are 100 % of a diamond run and 20 % of a base run. */
    @Test
    void aChipChangeMovesTheUsedShareWithThePercent() {
        assertEquals(8, SynthesisRun.used(8, 2400, 2400));
        assertEquals(1, SynthesisRun.used(8, 2400, 12_000));
        assertEquals(100, SynthesisRun.used(500, 2400, 12_000));
    }

    @Test
    void aBucketEmptiesFromHalfABucketOfRoom() {
        assertEquals(0, SynthesisRun.bucketFill(501, 1000));
        assertEquals(500, SynthesisRun.bucketFill(500, 1000));
        assertEquals(999, SynthesisRun.bucketFill(1, 1000));
        assertEquals(1000, SynthesisRun.bucketFill(0, 1000));
        assertEquals(1000, SynthesisRun.bucketFill(0, 1500));
        assertEquals(500, SynthesisRun.bucketFill(1000, 1500));
    }

    @Test
    void aBoneBlockNeedsNineFree() {
        assertEquals(9, SynthesisRun.BONE_BLOCK_UNITS);
        assertEquals(1, SynthesisRun.intake(3, 9, 0, 16));
        assertEquals(0, SynthesisRun.intake(1, 9, 8, 16));
        assertEquals(6, SynthesisRun.intake(64, 1, 10, 16));
        assertEquals(2, SynthesisRun.intake(2, 1, 10, 16), "never more than the slot holds");
    }

    /** A level is above its limit after a tank upgrade is taken out. */
    @Test
    void aFullTankTakesNothing() {
        assertEquals(0, SynthesisRun.intake(64, 1, 16, 16));
        assertEquals(0, SynthesisRun.intake(64, 1, 48, 16));
        assertEquals(0, SynthesisRun.bucketFill(1000, 1000));
        assertEquals(0, SynthesisRun.bucketFill(5000, 3000));
    }

    @Test
    void theUseIsNeverAboveTheBaseTank() {
        assertEquals(16, SynthesisRun.cost(24, 16));
        assertEquals(8, SynthesisRun.cost(8, 16));
    }

    @Test
    void aStoreIsLowBelowOneUse() {
        assertTrue(SynthesisRun.isLow(7, 8));
        assertFalse(SynthesisRun.isLow(8, 8));
    }
}
