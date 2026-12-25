package net.dumbcode.projectnublar.power.rule;

/** The Advanced Generator's breaker, driven by clicks and elapsed server ticks. */
public final class BreakerRule {
    /** Start value and guess for the lock after a stop or a cleared trip, in ticks. */
    public static final int STROKE_TICKS = 15;

    /** Start value for the engine start after the first click, in ticks. */
    public static final int ENGINE_START_TICKS = 63;

    private BreakerRule() {
        throw new AssertionError("No instances");
    }

    /** The four states of the breaker, independent of the fuel supply. */
    public enum State {
        OFF,
        STARTING,
        ON,
        TRIPPED
    }

    /** The action of one click. Both STOP and CLEAR_TRIP leave the switch off. */
    public enum Click {
        START,
        STOP,
        CLEAR_TRIP,
        NONE
    }

    /** Returns the breaker state, giving the trip and then the starting stroke priority. */
    public static State state(boolean switchedOff, boolean starting, boolean tripped) {
        if (tripped) {
            return State.TRIPPED;
        }
        if (starting) {
            return State.STARTING;
        }
        return switchedOff ? State.OFF : State.ON;
    }

    /** Returns the action of a pump, sneak or menu click. Only the off stroke locks out a start. */
    public static Click onClick(State state, long ticksSinceChange) {
        return switch (state) {
            case OFF -> ticksSinceChange >= STROKE_TICKS ? Click.START : Click.NONE;
            case STARTING -> Click.NONE;
            case ON -> Click.STOP;
            case TRIPPED -> Click.CLEAR_TRIP;
        };
    }

    /** Returns whether a pending start is due, including on the first tick after a reload. */
    public static boolean engineStarts(long ticksSinceStartClick) {
        return ticksSinceStartClick >= ENGINE_START_TICKS;
    }
}
