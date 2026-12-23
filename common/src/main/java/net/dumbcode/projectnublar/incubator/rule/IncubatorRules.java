package net.dumbcode.projectnublar.incubator.rule;

import net.dumbcode.projectnublar.machine.rule.MachineIssue;

/** The run, the bed, the plant matter gauge and the screen state of the Incubator. */
public final class IncubatorRules {
    /** The eggs that the bed holds. */
    public static final int EGG_PLACES = 9;

    /** The size of an egg in the nest against its item model. */
    public static final float EGG_SCALE = 0.5F;

    /** The width of the bed pane on the screen, in GUI pixels. */
    public static final int PANE_WIDTH = 158;

    /** The height of the bed pane on the screen, in GUI pixels. */
    public static final int PANE_HEIGHT = 115;

    /** Half the side of an egg's marker on the pane, in GUI pixels. */
    public static final int MARKER_HALF = 8;

    /** The lowest pane x of a marker's centre. */
    public static final int PANE_MIN_X = 8;

    /** The highest pane x of a marker's centre. */
    public static final int PANE_MAX_X = 149;

    /** The lowest pane y of a marker's centre: a marker stays under the status chip. */
    public static final int PANE_MIN_Y = 30;

    /** The highest pane y of a marker's centre: a marker stays above the row of the slots. */
    public static final int PANE_MAX_Y = 90;

    /** The model x of an egg at the left end of the pane, beside the arm. */
    public static final float NEST_MIN_X = 7.5F;

    /** The model x of an egg at the right end of the pane. */
    public static final float NEST_MAX_X = 24.5F;

    /** The model z of an egg at the bottom end of the pane, the front of the machine. */
    public static final float NEST_MIN_Z = -8.5F;

    /** The model z of an egg at the top end of the pane. */
    public static final float NEST_MAX_Z = 8.5F;

    /** The model y of the top of the tray, on which the eggs rest. */
    public static final float TRAY_TOP_Y = 19;

    private static final int TICKS_PER_MINUTE = 1200;
    private static final int SCREEN_ROWS = 6;
    private static final int NO_PLANT_MATTER = MachineIssue.maskOf(MachineIssue.NO_PLANT_MATTER);

    private IncubatorRules() {
        throw new AssertionError("No instances");
    }

    /** Returns whether an egg's marker can have its centre at this place of the pane. */
    public static boolean inPane(int px, int py) {
        return px >= PANE_MIN_X && px <= PANE_MAX_X && py >= PANE_MIN_Y && py <= PANE_MAX_Y;
    }

    /** Returns the model x in the nest of a pane x. */
    public static float nestX(int px) {
        float share = (float) (px - PANE_MIN_X) / (PANE_MAX_X - PANE_MIN_X);
        return NEST_MIN_X + share * (NEST_MAX_X - NEST_MIN_X);
    }

    /** Returns the model z in the nest of a pane y. The bottom of the pane is the front. */
    public static float nestZ(int py) {
        float share = (float) (py - PANE_MIN_Y) / (PANE_MAX_Y - PANE_MIN_Y);
        return NEST_MAX_Z - share * (NEST_MAX_Z - NEST_MIN_Z);
    }

    /** Returns the nearest pane x of a model x in the nest. */
    public static int paneX(float nestX) {
        float share = (nestX - NEST_MIN_X) / (NEST_MAX_X - NEST_MIN_X);
        return Math.round(PANE_MIN_X + share * (PANE_MAX_X - PANE_MIN_X));
    }

    /** Returns the nearest pane y of a model z in the nest. */
    public static int paneY(float nestZ) {
        float share = (NEST_MAX_Z - nestZ) / (NEST_MAX_Z - NEST_MIN_Z);
        return Math.round(PANE_MIN_Y + share * (PANE_MAX_Y - PANE_MIN_Y));
    }

    /**
     * Returns how many items can move from the slot into the gauge. A gauge above the capacity,
     * after a change to a smaller container, takes nothing and loses nothing.
     */
    public static int intake(int itemsInSlot, int gauge, int capacity) {
        return Math.max(0, Math.min(itemsInSlot, capacity - gauge));
    }

    /**
     * Returns the duration of an incubation in ticks, at least 1.
     *
     * @param minutes the configured minutes with the base lamp
     * @param bulbScale the share of that time which the bulb needs
     */
    public static int runTicks(int minutes, double bulbScale) {
        return (int) Math.max(1, Math.round(minutes * TICKS_PER_MINUTE * bulbScale));
    }

    /**
     * Returns the ticks at which an egg starts that has a share of its incubation behind it. The
     * run always has at least one tick left.
     *
     * @param share the share from 0 to 1; a value below 0 ("not set") counts as 0
     * @param runTicks the run time, at least 1
     */
    public static int startTicks(double share, int runTicks) {
        return Math.clamp(Math.round(share * runTicks), 0, runTicks - 1);
    }

    /**
     * Returns the ticks that are the same share of a changed run time, so a new bulb gives no
     * progress and takes none. Half a tick rounds up. The run always has at least one tick left.
     *
     * @param progressTicks the ticks of the old run that are done, at least 0
     * @param oldRunTicks the old run time, at least 1
     * @param newRunTicks the new run time, at least 1
     */
    public static int rescaled(int progressTicks, int oldRunTicks, int newRunTicks) {
        // Whole numbers: a share as a double can fall just under a half.
        long rounded = (2L * progressTicks * newRunTicks + oldRunTicks) / (2L * oldRunTicks);
        return Math.clamp(rounded, 0, newRunTicks - 1);
    }

    /** Returns the whole percent of a run that is done, rounded down, from 0 to 99. */
    public static int percent(int progressTicks, int runTicks) {
        return Math.clamp(progressTicks * 100L / runTicks, 0, 99);
    }

    /** Returns whether an egg that did not advance for this many ticks dies. */
    public static boolean dies(int stallTicks, int stallDeathMinutes) {
        return stallTicks >= stallDeathMinutes * TICKS_PER_MINUTE;
    }

    /** Returns whether the incubation of an egg fails on this roll. */
    public static boolean fails(float roll, double failureChance) {
        return roll < failureChance;
    }

    /**
     * Returns the first screen state that applies. An active fault comes before a dead egg, and a
     * dead egg before the eggs that still incubate.
     */
    public static IncubatorState state(boolean noPower, IncubatorFacts facts) {
        if (noPower) {
            return IncubatorState.NO_POWER;
        }
        if (waitsForPlantMatter(facts)) {
            return IncubatorState.NO_PLANT_MATTER;
        }
        if (facts.dead() > 0) {
            return IncubatorState.EGG_DIED;
        }
        if (facts.taskRuns()) {
            return IncubatorState.INCUBATING;
        }
        if (facts.incubated() > 0) {
            return IncubatorState.DONE;
        }
        if (facts.unincubated() == 0 && (facts.gauge() > 0 || facts.plantInSlot() > 0)) {
            return IncubatorState.ADD_EGG;
        }
        return IncubatorState.EMPTY;
    }

    /**
     * Returns the fault bits of the Incubator: an egg that waits for plant matter. A bed with no
     * egg has no fault. The machine framework checks power separately.
     */
    public static int issueBits(IncubatorFacts facts) {
        return waitsForPlantMatter(facts) ? NO_PLANT_MATTER : 0;
    }

    private static boolean waitsForPlantMatter(IncubatorFacts facts) {
        return facts.unincubated() > 0 && facts.gauge() == 0;
    }

    /** Returns the lit rows of the arm base's screen, 0 to 6, for a progress from 0 to 1. */
    public static int screenRows(float share) {
        return Math.clamp((long) Math.ceil(share * SCREEN_ROWS), 0, SCREEN_ROWS);
    }
}
