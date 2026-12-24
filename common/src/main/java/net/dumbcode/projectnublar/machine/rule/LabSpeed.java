package net.dumbcode.projectnublar.machine.rule;

/** Lab run times and energy at a server speed factor from 0.1 to 10. */
public final class LabSpeed {
    private LabSpeed() {
        throw new AssertionError("No instances");
    }

    /** Returns the ticks for one run at this speed. Even the shortest job needs one paid tick. */
    public static int runTicks(int ticks, double factor) {
        return Math.clamp(Math.round(ticks / factor), 1, Integer.MAX_VALUE);
    }

    /** Returns the whole FE per tick after upgrades. Only a free job can draw zero FE. */
    public static int drawFe(int fe, double factor) {
        return fe == 0 ? 0 : Math.clamp(Math.round(fe * factor), 1, Integer.MAX_VALUE);
    }

    /** Returns the capacity in FE. Faster machines need room for a larger payment. */
    public static int bufferFe(int fe, double factor) {
        return factor <= 1.0 ? fe : (int) Math.ceil(fe * factor);
    }
}
