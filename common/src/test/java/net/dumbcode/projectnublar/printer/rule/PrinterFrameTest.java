package net.dumbcode.projectnublar.printer.rule;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A printer pose depends only on the synced values and the time of the frame. */
class PrinterFrameTest {
    private static final Blend DOWN = Blend.settled(true, 0.5F);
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
        assertEquals(0.2F, frame.dropPx);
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
    void theNeedleAndRailUseTheSameBlend() {
        Blend needle = Blend.REST.flipped(true, 100, 0);
        RunClock clock = new RunClock(100, 0, 100, true);
        frame.set(DOWN, needle, Blend.REST, clock, EggShow.PRINTING, 10, 105, 0);
        assertEquals(1, frame.needleXPx);
        assertEquals(1, frame.railZPx);
        frame.set(DOWN, needle, Blend.REST, clock, EggShow.PRINTING, 10, 113, 0);
        assertEquals(-1.2F, frame.needleXPx);
        assertEquals(2, frame.railZPx);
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
            }
            if (atFastRate) {
                fast.set(start, start, lid, clock, EggShow.PRINTING, 12.6F, tick, partial);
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
