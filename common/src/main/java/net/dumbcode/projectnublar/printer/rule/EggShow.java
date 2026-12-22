package net.dumbcode.projectnublar.printer.rule;

/** The egg that the printer shows on the platform. */
public enum EggShow {
    /** The printer is incomplete or another item occupies the egg output. */
    NONE(0),
    /** The idle printer shows a transparent egg. */
    GHOST(1),
    /** The printer shows the printed part of the egg, including while power is off. */
    PRINTING(2),
    /** The complete egg waits in the output. */
    READY(3);

    private static final EggShow[] kinds = values();

    private final int id;

    EggShow(int id) {
        this.id = id;
    }

    /** Returns the id that the printer sends to the client. */
    public int id() {
        return id;
    }

    /** Returns the egg for a synced id, or {@link #NONE} for an unknown id. */
    public static EggShow byId(int id) {
        for (EggShow kind : kinds) {
            if (kind.id == id) {
                return kind;
            }
        }
        return NONE;
    }
}
