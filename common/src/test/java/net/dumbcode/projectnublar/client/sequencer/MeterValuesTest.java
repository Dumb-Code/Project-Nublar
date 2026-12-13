package net.dumbcode.projectnublar.client.sequencer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MeterValuesTest {
    private static final double TOLERANCE = 1e-6;

    @Test
    void theSmallMetersKeepTheirTasksAndTheMonitorFollowsTheFirstRunningClock() {
        checkMeters(.62, true, .3, false, .62);
        checkMeters(.62, false, .3, true, .3);
        checkMeters(.62, true, .3, true, .62);
        checkMeters(.62, false, .3, false, .62);
        checkMeters(0, false, .3, false, .3);
        checkMeters(0, false, 0, false, 0);
    }

    private static void checkMeters(
            double left, boolean sequencing, double right, boolean synthesising, double monitor) {
        SequencerScreenState state = new SequencerScreenState();
        state.step(0, sequencing || synthesising, true, -1);
        state.sample(left, sequencing, right, synthesising);
        assertEquals(left, state.fill(SequencerScreenState.LEFT), TOLERANCE);
        assertEquals(right, state.fill(SequencerScreenState.RIGHT), TOLERANCE);
        assertEquals(monitor, state.fill(SequencerScreenState.MONITOR), TOLERANCE);
    }

    @Test
    void aStoppedReadoutAndRingReturnToTheStillPicture() {
        SequencerScreenState state = new SequencerScreenState();
        state.step(0, true, true, -1);
        state.sample(.3, true, 0, false);
        state.step(1, true, true, -1);
        state.sample(.4, true, 0, false);
        assertTrue(state.row() > 0);
        assertEquals(1, state.ringShare(), TOLERANCE);
        state.step(1, false, true, -1);
        state.sample(0, false, 0, false);
        state.step(3, false, true, -1);
        state.sample(0, false, 0, false);
        assertEquals(0, state.row(), TOLERANCE);
        assertEquals(0, state.ringShare(), TOLERANCE);
    }
}
