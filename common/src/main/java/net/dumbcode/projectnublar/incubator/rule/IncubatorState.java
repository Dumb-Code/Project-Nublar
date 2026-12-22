package net.dumbcode.projectnublar.incubator.rule;

/** The screen state of the Incubator and its id in the menu data. */
public enum IncubatorState {
    EMPTY(0),
    ADD_EGG(1),
    INCUBATING(2),
    NO_PLANT_MATTER(3),
    NO_POWER(4),
    EGG_DIED(5),
    DONE(6);

    private static final IncubatorState[] states = values();

    private final int id;

    IncubatorState(int id) {
        this.id = id;
    }

    /** Returns the id that the menu sends for this state. */
    public int id() {
        return id;
    }

    /** Returns the state for a menu id, or {@link #EMPTY} for an unknown id. */
    public static IncubatorState byId(int id) {
        for (IncubatorState state : states) {
            if (state.id == id) {
                return state;
            }
        }
        return EMPTY;
    }
}
