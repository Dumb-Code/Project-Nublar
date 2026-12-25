package net.dumbcode.projectnublar.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.dumbcode.projectnublar.TestBootstrap;
import net.dumbcode.projectnublar.machine.rule.DoorSwing;
import net.dumbcode.projectnublar.machine.rule.RunClock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The {@code ANIMATED} rule: the block entity renderer draws an unfinished machine, a working
 * machine, a machine in the 60 ticks after its work stops, and a machine whose screen is open or
 * whose door still swings shut; else the block model draws it. Also the rules that give a task a
 * new clock and that keep the work loop awake for one more tick.
 */
class MachineFlagsTest {
    /** The game time of the last tick of work in these tests. */
    private static final long STOPPED_AT = 1_000L;

    @BeforeAll
    static void bootstrap() {
        TestBootstrap.ensure();
    }

    @Test
    void aStoppedClockRefreshesOnlyWhenItsProgressChanges() {
        int duration = MachineBlockEntity.ACTIVE_LOOK_TICKS;
        RunClock stopped = new RunClock(STOPPED_AT, duration / 2, duration, false);
        long now = STOPPED_AT + duration;
        assertFalse(MachineBlockEntity.needsProgressSync(stopped, stopped.ticksAtEdge(), now));
        assertTrue(MachineBlockEntity.needsProgressSync(stopped, 0, now));
    }

    @Test
    void aRestartedTaskWithARunningClockGetsANewClock() {
        RunClock running = new RunClock(STOPPED_AT, 2, 10, true);
        assertTrue(MachineBlockEntity.needsRestartSync(running, true));
    }

    @Test
    void aRestartedTaskWithAStoppedClockAtZeroKeepsIt() {
        assertFalse(MachineBlockEntity.needsRestartSync(RunClock.STOPPED, true));
    }

    @Test
    void aTaskThatWasNotRestartedGetsNoClockFromTheMark() {
        RunClock running = new RunClock(STOPPED_AT, 2, 10, true);
        assertFalse(MachineBlockEntity.needsRestartSync(running, false));
        assertFalse(MachineBlockEntity.needsRestartSync(RunClock.STOPPED, false));
    }

    @Test
    void aTaskStartedAtAProgressWithARunningClockGetsANewClock() {
        RunClock running = new RunClock(STOPPED_AT, 60, 100, true);
        StartedTask task = new StartedTask();

        task.start(60);
        assertEquals(60, task.progressTicks(), "the progress is set at once");
        // The clock shows the same 60 ticks, so only the mark can ask for a new one.
        assertFalse(MachineBlockEntity.needsProgressSync(running, 60, STOPPED_AT));
        assertTrue(MachineBlockEntity.needsRestartSync(running, task.takeRestart()));
        assertFalse(MachineBlockEntity.needsRestartSync(running, task.takeRestart()),
                "the mark asks once");

        task.start(-1);
        assertEquals(0, task.progressTicks(), "a progress below 0");
        task.start(100);
        assertEquals(99, task.progressTicks(), "a progress of the whole run");
    }

    @Test
    void aMachineThatNeedsATickKeepsItsEdgePending() {
        assertTrue(MachineBlockEntity.staysAwake(false, false, false, true, false));
    }

    @Test
    void aCountToDarkKeepsTheMachineAwake() {
        assertTrue(MachineBlockEntity.staysAwake(false, false, false, false, true));
    }

    @Test
    void aMachineThatNeedsNoTickSleepsAsToday() {
        assertFalse(MachineBlockEntity.staysAwake(false, false, false, false, false));
        assertTrue(MachineBlockEntity.staysAwake(true, false, false, false, false), "pending sync");
        assertTrue(MachineBlockEntity.staysAwake(false, true, false, false, false), "moving look");
        assertTrue(MachineBlockEntity.staysAwake(false, false, true, false, false), "puff due");
    }

    @Test
    void unfinishedIsAnimated() {
        assertTrue(MachineBlockEntity.animated(false, false, STOPPED_AT + 500L, STOPPED_AT));
        assertTrue(MachineBlockEntity.animated(false, false, 0L, Long.MIN_VALUE));
    }

    @Test
    void activeIsAnimated() {
        assertTrue(MachineBlockEntity.animated(true, true, STOPPED_AT + 500L, STOPPED_AT));
        assertTrue(MachineBlockEntity.animated(true, true, 0L, Long.MIN_VALUE));
    }

    @Test
    void fiftyNineTicksAfterWorkIsAnimated() {
        assertTrue(MachineBlockEntity.animated(true, false, STOPPED_AT, STOPPED_AT));
        assertTrue(MachineBlockEntity.animated(true, false,
                STOPPED_AT + MachineBlockEntity.ACTIVE_LOOK_TICKS - 1, STOPPED_AT));
    }

    @Test
    void sixtyTicksAfterWorkIsStill() {
        assertFalse(MachineBlockEntity.animated(true, false,
                STOPPED_AT + MachineBlockEntity.ACTIVE_LOOK_TICKS, STOPPED_AT));
        assertFalse(MachineBlockEntity.animated(true, false, 0L, Long.MIN_VALUE),
                "a machine that never worked is still");
    }

    @Test
    void anOpenScreenIsAnimated() {
        assertTrue(MachineBlockEntity.screenAnimated(true, STOPPED_AT, DoorSwing.OPEN_ANGLE,
                STOPPED_AT + 500L), "an open screen with its door at rest");
        assertTrue(MachineBlockEntity.screenAnimated(true, STOPPED_AT, DoorSwing.CLOSED_ANGLE,
                STOPPED_AT), "a screen that has just opened");
    }

    @Test
    void aClosingDoorIsAnimatedUntilItIsShut() {
        assertTrue(MachineBlockEntity.screenAnimated(false, STOPPED_AT, DoorSwing.OPEN_ANGLE,
                STOPPED_AT + 9L), "a door 9 ticks into its 10-tick swing shut");
        assertFalse(MachineBlockEntity.screenAnimated(false, STOPPED_AT, DoorSwing.OPEN_ANGLE,
                STOPPED_AT + 10L), "a door at the end of its swing shut");
        // A close 4 ticks into the opening swing starts from 57.6 degrees: shut 4 ticks later.
        float halfOpen = DoorSwing.angle(true, STOPPED_AT - 4L, DoorSwing.CLOSED_ANGLE,
                STOPPED_AT, 0.0F);
        assertTrue(MachineBlockEntity.screenAnimated(false, STOPPED_AT, halfOpen,
                STOPPED_AT + 3L), "a door that closes from 57.6 degrees, 3 ticks later");
        assertFalse(MachineBlockEntity.screenAnimated(false, STOPPED_AT, halfOpen,
                STOPPED_AT + 4L), "a door that closes from 57.6 degrees, 4 ticks later");
    }

    @Test
    void aShutDoorWithAClosedScreenIsStill() {
        assertFalse(MachineBlockEntity.screenAnimated(false, 0L, DoorSwing.CLOSED_ANGLE,
                STOPPED_AT), "a machine whose screen never opened");
    }

    /** A task with a run of 100 ticks that a test starts at any progress. */
    private static final class StartedTask extends MachineTask {
        StartedTask() {
            super("task.projectnublar.rule_machine.started");
        }

        void start(int progressTicks) {
            startAt(progressTicks);
        }

        @Override
        protected int baseRunTimeTicks() {
            return 100;
        }

        @Override
        protected int runTimeTicks() {
            return 100;
        }

        @Override
        protected boolean canRun() {
            return true;
        }

        @Override
        protected void finish() {
        }
    }
}
