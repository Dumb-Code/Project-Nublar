package net.dumbcode.projectnublar.machine;

import java.util.Objects;
import net.dumbcode.projectnublar.config.NublarConfig;
import net.dumbcode.projectnublar.machine.rule.LabSpeed;
import net.dumbcode.projectnublar.machine.rule.RunShare;

/**
 * One job that a machine does again and again, for example "one cobblestone becomes one stone".
 * A machine makes its tasks once ({@link MachineBlockEntity#createTasks}), and its work loop
 * ({@link MachineBlockEntity#serverTick}) drives them.
 * <p>
 * A task runs while its machine is finished and its last {@link #canRun} check said yes. The work
 * loop checks again only after a slot change, a tier change, a change of the placed parts, a
 * power event ({@link MachineBlockEntity#markRulesDirty}) or a data reload, never on each tick.
 * Each powered tick adds its share of work at the current speed. A speed change leaves the work
 * already done intact. At the end of the run the loop resets the share and calls {@link #finish}.
 * A run that stops, for lack of power or because {@code canRun} turned false, keeps its progress
 * and goes on from there when it can run again, unless the task sets it back ({@link #restart}) or
 * to another value ({@link #startAt}).
 * <p>
 * While turbo is on ({@link MachineTurbo}), the loop uses {@link MachineTurbo#RUN_TIME_TICKS} as
 * both run times of the task.
 * <p>
 * Game-thread only.
 */
public abstract class MachineTask {
    private final String nameKey;
    private long done;
    private boolean running;
    private boolean restarted;
    /** False when the last run end put no result in ({@link #endWithoutResult}). */
    private boolean runHadResult = true;
    /** True when the current run began after the machine's baseline ({@link AwayCredit}). */
    private boolean noPast;
    /** True while the machine does ticks of the past. */
    private boolean inReplay;

    /**
     * Makes a task with no progress, not running.
     *
     * @param nameKey the language key of the task's name
     */
    protected MachineTask(String nameKey) {
        this.nameKey = Objects.requireNonNull(nameKey, "nameKey");
    }

    /** Returns the language key of the task's name. */
    public String nameKey() {
        return this.nameKey;
    }

    /**
     * Returns the ticks of one run at the base tier, with no upgrade. The run-cost rule divides
     * it by {@link #runTimeTicks} to get the speed.
     *
     * @return the ticks, at least 1
     */
    protected abstract int baseRunTimeTicks();

    /**
     * Returns the ticks of one run at the machine's current upgrade tier.
     *
     * @return the ticks, at least 1
     */
    protected abstract int runTimeTicks();

    /**
     * Returns true when a run can go on: its inputs are present and the result has room. The work
     * loop calls it only after a slot change, a tier change or a power event, so it may do a
     * recipe lookup (through a {@link MachineLookupCache}). It must not change the machine.
     *
     * @return true when the task can run
     */
    protected abstract boolean canRun();

    /**
     * Ends one run: takes the inputs and puts the result in. The work loop calls it in the tick
     * in which the progress reaches the run time, at most once per run, and only while the last
     * {@link #canRun} check said yes. In a machine with more than one task, another task's
     * {@code finish} earlier in the same tick may have changed the slots since that check, so
     * this method checks the inputs that it takes. A change of the slots must go through the
     * container ({@code setItem}, {@code removeItem}, or {@code setChanged} after a change in
     * place), so that the work loop checks the rules again. A {@code finish} that puts no result
     * in calls {@link #endWithoutResult}.
     */
    protected abstract void finish();

    /**
     * Marks the run that {@link #finish} ends now as one with no result, for example because an
     * input is gone or the run holds at its end for room: the work loop then plays no
     * {@code finished} sound for it. The loop still sets the progress back to 0 and checks the
     * rules again. Call it only from {@code finish}; each run end starts as one with a result.
     */
    protected final void endWithoutResult() {
        this.runHadResult = false;
    }

    /**
     * Returns false when the last run end put no result in ({@link #endWithoutResult}); true
     * after any other run end.
     */
    boolean runHadResult() {
        return this.runHadResult;
    }

    /**
     * Sets the progress of the current run back to 0, for a task whose run starts again when its
     * inputs change. The client's clock of the task takes the new progress at its next change,
     * for example when the run starts again. In the wait for a power line this makes a job of now:
     * it gets no tick of the time before it.
     */
    protected final void restart() {
        this.done = 0;
        this.restarted = true;
        markNewJob();
    }

    /**
     * Sets the progress of the current run at once, for a task whose input brings its own share
     * of a run. As after {@link #restart}, a clock that runs on the client takes the new progress
     * at the next tick of the work loop, and a stopped clock when its progress changed. It ends no
     * run: the progress stays at least one tick below the run time that the loop uses now.
     *
     * @param progressTicks the ticks that are done; a value below 0 counts as 0, and a value at or
     *                      above the run time as the last tick of the run
     */
    protected final void startAt(int progressTicks) {
        this.done = RunShare.ofTicks(progressTicks, currentRunTimeTicks());
        this.restarted = true;
        markNewJob();
    }

    /** A run that a replay starts, such as the next fossil of a stack, belongs to the past. */
    private void markNewJob() {
        if (!this.inReplay) {
            this.noPast = true;
        }
    }

    /**
     * Returns true when the current run began after the machine's baseline was made. In a replay
     * such a task does not run.
     */
    final boolean hasNoPast() {
        return this.noPast;
    }

    /** Sets what {@link #hasNoPast} returns: a new baseline clears it, a load brings it back. */
    final void setNoPast(boolean noPast) {
        this.noPast = noPast;
    }

    /** Tells the task whether the ticks that follow are ticks of the past. */
    final void setInReplay(boolean inReplay) {
        this.inReplay = inReplay;
    }

    boolean takeRestart() {
        boolean result = this.restarted;
        this.restarted = false;
        return result;
    }

    /** Returns the exact share for the save, including work between two shown ticks. */
    final long done() {
        return this.done;
    }

    /** Returns the ticks of progress at the current speed, rounded to the nearest tick. */
    public int progressTicks() {
        return RunShare.ticks(this.done, currentRunTimeTicks());
    }

    /**
     * Returns the share of the current run that is done, in thousandths, before tick rounding.
     *
     * @return 0 to 1,000
     */
    public int perMille() {
        return RunShare.perMille(this.done);
    }

    /**
     * Returns true when the last {@link #canRun} check said yes. A running task advances on each
     * tick that the machine has power for.
     */
    public boolean running() {
        return this.running;
    }

    /**
     * Returns the tier time at the current lab speed. Turbo sets a fixed time.
     *
     * @return the ticks, at least 1
     */
    public int currentRunTimeTicks() {
        return MachineTurbo.isOn() ? MachineTurbo.RUN_TIME_TICKS
                : LabSpeed.runTicks(runTimeTicks(), NublarConfig.labSpeed());
    }

    /** Returns the base time at the same speed as the tier time for the run-cost rule. */
    int currentBaseRunTimeTicks() {
        return MachineTurbo.isOn() ? MachineTurbo.RUN_TIME_TICKS
                : LabSpeed.runTicks(baseRunTimeTicks(), NublarConfig.labSpeed());
    }

    /**
     * Asks {@link #canRun} and keeps the answer; the progress stays as it is. In a replay, a task
     * with no past does not run.
     */
    void checkRules() {
        this.running = !(this.inReplay && this.noPast) && canRun();
    }

    /**
     * Marks the task as not running without asking {@link #canRun}; the progress stays as it is.
     * The work loop calls it in place of {@link #checkRules} while the machine is unfinished.
     */
    void clearRunning() {
        this.running = false;
    }

    /**
     * Adds one paid tick at the current speed. A complete run resets the share before calling
     * {@link #finish}.
     *
     * @return true when the run ended
     */
    boolean advance() {
        this.done += RunShare.perTick(currentRunTimeTicks());
        if (this.done < RunShare.FULL) {
            return false;
        }
        this.done = 0;
        this.runHadResult = true;
        finish();
        return true;
    }

    /**
     * Moves the current run to its last tick, so that the next paid tick ends it on the normal path
     * ({@link #advance}). A task that does not run, or that is at its last tick, stays as it is.
     *
     * @return true when the progress moved
     */
    final boolean skipToLastTick() {
        if (!this.running) {
            return false;
        }
        int time = currentRunTimeTicks();
        long lastTick = RunShare.ofTicks(time - 1, time);
        if (this.done >= lastTick) {
            return false;
        }
        this.done = lastTick;
        return true;
    }

    /**
     * Restores the exact share if it agrees with the saved ticks. Old saves have only ticks.
     *
     * @param ticks the saved ticks of progress
     * @param runTicks the saved duration, or 0 to use the current duration
     * @param share the work done, or 0 if absent
     */
    void loadProgress(int ticks, int runTicks, long share) {
        int time = runTicks > 0 ? runTicks : currentRunTimeTicks();
        if (share >= 0 && share < RunShare.FULL && RunShare.ticks(share, time) == ticks) {
            this.done = share;
        } else {
            this.done = RunShare.ofTicks(ticks, time);
        }
    }
}
