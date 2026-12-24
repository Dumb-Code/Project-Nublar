package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The work kept across speed changes, saves and the tester command that ends a run. */
class MachineTaskTest {
    /** The run time of the test task, in ticks. */
    private static final int RUN_TIME_TICKS = 200;

    @Test
    void aSavedProgressAtTheIntLimitEndsTheRunAtTheNextTick() {
        CountingTask task = new CountingTask();
        task.loadProgress(Integer.MAX_VALUE, RUN_TIME_TICKS, 0);

        assertTrue(task.advance(), "the run did not end at the tick after the load");

        assertEquals(0, task.progressTicks());
        assertEquals(1, task.finished);
    }

    @Test
    void aNegativeSavedProgressLoadsAsZero() {
        CountingTask task = new CountingTask();
        task.loadProgress(-5, RUN_TIME_TICKS, 0);

        assertEquals(0, task.progressTicks());
    }

    @Test
    void aFasterRunTimeAt25PercentLeaves75PercentOfTheNewTime() {
        CountingTask task = new CountingTask();
        task.startAt(50);
        task.time = 40;
        assertEquals(250, task.perMille());
        assertEquals(10, task.progressTicks());
        for (int tick = 1; tick < 30; tick++) {
            assertFalse(task.advance());
        }
        assertTrue(task.advance());
        assertEquals(1, task.finished);
        assertEquals(0, task.done());
    }

    @Test
    void aSlowerRunTimeDoesNotThrowTheBarBack() {
        CountingTask task = new CountingTask();
        task.time = 40;
        task.startAt(10);
        task.time = 200;
        assertEquals(250, task.perMille());
        assertEquals(50, task.progressTicks());
        assertFalse(task.advance());
        assertEquals(51, task.progressTicks());
    }

    @Test
    void loadWithNoRunTicksCountsThePresentRunTime() {
        CountingTask task = new CountingTask();
        task.time = 40;
        task.loadProgress(10, 0, 0);
        assertEquals(250, task.perMille());
        task.time = 200;
        assertEquals(50, task.progressTicks());
    }

    @Test
    void aSaveWithItsShareLoadsTheExactShare() {
        CountingTask task = new CountingTask();
        long threeEighths = 3L << 47;
        task.loadProgress(2, 4, threeEighths);
        assertEquals(threeEighths, task.done());
        assertEquals(75, task.progressTicks());
        assertEquals(375, task.perMille());
        task.time = 4;
        assertEquals(2, task.progressTicks());
        assertEquals(375, task.perMille(), "the bar must not use the rounded tick");
        assertFalse(task.advance());
        assertFalse(task.advance());
        assertTrue(task.advance());
    }

    @Test
    void aSaveWithOnlyTicksLoadsFromTheTicks() {
        CountingTask task = new CountingTask();
        task.loadProgress(1, 4, 0);
        assertEquals(50, task.progressTicks());
        assertEquals(250, task.perMille());
    }

    @Test
    void aShareThatDoesNotFitItsTicksIsNotUsed() {
        CountingTask task = new CountingTask();
        task.loadProgress(1, 4, 1L << 49);
        assertEquals(250, task.perMille());
        assertEquals(50, task.progressTicks());
        task.loadProgress(3, 4, 1L << 50);
        assertEquals(750, task.perMille());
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
        task.loadProgress(5, RUN_TIME_TICKS, 0);

        assertFalse(task.skipToLastTick(), "a task that does not run was moved");
        assertEquals(5, task.progressTicks());
    }

    /** A task with a variable run time that counts its finished runs. */
    private static final class CountingTask extends MachineTask {
        private int time = RUN_TIME_TICKS;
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
            return this.time;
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
