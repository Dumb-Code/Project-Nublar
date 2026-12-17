package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * The progress of a machine task as a save loads it: a saved value that the next tick would wrap
 * below 0 is cut, so the run ends instead of sticking with a negative progress. And the skip to the
 * last tick of a run, which the tester command {@code machine finish} uses.
 */
class MachineTaskTest {
    /** The run time of the test task, in ticks. */
    private static final int RUN_TIME_TICKS = 200;

    @Test
    void aSavedProgressAtTheIntLimitEndsTheRunAtTheNextTick() {
        CountingTask task = new CountingTask();
        task.loadProgress(Integer.MAX_VALUE);

        assertTrue(task.advance(), "the run did not end at the tick after the load");

        assertEquals(0, task.progressTicks());
        assertEquals(1, task.finished);
    }

    @Test
    void aNegativeSavedProgressLoadsAsZero() {
        CountingTask task = new CountingTask();
        task.loadProgress(-5);

        assertEquals(0, task.progressTicks());
    }

    @Test
    void skipToLastTickEndsTheRunAtTheNextTick() {
        CountingTask task = new CountingTask();
        task.checkRules();
        task.advance();

        assertTrue(task.skipToLastTick(), "a running task was not moved");
        assertEquals(RUN_TIME_TICKS - 1, task.progressTicks());
        assertEquals(0, task.finished, "the skip itself ended the run");
        assertFalse(task.skipToLastTick(), "a task at its last tick was moved again");

        assertTrue(task.advance(), "the run did not end at the tick after the skip");
        assertEquals(0, task.progressTicks());
        assertEquals(1, task.finished);
    }

    @Test
    void skipToLastTickDoesNothingToATaskThatDoesNotRun() {
        CountingTask task = new CountingTask();
        task.loadProgress(5);

        assertFalse(task.skipToLastTick(), "a task that does not run was moved");
        assertEquals(5, task.progressTicks());
    }

    /** A task with a fixed run time that counts its finished runs. */
    private static final class CountingTask extends MachineTask {
        private int finished;

        CountingTask() {
            super("task.projectnublar.rule_machine.counting");
        }

        @Override
        protected int baseRunTimeTicks() {
            return RUN_TIME_TICKS;
        }

        @Override
        protected int runTimeTicks() {
            return RUN_TIME_TICKS;
        }

        @Override
        protected boolean canRun() {
            return true;
        }

        @Override
        protected void finish() {
            this.finished++;
        }
    }
}
