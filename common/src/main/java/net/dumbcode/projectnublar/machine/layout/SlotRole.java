package net.dumbcode.projectnublar.machine.layout;

/** What a machine slot is for. The role decides whether a player or a hopper may put items in. */
public enum SlotRole {
    /** An item that a task uses up. */
    INPUT(false),
    /** An item that a task makes. Extract only. */
    OUTPUT(true),
    /** A bucket or a tank item that fills or drains a machine tank. */
    FLUID(false),
    /** An item that the machine keeps and does not use up, such as a storage disc. */
    STORAGE(false),
    /** An item that changes how the machine works, such as an upgrade. */
    ENVIRONMENT(false),
    /** The finished product of a run that the player takes out. Extract only. */
    RESULT(true);

    private final boolean extractOnly;

    SlotRole(boolean extractOnly) {
        this.extractOnly = extractOnly;
    }

    /** Returns true when nothing may go into a slot of this role: output and result. */
    public boolean extractOnly() {
        return this.extractOnly;
    }
}
