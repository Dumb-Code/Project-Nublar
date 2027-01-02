package net.dumbcode.projectnublar.entity.dinosaur.behaviour;

import net.minecraft.util.Mth;

/**
 * Finds an animal that turns round and round on its spot, which is a fault of its behaviour. It
 * adds up how far the animal turns in {@value #WINDOW_TICKS} ticks, to either side. The mod uses it
 * in development runs only. One per animal, for the server's game thread. It makes no objects.
 */
public final class SpinWatch {
    /** The ticks of one window. */
    static final int WINDOW_TICKS = 100;

    /** Who turns less than this in a window does not spin: two full turns. */
    private static final double SPIN_DEGREES = 720;

    /** Who comes this far in a window does not stand on its spot. */
    private static final double SPOT_BLOCKS = 1.5;

    /** The least time from one report to the next. */
    private static final int QUIET_TICKS = 600;

    /** The next tick that counts begins a window. */
    private static final int NO_WINDOW = -1;

    /** The ticks of this window so far, or {@link #NO_WINDOW}. */
    private int ticks = NO_WINDOW;

    private double turnedDegrees;
    private float lastYaw;
    private double startX;
    private double startY;
    private double startZ;

    private boolean hasReported;
    private long reportTime;

    /**
     * Takes one tick of the animal.
     *
     * @param yawDegrees where it looks, in any turn of the circle
     * @param x where it is
     * @param y where it is
     * @param z where it is
     * @param counts whether the animal stands on its own feet. A tick off the ground, as a
     *     passenger or with a rider begins a new window
     * @param now the game time
     * @return true in the tick in which the animal is to be reported
     */
    public boolean tick(float yawDegrees, double x, double y, double z, boolean counts, long now) {
        if (!counts) {
            this.ticks = NO_WINDOW;
            return false;
        }
        if (this.ticks == NO_WINDOW) {
            this.begin(yawDegrees, x, y, z);
            return false;
        }
        this.turnedDegrees += Mth.degreesDifferenceAbs(this.lastYaw, yawDegrees);
        this.lastYaw = yawDegrees;
        this.ticks++;
        if (this.ticks < WINDOW_TICKS) {
            return false;
        }

        boolean isReport =
                this.turnedDegrees >= SPIN_DEGREES
                        && Mth.lengthSquared(x - this.startX, y - this.startY, z - this.startZ)
                                < SPOT_BLOCKS * SPOT_BLOCKS
                        && (!this.hasReported || now - this.reportTime >= QUIET_TICKS);
        if (isReport) {
            this.hasReported = true;
            this.reportTime = now;
        }
        this.begin(yawDegrees, x, y, z);
        return isReport;
    }

    private void begin(float yawDegrees, double x, double y, double z) {
        this.ticks = 0;
        this.turnedDegrees = 0;
        this.lastYaw = yawDegrees;
        this.startX = x;
        this.startY = y;
        this.startZ = z;
    }
}
