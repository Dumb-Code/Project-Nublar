package net.dumbcode.projectnublar.machine;

/**
 * A thing with timed runs that the tester command {@code /projectnublar machine finish} can end at
 * once, such as a machine's block entity. The command knows only this type.
 */
public interface InstantFinish {
    /**
     * Moves every run that goes on now to its last tick, so that each one ends on its normal path.
     * A thing whose own step is many ticks away ends its runs in this call. Call it on the server
     * thread.
     *
     * @return how many runs it moved; 0 when nothing runs or every run is at its last tick
     */
    int finishRunsNow();
}
