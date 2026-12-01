package net.dumbcode.projectnublar.machine;

/**
 * The tester switch that makes every machine job short: while it is on, the work loop uses
 * {@link #RUN_TIME_TICKS} as every run time of every task, the base time and the tier time, so
 * each job finishes in 20 progress ticks and draws the base draw times its run-cost factor. The
 * switch lives in memory only and is not saved. Each loader turns it off at every server start
 * (NeoForge {@code ServerStartingEvent}, Fabric {@code ServerLifecycleEvents.SERVER_STARTING}),
 * so turbo turned on in one world of a game does not carry into the next world. The tester turns
 * it on and off with {@code /projectnublar machine turbo on|off} ({@link MachineCommand}).
 * <p>
 * Game-thread only.
 */
public final class MachineTurbo {
    /** The run time of every job while turbo is on. */
    public static final int RUN_TIME_TICKS = 20;

    private static boolean on;

    private MachineTurbo() {
        throw new AssertionError("No instances");
    }

    /** Returns true while turbo is on. */
    public static boolean isOn() {
        return on;
    }

    /**
     * Turns turbo on or off. A run in progress keeps its progress and finishes when the progress
     * reaches the new run time.
     *
     * @param on true to turn turbo on
     */
    public static void set(boolean on) {
        MachineTurbo.on = on;
    }
}
