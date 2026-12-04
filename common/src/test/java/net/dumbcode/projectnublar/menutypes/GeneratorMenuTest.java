package net.dumbcode.projectnublar.menutypes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * The pure rules of the Basic Generator screen (F1.11 Task 10, D512): the lit rows of the bolt
 * meter, its look and pulse frame, the green bar's fill, the load marker and the split of each menu
 * value into two 16-bit data slots. The numbers of the T2b concept: a 16-row bolt, a load of 180 of
 * 200 FE/t, a 100 px load scale, 10,000 of 20,000 FE stored.
 */
class GeneratorMenuTest {

    @Test
    void noOutputLightsNoRow() {
        assertEquals(0, GeneratorMenu.boltLitRows(0, 200));
    }

    @Test
    void halfTheOutputLightsHalfTheBolt() {
        assertEquals(8, GeneratorMenu.boltLitRows(100, 200));
    }

    @Test
    void fullOutputLightsTheWholeBolt() {
        assertEquals(16, GeneratorMenu.boltLitRows(200, 200));
    }

    @Test
    void theConceptLoadLightsFourteenRows() {
        // 16 × 180 / 200 = 14.4, rounded to whole rows.
        assertEquals(14, GeneratorMenu.boltLitRows(180, 200));
    }

    @Test
    void aLoadAboveTheSupplyLightsNoMoreThanTheWholeBolt() {
        assertEquals(16, GeneratorMenu.boltLitRows(280, 200));
    }

    @Test
    void noSupplyLightsNoRow() {
        assertEquals(0, GeneratorMenu.boltLitRows(180, 0));
    }

    @Test
    void aBurningGeneratorPulses() {
        assertEquals(GeneratorMenu.BoltLook.LIT, GeneratorMenu.boltLook(true, false, true));
    }

    @Test
    void anOffGeneratorShowsTheOffFrame() {
        assertEquals(GeneratorMenu.BoltLook.OFF, GeneratorMenu.boltLook(false, false, true));
    }

    @Test
    void anOffGeneratorShowsTheOffFrameAlsoWhileTripped() {
        assertEquals(GeneratorMenu.BoltLook.OFF, GeneratorMenu.boltLook(false, true, false));
    }

    @Test
    void aGeneratorOutOfFuelShowsTheOffFrame() {
        assertEquals(GeneratorMenu.BoltLook.OFF, GeneratorMenu.boltLook(true, false, false));
    }

    @Test
    void aTrippedGeneratorShowsTheOverloadFrame() {
        assertEquals(GeneratorMenu.BoltLook.OVERLOAD, GeneratorMenu.boltLook(true, true, false));
    }

    @Test
    void thePulseRisesToThePeakAndFallsBackInTwoSeconds() {
        int[] expected = {0, 1, 2, 3, 4, 3, 2, 1};
        for (int step = 0; step < expected.length; step++) {
            for (int tick = 0; tick < 5; tick++) {
                assertEquals(
                        expected[step],
                        GeneratorMenu.pulseFrame(step * 5L + tick),
                        "frame at tick " + (step * 5 + tick));
            }
        }
        assertEquals(0, GeneratorMenu.pulseFrame(40L), "the cycle starts again after 40 ticks");
    }

    @Test
    void anEmptyBufferFillsNothing() {
        assertEquals(0, GeneratorMenu.energyPerMille(0, 20_000));
    }

    @Test
    void aHalfBufferFillsHalfTheBar() {
        assertEquals(500, GeneratorMenu.energyPerMille(10_000, 20_000));
    }

    @Test
    void aFullBufferFillsTheBar() {
        assertEquals(1000, GeneratorMenu.energyPerMille(20_000, 20_000));
    }

    @Test
    void aBufferOfNoSizeFillsNothing() {
        assertEquals(0, GeneratorMenu.energyPerMille(0, 0));
    }

    @Test
    void theLoadMarkerFollowsTheLoad() {
        assertEquals(0, GeneratorMenu.loadMarkerOffset(0, 200, 100));
        assertEquals(50, GeneratorMenu.loadMarkerOffset(100, 200, 100));
        assertEquals(90, GeneratorMenu.loadMarkerOffset(180, 200, 100));
    }

    @Test
    void anOverloadPutsTheMarkerAtTheEndOfTheScale() {
        assertEquals(100, GeneratorMenu.loadMarkerOffset(280, 200, 100));
    }

    @Test
    void aLoadWithNoSupplyPutsTheMarkerAtTheEnd() {
        assertEquals(100, GeneratorMenu.loadMarkerOffset(180, 0, 100));
        assertEquals(0, GeneratorMenu.loadMarkerOffset(0, 0, 100));
    }

    @Test
    void aValueCrossesTheShortDataSlotsWhole() {
        int[] values = {0, 1, 20_000, 32_768, 40_000, 65_536, 10_000_000, Integer.MAX_VALUE};
        for (int value : values) {
            // The game sends each data slot as a signed 16-bit short.
            int low = (short) GeneratorMenu.dataSlotPart(value, 0);
            int high = (short) GeneratorMenu.dataSlotPart(value, 1);
            assertEquals(value, GeneratorMenu.joinDataSlots(low, high), "value " + value);
        }
    }
}
