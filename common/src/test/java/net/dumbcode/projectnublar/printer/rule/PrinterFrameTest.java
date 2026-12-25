package net.dumbcode.projectnublar.printer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** One printer view follows the synced blends and holds its pose through clock corrections. */
class PrinterFrameTest {
    private static final Blend DOWN = Blend.settled(true, 0.5F);
    private static final Blend START = Blend.REST.flipped(true, 100, 0);
    private final PrinterFrame frame = new PrinterFrame();

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aRunningPrintAtFortyPercentCutsTheEggAtFortyPercent() {
        RunClock clock = new RunClock(100, 0, 100, true);
        frame.set(DOWN, Blend.REST, Blend.REST, clock, EggShow.PRINTING, 10.1F, 140, 0);
        assertEquals(EggShow.PRINTING, frame.egg);
        assertEquals(4.03125F, frame.eggCutPx);
        assertEquals(-5.96875F, frame.dropPx);
    }

    @Test
    void thePartialTickMovesTheCut() {
        RunClock clock = new RunClock(100, 0, 100, true);
        frame.set(DOWN, Blend.REST, Blend.REST, clock, EggShow.PRINTING, 10, 140, 0.5F);
        assertEquals(4.046875F, frame.eggCutPx);
    }

    @Test
    void aWaitingEggIsWholeWithTheFullDrop() {
        setPlatform(DOWN, EggShow.READY, 100);
        assertEquals(EggShow.READY, frame.egg);
        assertEquals(10.1F, frame.eggCutPx);
        assertEquals(0.5F, frame.dropPx);
    }

    @Test
    void aCrackedEggInTheOutputKeepsThePlatformDownAndShowsNoEgg() {
        setPlatform(DOWN, EggShow.READY, 99);
        setPlatform(DOWN, EggShow.NONE, 100);
        assertEquals(EggShow.NONE, frame.egg);
        assertEquals(0, frame.eggCutPx);
        assertEquals(0.5F, frame.dropPx);
    }

    @Test
    void aTakenEggLetsThePlatformRiseInTenTicksFromWhereItIs() {
        Blend rising = DOWN.flipped(false, 100, 0.5F);
        setPlatform(rising, EggShow.GHOST, 100);
        assertEquals(0.5F, frame.dropPx);
        setPlatform(rising, EggShow.GHOST, 105);
        assertEquals(0.25F, frame.dropPx);
        setPlatform(rising, EggShow.GHOST, 110);
        assertEquals(0, frame.dropPx);
    }

    @Test
    void theGhostHasNoCutAndNoDrop() {
        setPlatform(DOWN, EggShow.READY, 99);
        setPlatform(Blend.REST, EggShow.GHOST, 110);
        assertEquals(EggShow.GHOST, frame.egg);
        assertEquals(0, frame.eggCutPx);
        assertEquals(0, frame.dropPx);
    }

    private void setPlatform(Blend platform, EggShow egg, long time) {
        frame.set(platform, Blend.REST, Blend.REST, RunClock.STOPPED, egg, 10.1F, time, 0);
    }

    @Test
    void
            theBrachiosaurusEggInThePrinterIsDrawn9Point6PixelsHighAndThePlatformAndTheNeedleFollowIt() {
        RunClock clock = new RunClock(100, 0, 100, true);
        frame.set(START, START, Blend.REST, clock, EggShow.PRINTING, 6.4F, 1.5F, 125, 0);
        assertEquals(1.59375F, frame.eggCutPx);
        assertEquals(-7.609375F, frame.dropPx);
        frame.setReach(5, 5);
        assertEquals(3.75F, frame.needleXPx);
        assertEquals(3.75F, frame.railZPx);
        frame.set(START, START, Blend.REST, clock, EggShow.PRINTING, 6.4F, 1.5F, 200, 0);
        assertEquals(6.4F, frame.eggCutPx);
        assertEquals(9.6F, frame.eggCutPx * frame.eggScale, 0.00001F);
        assertEquals(-0.4F, frame.dropPx, 0.00001F);
    }

    @Test
    void aTyrannosaurusEggIsDrawnAt83Percent() {
        frame.set(DOWN, Blend.REST, Blend.REST, RunClock.STOPPED, EggShow.READY, 12.6F, 100, 0);
        assertEquals(0.8333F, frame.eggScale, 0.0001F);
        assertEquals(12.6F, frame.eggCutPx);
    }

    @Test
    void theNeedleIsInTheCentreWithASizeOfZero() {
        setPlatform(DOWN, EggShow.READY, 105);
        assertEquals(0, frame.needleXPx);
        assertEquals(0, frame.railZPx);
    }

    @Test
    void aPrintStartRisesInTenTicksAndDrawsNothingBefore() {
        RunClock clock = new RunClock(100, 0, 1000, true);
        for (int tick = 0; tick < 10; tick++) {
            print(clock, 100 + tick, 0.5F);
            assertEquals(-tick - 0.5F, frame.dropPx, 0.00001F);
            assertEquals(0, frame.eggCutPx);
            assertEquals(0, frame.needleXPx);
            assertEquals(0, frame.railZPx);
        }
        print(clock, 110, 0);
        assertEquals(0.09375F, frame.eggCutPx);
        assertEquals(-9.90625F, frame.dropPx);
    }

    @Test
    void aPauseAtTick2OfTheRiseHoldsThePlatformAndTheRiseGoesOnAfter() {
        RunClock held = new RunClock(102, 2, 100, false);
        print(held, 102, 0);
        assertEquals(-2, frame.dropPx);
        print(held, 142, 0.9F);
        assertEquals(-2, frame.dropPx);
        assertEquals(0, frame.eggCutPx);
        assertEquals(0, frame.needleXPx);
        RunClock resumed = new RunClock(142, 2, 100, true);
        print(resumed, 142, 0);
        assertEquals(-2, frame.dropPx);
        print(resumed, 149, 0.5F);
        assertEquals(-9.5F, frame.dropPx);
        assertEquals(0, frame.eggCutPx);
        print(resumed, 150, 0);
        assertEquals(-9, frame.dropPx);
        assertEquals(1, frame.eggCutPx);
    }

    @Test
    void aPrintOfTenTicksEndsWithNoError() {
        RunClock clock = new RunClock(100, 0, 10, true);
        print(clock, 109, 0.75F);
        assertEquals(-9.75F, frame.dropPx);
        assertEquals(0, frame.eggCutPx);
        print(clock, 110, 0);
        assertEquals(10, frame.eggCutPx);
        assertEquals(0, frame.dropPx);
    }

    @Test
    void aPrintEndGoesDownToTheOutputDropInTenTicks() {
        RunClock clock = new RunClock(100, 0, 100, true);
        frame.set(START, START, Blend.REST, clock, EggShow.PRINTING, 6.4F, 200, 0);
        assertEquals(-3.6F, frame.dropPx, 0.00001F);
        Blend end = START.restarted(true, 200, frame.dropPx);
        float previous = frame.dropPx;
        for (int tick = 0; tick <= 10; tick++) {
            long now = 200 + tick;
            frame.set(end, Blend.REST, Blend.REST, RunClock.STOPPED, EggShow.READY, 6.4F, now, 0);
            assertEquals(6.4F, frame.eggCutPx);
            assertEquals(-3.6F + 0.41F * tick, frame.dropPx, 0.00001F);
            assertTrue(frame.dropPx - previous <= 0.41001F);
            previous = frame.dropPx;
        }
    }

    @Test
    void aCancelGoesDownToRest() {
        print(new RunClock(100, 0, 100, true), 125, 0);
        assertEquals(-7.5F, frame.dropPx);
        Blend cancelled = START.flipped(false, 125, frame.dropPx);
        Blend stopping = START.flipped(false, 125, 1);
        for (int tick = 0; tick <= 10; tick++) {
            frame.set(
                    cancelled,
                    stopping,
                    Blend.REST,
                    RunClock.STOPPED,
                    EggShow.GHOST,
                    10,
                    125 + tick,
                    0);
            assertEquals(-7.5F + tick * 0.75F, frame.dropPx, 0.00001F);
            assertEquals(0, frame.eggCutPx);
            assertEquals(2 - tick * 0.2F, frame.needleXPx, 0.00001F);
            assertEquals(1.5F - tick * 0.15F, frame.railZPx, 0.00001F);
        }
    }

    @Test
    void theNeedleAndRailUseTheSameBlend() {
        print(new RunClock(100, 0, 100, true), 113, 0);
        assertEquals(-1.2F, frame.needleXPx, 0.00001F);
        assertEquals(1.5F, frame.railZPx);
        Blend stopping = START.flipped(false, 113, 1);
        // Isolate the needle blend from the platform and the next egg's dimensions.
        frame.set(Blend.REST, stopping, Blend.REST, RunClock.STOPPED, EggShow.NONE, 0, 115, 0.5F);
        frame.setReach(0, 0);
        assertEquals(-0.9F, frame.needleXPx, 0.00001F);
        assertEquals(1.125F, frame.railZPx);
        frame.set(Blend.REST, stopping, Blend.REST, RunClock.STOPPED, EggShow.NONE, 0, 118, 0);
        assertEquals(-0.6F, frame.needleXPx, 0.00001F);
        assertEquals(0.75F, frame.railZPx);
        frame.set(Blend.REST, stopping, Blend.REST, RunClock.STOPPED, EggShow.NONE, 0, 123, 0);
        assertEquals(0, frame.needleXPx);
        assertEquals(0, frame.railZPx);
    }

    @Test
    void aClockCorrectionHoldsTheRiseUntilTheRunCatchesUp() {
        print(new RunClock(100, 0, 100, true), 107, 0.5F);
        assertEquals(-7.5F, frame.dropPx);
        RunClock corrected = new RunClock(107, 2, 100, true);
        for (int tick = 0; tick <= 5; tick++) {
            print(corrected, 107 + tick, 0.5F);
            assertEquals(-7.5F, frame.dropPx);
            assertEquals(0, frame.eggCutPx);
            assertEquals(0, frame.needleXPx);
            assertEquals(0, frame.railZPx);
        }
        print(corrected, 113, 0);
        assertEquals(-8, frame.dropPx);
        print(corrected, 115, 0);
        assertEquals(1, frame.eggCutPx);
        assertEquals(-9, frame.dropPx);
    }

    @Test
    void aClockCorrectionHoldsTheCutAndSweepUntilTheRunCatchesUp() {
        print(new RunClock(100, 0, 100, true), 125, 0);
        Blend opening = Blend.REST.flipped(true, 125, 0);
        for (long edge = 125; edge <= 140; edge += 5) {
            RunClock corrected = new RunClock(edge, 20, 100, true);
            // A clock update decodes the same platform blend into a new object.
            Blend platform = new Blend(true, 100, 0);
            for (int tick = 0; tick <= 5; tick++) {
                long now = edge + tick;
                frame.set(platform, START, opening, corrected, EggShow.PRINTING, 10, now, 0);
                frame.setReach(4, 3);
                assertEquals(2.5F, frame.eggCutPx);
                assertEquals(-7.5F, frame.dropPx);
                assertEquals(2, frame.needleXPx);
                assertEquals(1.5F, frame.railZPx);
                assertEquals(Math.min(60, 6 * (now - 125)), frame.lidDegrees, 0.00001F);
            }
        }
        print(new RunClock(145, 20, 100, false), 185, 0);
        assertEquals(2.5F, frame.eggCutPx);
        assertEquals(2, frame.needleXPx);
        assertEquals(1.5F, frame.railZPx);
        print(new RunClock(185, 20, 100, true), 191, 0);
        assertEquals(2.59375F, frame.eggCutPx);
        assertEquals(-7.40625F, frame.dropPx);
        assertEquals(1.6F, frame.needleXPx, 0.00001F);
        assertEquals(0, frame.railZPx);
    }

    @Test
    void aStepBackOfTwentyTicksHoldsButTwentyOneTakesTheNewPose() {
        print(new RunClock(100, 0, 10, true), 105, 0);
        assertEquals(-5, frame.dropPx);
        assertEquals(0, frame.eggCutPx);

        // After a speed change the drawn half of the run counts as 64 of 128 ticks.
        print(new RunClock(106, 44, 128, true), 106, 0);
        assertEquals(-5, frame.dropPx);
        assertEquals(0, frame.eggCutPx);
        assertEquals(0, frame.needleXPx);
        assertEquals(0, frame.railZPx);

        RunClock earlier = new RunClock(107, 43, 128, true);
        print(earlier, 107, 0);
        assertEquals(-6.640625F, frame.dropPx);
        assertEquals(3.359375F, frame.eggCutPx);
        assertEquals(1.2F, frame.needleXPx, 0.00001F);
        assertEquals(-1.5F, frame.railZPx);
        print(earlier, 108, 0);
        assertEquals(3.4375F, frame.eggCutPx);
    }

    @Test
    void aReplacementPrintStartsItsOwnRiseEvenIfTheNeedleStaysActive() {
        print(new RunClock(100, 0, 100, true), 125, 0);
        Blend replacement = START.restarted(true, 125, frame.dropPx);
        RunClock next = new RunClock(125, 0, 100, true);
        frame.set(replacement, START, Blend.REST, next, EggShow.PRINTING, 10, 130, 0);
        frame.setReach(4, 3);
        assertEquals(-8.75F, frame.dropPx);
        assertEquals(0, frame.eggCutPx);
        assertEquals(0, frame.needleXPx);
        assertEquals(0, frame.railZPx);
    }

    @Test
    void aPauseHoldsThePlatformAndTheNeedle() {
        print(new RunClock(100, 0, 100, true), 125, 0);
        assertEquals(-7.5F, frame.dropPx);
        assertEquals(2, frame.needleXPx);
        assertEquals(1.5F, frame.railZPx);
        RunClock held = new RunClock(125, 25, 100, false);
        for (int tick = 0; tick <= 40; tick++) {
            print(held, 125 + tick, 0.75F);
            assertEquals(-7.5F, frame.dropPx);
            assertEquals(2, frame.needleXPx);
            assertEquals(1.5F, frame.railZPx);
        }
        RunClock resumed = new RunClock(168, 25, 100, true);
        print(resumed, 168, 0);
        assertEquals(2, frame.needleXPx);
        assertEquals(1.5F, frame.railZPx);
        print(resumed, 169, 0);
        assertEquals(1.6F, frame.needleXPx, 0.00001F);
        assertEquals(0, frame.railZPx, 0.00001F);
        assertEquals(-7.40625F, frame.dropPx);
    }

    private void print(RunClock clock, long time, float partial) {
        frame.set(START, START, Blend.REST, clock, EggShow.PRINTING, 10, time, partial);
        frame.setReach(4, 3);
    }

    @Test
    void aLoadShowsTheSettledPoseOfEachState() {
        setPlatform(Blend.REST, EggShow.GHOST, 0);
        assertEquals(0, frame.dropPx);
        setPlatform(DOWN, EggShow.READY, 0);
        assertEquals(0.5F, frame.dropPx);
        setPlatform(DOWN, EggShow.NONE, 0);
        assertEquals(0.5F, frame.dropPx);
        print(new RunClock(100, 0, 100, true), 150, 0);
        assertEquals(5, frame.eggCutPx);
        Blend raised = Blend.settled(true, -10);
        Blend live = Blend.settled(true, 1);
        RunClock early = new RunClock(0, 2, 100, false);
        frame.set(raised, live, Blend.REST, early, EggShow.PRINTING, 10, 0, 0);
        assertEquals(-10, frame.dropPx);
        assertEquals(0, frame.eggCutPx);
        RunClock later = new RunClock(0, 25, 100, false);
        Blend printing = Blend.settled(true, -7.5F);
        frame.set(printing, live, Blend.REST, later, EggShow.PRINTING, 10, 0, 0);
        frame.setReach(4, 3);
        assertEquals(-7.5F, frame.dropPx);
        assertEquals(2, frame.needleXPx);
        assertEquals(1.5F, frame.railZPx);
    }

    @Test
    void aSecondSettledPrintShowsItsLowerProgressAtOnce() {
        Blend live = Blend.settled(true, 1);
        Blend first = Blend.settled(true, -2.5F);
        RunClock later = new RunClock(100, 75, 100, false);
        frame.set(first, live, Blend.REST, later, EggShow.PRINTING, 10, 100, 0);
        frame.setReach(4, 3);
        assertEquals(7.5F, frame.eggCutPx);
        assertEquals(-2.5F, frame.dropPx);
        assertEquals(-2, frame.needleXPx);
        assertEquals(-1.5F, frame.railZPx);

        Blend second = Blend.settled(true, -7.5F);
        assertEquals(first.flipGameTime(), second.flipGameTime());
        RunClock earlier = new RunClock(101, 25, 100, false);
        frame.set(second, live, Blend.REST, earlier, EggShow.PRINTING, 10, 101, 0);
        frame.setReach(4, 3);
        assertEquals(2.5F, frame.eggCutPx);
        assertEquals(-7.5F, frame.dropPx);
        assertEquals(2, frame.needleXPx);
        assertEquals(1.5F, frame.railZPx);
    }

    @Test
    void theLidAngleFollowsItsBlend() {
        Blend lid = Blend.REST.flipped(true, 100, 0);
        frame.set(Blend.REST, Blend.REST, lid, RunClock.STOPPED, EggShow.GHOST, 0, 105, 0);
        assertEquals(30, frame.lidDegrees);
        frame.set(Blend.REST, Blend.REST, Blend.REST, RunClock.STOPPED, EggShow.GHOST, 0, 115, 0);
        assertEquals(0, frame.lidDegrees);
    }

    @Test
    void theSameValuesGiveTheSameFrameAtAnyFrameRate() {
        PrinterFrame slow = new PrinterFrame();
        PrinterFrame fast = new PrinterFrame();
        RunClock clock = new RunClock(0, 0, 200, true);
        Blend start = Blend.REST.flipped(true, 0, 0);
        Blend lid = new Blend(false, 0, 18);

        // At 720 samples per second, every tick and every frame has an exact sample number.
        int samplesPerSecond = 720;
        int samplesPerTick = samplesPerSecond / 20;
        for (int sample = 0; sample <= 200 * samplesPerTick; sample++) {
            long tick = sample / samplesPerTick;
            float partial = (float) (sample % samplesPerTick) / samplesPerTick;
            boolean atThirty = sample % (samplesPerSecond / 30) == 0;
            boolean atFastRate = sample % (samplesPerSecond / 144) == 0;
            if (atThirty) {
                slow.set(start, start, lid, clock, EggShow.PRINTING, 12.6F, tick, partial);
                slow.setReach(4, 4);
            }
            if (atFastRate) {
                fast.set(start, start, lid, clock, EggShow.PRINTING, 12.6F, tick, partial);
                fast.setReach(4, 4);
            }
            if (atThirty && atFastRate) {
                assertEquals(slow.egg, fast.egg);
                assertSameBits(slow.dropPx, fast.dropPx);
                assertSameBits(slow.needleXPx, fast.needleXPx);
                assertSameBits(slow.railZPx, fast.railZPx);
                assertSameBits(slow.lidDegrees, fast.lidDegrees);
                assertSameBits(slow.eggCutPx, fast.eggCutPx);
                assertSameBits(slow.eggScale, fast.eggScale);
            }
        }
    }

    private static void assertSameBits(float first, float second) {
        assertEquals(Float.floatToRawIntBits(first), Float.floatToRawIntBits(second));
    }

    @Test
    void theEggKindsKeepTheirWireIdsAndAnUnknownIdShowsNothing() {
        EggShow[] kinds = {EggShow.NONE, EggShow.GHOST, EggShow.PRINTING, EggShow.READY};
        for (int id = 0; id < kinds.length; id++) {
            assertEquals(id, kinds[id].id());
            assertEquals(kinds[id], EggShow.byId(id));
        }
        assertEquals(EggShow.NONE, EggShow.byId(4));
        assertEquals(EggShow.NONE, EggShow.byId(-1));
    }
}
