package net.dumbcode.projectnublar.machine;

import java.util.Objects;
import net.dumbcode.projectnublar.machine.rule.MachineProgress;

/**
 * One job that a machine does again and again, for example "one cobblestone becomes one stone".
 * A machine makes its tasks once ({@link MachineBlockEntity#createTasks}), and its work loop
 * ({@link MachineBlockEntity#serverTick}) drives them.
 * <p>
 * A task runs while its machine is finished and its last {@link #canRun} check said yes. The work
 * loop checks again only after a slot change, a tier change, a change of the placed parts, a
 * power event ({@link MachineBlockEntity#markRulesDirty}) or a data reload, never on each tick.
 * Each powered tick adds one to the progress of every running task; when the progress reaches
 * the run time, the loop calls {@link #finish} and the progress goes back to 0.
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
    /** The most progress that a save can give: one below the largest int, so a tick can add one. */
    static final int MAX_LOADED_PROGRESS_TICKS = Integer.MAX_VALUE - 1;

    private final String nameKey;
    private int progressTicks;
    private boolean running;
    private boolean restarted;
    /** False when the last run end put no result in ({@link #endWithoutResult}). */
    private boolean runHadResult = true;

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
     * for example when the run starts again.
     */
    protected final void restart() {
        this.progressTicks = 0;
        this.restarted = true;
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
        this.progressTicks = Math.clamp(progressTicks, 0, currentRunTimeTicks() - 1);
        this.restarted = true;
    }

    boolean takeRestart() {
        boolean result = this.restarted;
        this.restarted = false;
        return result;
    }

    /** Returns the ticks of progress of the current run, 0 when no run has started. */
    public int progressTicks() {
        return this.progressTicks;
    }

    /**
     * Returns the share of the current run that is done, in thousandths, at the run time that
     * the work loop uses now.
     *
     * @return 0 to 1,000
     */
    public int perMille() {
        return MachineProgress.perMille(this.progressTicks, currentRunTimeTicks());
    }

    /**
     * Returns true when the last {@link #canRun} check said yes. A running task advances on each
     * tick that the machine has power for.
     */
    public boolean running() {
        return this.running;
    }

    /**
     * Returns the run time that the work loop uses now: the tier time, or the turbo time.
     *
     * @return the ticks, at least 1
     */
    public int currentRunTimeTicks() {
        return MachineTurbo.isOn() ? MachineTurbo.RUN_TIME_TICKS : runTimeTicks();
    }

    /** Returns the base time that the run-cost rule uses now: the base time, or the turbo time. */
    int currentBaseRunTimeTicks() {
        return MachineTurbo.isOn() ? MachineTurbo.RUN_TIME_TICKS : baseRunTimeTicks();
    }

    /** Asks {@link #canRun} and keeps the answer; the progress stays as it is. */
    void checkRules() {
        this.running = canRun();
    }

    /**
     * Marks the task as not running without asking {@link #canRun}; the progress stays as it is.
     * The work loop calls it in place of {@link #checkRules} while the machine is unfinished.
     */
    void clearRunning() {
        this.running = false;
    }

    /**
     * Adds one tick of progress; when the progress reaches the run time, ends the run: the
     * progress goes back to 0 and {@link #finish} runs.
     *
     * @return true when the run ended
     */
    boolean advance() {
        this.progressTicks++;
        if (this.progressTicks < currentRunTimeTicks()) {
            return false;
        }
        this.progressTicks = 0;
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
        int lastTick = currentRunTimeTicks() - 1;
        if (!this.running || this.progressTicks >= lastTick) {
            return false;
        }
        this.progressTicks = lastTick;
        return true;
    }

    /**
     * Sets the progress from a save.
     *
     * @param ticks the saved progress; a value below 0 counts as 0, and a value above
     *              {@link #MAX_LOADED_PROGRESS_TICKS} as that value, so the next tick's progress
     *              does not wrap below 0
     */
    void loadProgress(int ticks) {
        this.progressTicks = Math.clamp(ticks, 0, MAX_LOADED_PROGRESS_TICKS);
    }
}
