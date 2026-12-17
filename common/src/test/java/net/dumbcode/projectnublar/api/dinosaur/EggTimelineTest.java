package net.dumbcode.projectnublar.api.dinosaur;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** The placed egg measures every stage and rock from placement. */
class EggTimelineTest {
    private static final long START = 137;
    private static final long HATCH = START + 1200;

    @Test
    void theStageChangesAtOneAndTwoThirds() {
        for (int duration : List.of(1200, 600)) {
            long hatch = START + duration;
            int third = duration / 3;
            assertEquals(0, EggTimeline.stage(START, hatch, START));
            assertEquals(0, EggTimeline.stage(START, hatch, START + third - 1));
            assertEquals(1, EggTimeline.stage(START, hatch, START + third));
            assertEquals(1, EggTimeline.stage(START, hatch, START + 2 * third - 1));
            assertEquals(2, EggTimeline.stage(START, hatch, START + 2 * third));
        }
    }

    @Test
    void theStageStaysTwoAfterTheHatchTime() {
        assertEquals(2, EggTimeline.stage(START, HATCH, HATCH));
        assertEquals(2, EggTimeline.stage(START, HATCH, HATCH + 2400));
        assertTrue(EggTimeline.rockStarts(START, HATCH, HATCH + 20));
    }

    @Test
    void rocksStartEveryFourTwoAndOneSeconds() {
        for (int elapsed = 0; elapsed <= 1300; elapsed++) {
            int interval = elapsed < 400 ? 80 : elapsed < 800 ? 40 : 20;
            assertEquals(
                    elapsed % interval == 0,
                    EggTimeline.rockStarts(START, HATCH, START + elapsed),
                    "tick " + elapsed);
        }
    }

    @Test
    void aLaterStageRocksHarder() {
        // At 1.25 ticks the sine peaks and the envelope has dropped by one eighth.
        assertEquals(3.5F, EggTimeline.rockDegrees(START, HATCH, START + 1, 0.25F), 1e-5F);
        assertEquals(6.125F, EggTimeline.rockDegrees(START, HATCH, START + 401, 0.25F), 1e-5F);
        assertEquals(8.75F, EggTimeline.rockDegrees(START, HATCH, START + 801, 0.25F), 1e-5F);
    }

    @Test
    void theAngleIsZeroBetweenRocks() {
        for (int elapsed = 10; elapsed < 80; elapsed++) {
            assertEquals(0F, EggTimeline.rockDegrees(START, HATCH, START + elapsed, 0.5F));
        }
        assertEquals(-2.5F, EggTimeline.rockDegrees(START, HATCH, START + 3, 0.75F), 1e-5F);
    }
}
