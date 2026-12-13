package net.dumbcode.projectnublar.sequencer.rule;

/** Side-neutral game-time windows for the Sequencer's power edges (D518). */
public final class ScreenTimes {
    /** Game ticks in one second. */
    public static final int TICKS_PER_SECOND = 20;

    /** D518 mock-up guess: 0.7 s until both screens are black. */
    public static final int TURN_OFF = 14;

    /** D518 mock-up guess: 0.5 s for the housing and lamps to fade. */
    public static final int HOUSING_FADE = 10;

    /** D518 mock-up guess: 0.75 s until the whole picture is visible. */
    public static final int POWER_UP = 15;

    /** D518 mock-up guess: 1.2 s to load held progress after the picture opens. */
    public static final int METER_LOAD = 24;

    private ScreenTimes() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns whether the last power edge is still opening or closing the picture. A negative flip
     * time denotes a machine loaded without an edge. A clock behind the flip samples age zero. A
     * job with held progress can keep the renderer active beyond the opening window.
     */
    public static boolean inPowerMotion(boolean powered, long flipGameTime, long gameTime) {
        if (flipGameTime < 0) {
            return false;
        }
        long age = Math.max(gameTime, flipGameTime) - flipGameTime;
        return age < (powered ? POWER_UP : TURN_OFF);
    }
}
