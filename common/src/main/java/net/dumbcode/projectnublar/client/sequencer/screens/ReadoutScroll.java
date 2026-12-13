package net.dumbcode.projectnublar.client.sequencer.screens;

/** Position and velocity of one readout strip, owned by the render thread. */
public final class ReadoutScroll {
    /** Readout rows in the D518 strip, including the artist's seven rows. */
    public static final int ROWS = 20;

    /** D518 guess for the readout's cruise speed in rows per second. */
    private static final double SPEED = 5;

    /** D518 guess in seconds to reach cruise speed from rest. */
    private static final double RAMP = .8;

    /** D518 guess in seconds to glide to the first row after work stops. */
    private static final double SETTLE = 1.8;

    /** Minimum forward travel in the maker's settle formula, in rows. */
    private static final double SETTLE_LEAD = 3;

    private double row;
    private double speed;
    private boolean wasWorking;
    private double settleAge = SETTLE;
    private double startRow;
    private double startSpeed;
    private double distance;

    /**
     * Advances a finite, nonnegative frame interval from the currently visible row and velocity.
     */
    public void step(double frameSeconds, boolean working) {
        if (working) {
            glide(frameSeconds);
        } else {
            if (wasWorking) {
                startRow = row;
                startSpeed = speed;
                // A fast interrupted settle may need more braking distance for a monotone cubic.
                double lead = Math.max(SETTLE_LEAD, speed * SETTLE / 3);
                distance = Math.ceil((row + lead) / ROWS) * ROWS - row;
                settleAge = 0;
            }
            if (settleAge < SETTLE) {
                settle(frameSeconds);
            }
        }
        wasWorking = working;
    }

    private void glide(double seconds) {
        double remainingRamp = Math.abs(SPEED - speed) * RAMP / SPEED;
        double rampTime = Math.min(seconds, remainingRamp);
        double nextSpeed =
                rampTime == remainingRamp
                        ? SPEED
                        : speed + Math.copySign(SPEED / RAMP * rampTime, SPEED - speed);
        row = (row + (speed + nextSpeed) * rampTime / 2 + SPEED * (seconds - rampTime)) % ROWS;
        speed = nextSpeed;
    }

    private void settle(double seconds) {
        settleAge = Math.min(SETTLE, settleAge + seconds);
        double u = settleAge / SETTLE;
        double left = 1 - u;
        // Cubic Hermite interpolation with the captured entry velocity and zero exit velocity.
        row =
                (startRow + distance * u * u * (3 - 2 * u) + startSpeed * SETTLE * u * left * left)
                        % ROWS;
        speed = 6 * distance * u * left / SETTLE + startSpeed * left * (1 - 3 * u);
    }

    /** Returns the fractional row within the repeating strip. */
    public double row() {
        return row;
    }

    /** Returns the current forward velocity in rows per second. */
    public double speed() {
        return speed;
    }
}
