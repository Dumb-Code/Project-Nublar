package net.dumbcode.projectnublar.client.sequencer.screens;

import net.dumbcode.projectnublar.gui.motion.Easing;

/** Clockwise coverage and colour of the Sequencer's 3 by 3 run indicator. */
public final class RunRing {
    /** D518 mock-up guess in seconds for one turn and grow/shrink cycle. */
    private static final double RING = 4.0 / 3;

    /** The maker's arc grows by six cells from its shortest length of one and a half. */
    private static final double GROWTH = 6;

    private static final double MIN_ARC = 1.5;

    private static final double TRACK_INK_SHARE = .3;
    private static final int PERIMETER = 8;
    // Clockwise perimeter index by screen row and column. The centre has no arc.
    private static final int[] clockwise = {0, 1, 2, 7, -1, 3, 6, 5, 4};

    private RunRing() {
        throw new AssertionError("No instances");
    }

    /** Returns coverage of a cell (x and y each 0 to 2) at the given work time. */
    public static double arcCoverage(int x, int y, double seconds) {
        int cell = clockwise[y * 3 + x];
        if (cell < 0) {
            return 0;
        }
        double phase = (seconds % RING) / RING;
        // Within a cycle the base advances the remaining two cells of the perimeter.
        double base = (PERIMETER - GROWTH) * phase;
        double tail = base + GROWTH * Easing.STANDARD.apply(2 * phase - 1);
        double head = base + MIN_ARC + GROWTH * Easing.STANDARD.apply(2 * phase);
        return MeterLook.coverage(cell, tail, head)
                + MeterLook.coverage(cell + PERIMETER, tail, head);
    }

    /** Returns the running picture before the work share blends it with the idle marks. */
    public static int colour(int x, int y, double seconds) {
        int paper = ScreenColours.paper(y);
        if (x == 1 && y == 1) {
            return paper;
        }
        int track = ScreenColours.mix(paper, ScreenColours.DARK_INK, TRACK_INK_SHARE);
        return ScreenColours.mix(track, ScreenColours.LIGHT_INK, arcCoverage(x, y, seconds));
    }
}
