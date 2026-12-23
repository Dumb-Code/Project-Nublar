package net.dumbcode.projectnublar.incubator.rule;

/** What an egg place of the bed shows, with the id that the server sends for it. */
public enum EggKind {
    /** The place is empty. */
    NONE(0),
    /** An unincubated egg, also while it stalls. */
    INCUBATING(1),
    /** An incubated egg. */
    READY(2),
    /** A Cracked Artificial Egg. */
    DEAD(3);

    private static final EggKind[] kinds = values();

    private final int id;

    EggKind(int id) {
        this.id = id;
    }

    /** Returns the id that the server sends for this kind. */
    public int id() {
        return id;
    }

    /** Returns the kind for an id, or {@link #NONE} for an unknown id. */
    public static EggKind byId(int id) {
        for (EggKind kind : kinds) {
            if (kind.id == id) {
                return kind;
            }
        }
        return NONE;
    }
}
