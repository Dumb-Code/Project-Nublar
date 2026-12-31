package net.dumbcode.projectnublar.entity.dinosaur.ai.util;

/**
 * Angles for the simulated steps of a walk, in radians. A crowd plays tens of thousands of steps in
 * a tick, and the methods of {@link Math} for them take most of that time.
 */
final class Angles {
    private static final double FULL = 2 * Math.PI;

    /** The angles of so many equal parts of a tangent from 0 to 1. */
    private static final int PARTS = 256;

    private static final double[] ANGLES = new double[PARTS + 1];

    static {
        for (int i = 0; i <= PARTS; i++) {
            ANGLES[i] = Math.atan(i / (double) PARTS);
        }
    }

    private Angles() {
        throw new AssertionError("No instances");
    }

    /** Returns an angle as -π to π, but for the rounding at the ends. */
    static double wrap(double angle) {
        return Math.abs(angle) <= Math.PI ? angle : angle - FULL * Math.rint(angle / FULL);
    }

    /** Returns the angle of {@link Math#atan2}, at most 1.0E-14 off. */
    static double atan2(double y, double x) {
        double up = Math.abs(y);
        double along = Math.abs(x);
        double large = Math.max(up, along);
        if (!(large > 0 && large < Double.POSITIVE_INFINITY)) {
            return Math.atan2(y, x);
        }
        double tangent = Math.min(up, along) / large;
        int part = (int) (tangent * PARTS + 0.5);
        double known = part / (double) PARTS;
        // The rest is at most 1/512, so three terms of its row are exact.
        double rest = (tangent - known) / (1 + tangent * known);
        double square = rest * rest;
        double angle = ANGLES[part] + rest * (1 - square * (1 / 3D - square / 5));
        if (up > along) {
            angle = Math.PI / 2 - angle;
        }
        if (x < 0) {
            angle = Math.PI - angle;
        }
        return Math.copySign(angle, y);
    }
}
