package net.dumbcode.projectnublar.entity.dinosaur.ai.behavior.social;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProgressMonitorTest {

    @Test
    void firstUpdateOnlySetsTheBaseline() {
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(Double.NaN, 0L);
        assertFalse(monitor.update(0D, false, 7L, ProgressMonitor.WINDOW_TICKS));
        assertEquals(7L, monitor.lastProgressTick());
    }

    @Test
    void steadyProgressNeverStalls() {
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(Double.NaN, 0L);
        for (long tick = 0L; tick <= 200L; tick++) {
            assertFalse(monitor.update(tick * 0.1D, false, tick, ProgressMonitor.WINDOW_TICKS), "stalled at tick " + tick);
        }
    }

    @Test
    void lessThanHalfABlockIn40TicksIsStuck() {
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(Double.NaN, 0L);
        monitor.update(0D, false, 0L, ProgressMonitor.WINDOW_TICKS);
        for (long tick = 1L; tick < ProgressMonitor.WINDOW_TICKS; tick++) {
            assertFalse(monitor.update(0.4D, false, tick, ProgressMonitor.WINDOW_TICKS));
        }
        assertTrue(monitor.update(0.4D, false, ProgressMonitor.WINDOW_TICKS, ProgressMonitor.WINDOW_TICKS));
    }

    @Test
    void waitingIsNotStuck() {
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(Double.NaN, 0L);
        monitor.update(0D, false, 0L, ProgressMonitor.WINDOW_TICKS);
        for (long tick = 1L; tick <= 100L; tick++) {
            assertFalse(monitor.update(0D, true, tick, ProgressMonitor.WINDOW_TICKS));
        }
    }

    @Test
    void stuckFiresOnceThenStartsANewWindow() {
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(Double.NaN, 0L);
        monitor.update(0D, false, 0L, ProgressMonitor.WINDOW_TICKS);
        assertTrue(monitor.update(0D, false, 40L, ProgressMonitor.WINDOW_TICKS));
        assertFalse(monitor.update(0D, false, 41L, ProgressMonitor.WINDOW_TICKS));
        assertTrue(monitor.update(0D, false, 80L, ProgressMonitor.WINDOW_TICKS));
    }

    @Test
    void aMemberStuckForSeveralWindowsKeepsItsLastProgressTick() {
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(Double.NaN, 0L);
        monitor.update(0D, false, 5L, ProgressMonitor.WINDOW_TICKS);
        assertTrue(monitor.update(0D, false, 45L, ProgressMonitor.WINDOW_TICKS));
        assertTrue(monitor.update(0D, false, 85L, ProgressMonitor.WINDOW_TICKS));
        assertTrue(monitor.update(0D, false, 125L, ProgressMonitor.WINDOW_TICKS));
        assertEquals(5L, monitor.lastProgressTick());
    }

    @Test
    void aMemberThatTicksWithGapsIsJudgedByTheTimeThatPassed() {
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(0D, 100L);
        // Three calls in 39 ticks, and the fourth when the window of 40 ticks is over.
        assertFalse(monitor.update(0.1D, false, 113L, ProgressMonitor.WINDOW_TICKS));
        assertFalse(monitor.update(0.2D, false, 126L, ProgressMonitor.WINDOW_TICKS));
        assertFalse(monitor.update(0.3D, false, 139L, ProgressMonitor.WINDOW_TICKS));
        assertTrue(monitor.update(0.4D, false, 140L, ProgressMonitor.WINDOW_TICKS));
        // One call after a long gap is enough, and progress in the gap counts.
        assertTrue(monitor.update(0.4D, false, 500L, ProgressMonitor.WINDOW_TICKS));
        assertFalse(monitor.update(0.9D, false, 900L, ProgressMonitor.WINDOW_TICKS));
        assertEquals(900L, monitor.lastProgressTick());
    }

    @Test
    void theWindowFollowsTheOwnPaceOfTheAnimal() {
        assertEquals(40, ProgressMonitor.windowTicks(0.25D));
        assertEquals(40, ProgressMonitor.windowTicks(0.252111D), "Gallimimus");
        assertEquals(51, ProgressMonitor.windowTicks(0.223473D), "Tyrannosaurus");
        assertEquals(79, ProgressMonitor.windowTicks(0.178269D), "Triceratops");
        assertEquals(120, ProgressMonitor.windowTicks(0.133064D), "a Brachiosaurus hatchling: 142 without the limit");
        assertEquals(120, ProgressMonitor.windowTicks(0D), "an animal that cannot move");
    }

    @Test
    void aStuckTriceratopsIsReportedAtItsLongerWindow() {
        int window = ProgressMonitor.windowTicks(0.178269D);
        ProgressMonitor monitor = new ProgressMonitor();
        monitor.reset(Double.NaN, 0L);
        monitor.update(0D, false, 0L, window);
        for (long tick = 1L; tick < 79L; tick++) {
            assertFalse(monitor.update(0.4D, false, tick, window), "stuck at tick " + tick);
        }
        assertTrue(monitor.update(0.4D, false, 79L, window));
    }
}
