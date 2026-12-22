package net.dumbcode.projectnublar.printer.rule;

/** The screen state of the Egg Printer and its id in the menu data. */
public enum PrintState {
    IDLE(0),
    NEEDS_SYRINGE(1),
    NEEDS_BONE_MEAL(2),
    PRINTING(3),
    NO_POWER(4),
    OUTPUT_FULL(5),
    DONE(6),
    FAILED(7);

    private static final PrintState[] states = values();

    private final int id;

    PrintState(int id) {
        this.id = id;
    }

    /** Returns the id that the menu sends for this state. */
    public int id() {
        return id;
    }

    /** Returns the state for a menu id, or {@link #IDLE} for an unknown id. */
    public static PrintState byId(int id) {
        for (PrintState state : states) {
            if (state.id == id) {
                return state;
            }
        }
        return IDLE;
    }
}
