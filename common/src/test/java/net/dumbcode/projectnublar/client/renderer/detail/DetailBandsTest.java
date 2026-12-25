package net.dumbcode.projectnublar.client.renderer.detail;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The frames that a far animal skips, by its seen distance and its size. */
class DetailBandsTest {
    /** The largest box side of each adult, in blocks. */
    private static final double TRICERATOPS = 3.0;

    private static final double BRACHIOSAURUS = 12.43;

    /** The step of an adult Triceratops, in blocks. */
    private static final double STEP = 30;

    private static final double GAP = 4;

    @Test
    void aTriceratopsAtThirtyOneBlocksSkipsOneFrame() {
        assertEquals(30, DetailBands.stepBlocks(TRICERATOPS), 1e-9);
        assertEquals(0, DetailBands.skip(29, TRICERATOPS));
        assertEquals(1, DetailBands.skip(31, TRICERATOPS));
    }

    @Test
    void aTriceratopsAtFiftyTwoBlocksSkipsOneFrameAndAtSeventyFiveTwo() {
        assertEquals(1, DetailBands.skip(52, TRICERATOPS));
        assertEquals(2, DetailBands.skip(75, TRICERATOPS));
    }

    /** Its step is 124.3 blocks, so it takes each pose at every distance up to 124 blocks. */
    @Test
    void aBrachiosaurusNeverSkips() {
        assertEquals(124.3, DetailBands.stepBlocks(BRACHIOSAURUS), 1e-9);
        for (int distance = 0; distance <= 124; distance++) {
            assertEquals(0, DetailBands.skip(distance, BRACHIOSAURUS), "at " + distance);
        }
        // A box of 1 block has the smallest step, 20 blocks: the size is what holds the skip at 0.
        assertEquals(6, DetailBands.skip(124, 1));
    }

    @Test
    void theBandChangesFourBlocksPastTheLineInEachDirection() {
        // Away from the camera, over the line at 30 blocks.
        assertEquals(0, DetailBands.band(33.9, 33, STEP, GAP, 0));
        assertEquals(1, DetailBands.band(34, 33.9, STEP, GAP, 0));
        // Back, over the same line.
        assertEquals(1, DetailBands.band(26.1, 27, STEP, GAP, 1));
        assertEquals(0, DetailBands.band(26, 26.1, STEP, GAP, 1));
        // The second line, at 60 blocks.
        assertEquals(1, DetailBands.band(63.9, 63, STEP, GAP, 1));
        assertEquals(2, DetailBands.band(64, 63.9, STEP, GAP, 1));
        assertEquals(2, DetailBands.band(56.1, 57, STEP, GAP, 2));
        assertEquals(1, DetailBands.band(56, 56.1, STEP, GAP, 2));

        // With no margin the band changes at the line and stays there.
        assertEquals(1, DetailBands.band(30, 29.9, STEP, 0, 0));
        assertEquals(1, DetailBands.band(30, 30, STEP, 0, 1));
        assertEquals(0, DetailBands.band(29.9, 30, STEP, 0, 1));
    }

    @Test
    void aJumpOfOverSixteenBlocksTakesTheBandAtOnce() {
        assertEquals(1, DetailBands.band(31, 14.9, STEP, GAP, 0));
        assertEquals(0, DetailBands.band(31, 15, STEP, GAP, 0));
        assertEquals(0, DetailBands.band(29, 45.1, STEP, GAP, 1));
        assertEquals(1, DetailBands.band(29, 45, STEP, GAP, 1));

        // A first sample has no distance before it.
        assertEquals(1, DetailBands.band(31, Double.NaN, STEP, GAP, 0));
        assertEquals(0, DetailBands.band(29, Double.NaN, STEP, GAP, 1));
    }

    @Test
    void overSixtyFramesTheSampledFramesAreExactlyThoseOfTheRule() {
        // At 52 blocks: every second frame. The odd entity id 7 samples in the odd frames.
        assertEquals(
                List.of(
                        1, 3, 5, 7, 9, 11, 13, 15, 17, 19, 21, 23, 25, 27, 29, 31, 33, 35, 37, 39,
                        41, 43, 45, 47, 49, 51, 53, 55, 57, 59),
                sampledFrames(7, DetailBands.skip(52, TRICERATOPS)));
        // At 75 blocks: every third frame, from frame 2 on, because 2 + 7 is a multiple of 3.
        assertEquals(
                List.of(
                        2, 5, 8, 11, 14, 17, 20, 23, 26, 29, 32, 35, 38, 41, 44, 47, 50, 53, 56,
                        59),
                sampledFrames(7, DetailBands.skip(75, TRICERATOPS)));
        assertEquals(60, sampledFrames(7, DetailBands.skip(10, TRICERATOPS)).size());
    }

    private static List<Integer> sampledFrames(int entityId, int skip) {
        List<Integer> frames = new ArrayList<>();
        for (int frame = 0; frame < 60; frame++) {
            if (DetailBands.samples(frame, entityId, skip)) {
                frames.add(frame);
            }
        }
        return frames;
    }
}
