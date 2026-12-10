package net.dumbcode.projectnublar.client.sequencer.screens;

/** The Sequencer mock-up maker's screen palette, in packed RGB. */
public final class ScreenColours {
    private static final int EVEN_PAPER = 0x16181F;
    private static final int ODD_PAPER = 0x1F222A;

    /** Main readout ink. */
    public static final int INK = 0x429ED7;

    /** Dark readout and run-track ink. */
    public static final int DARK_INK = 0x3780C5;

    /** Light readout, run arc and full-width line ink. */
    public static final int LIGHT_INK = 0x4DC3E3;

    /** Green at the base of a meter. */
    public static final int LOW = 0x30B029;

    /** Green above the base and on the monitor stop mark. */
    public static final int HIGH = 0x47C234;

    /** Highlight on a running meter. */
    public static final int SHINE = 0x77D13F;

    /** Empty meter track. */
    public static final int TRACK = 0x667685;

    private static final int DOT = 0xB6EDE4;

    private ScreenColours() {
        throw new AssertionError("No instances");
    }

    /** Returns the alternating paper colour, starting with the darker row at the top. */
    public static int paper(int row) {
        return (row & 1) == 0 ? EVEN_PAPER : ODD_PAPER;
    }

    /** Returns the squeeze line colour at a width share from zero (dot) to one (line). */
    public static int line(double widthShare) {
        double narrow = 1 - widthShare;
        return mix(LIGHT_INK, DOT, narrow * narrow);
    }

    static int mix(int from, int to, double share) {
        return channel(from >> 16, to >> 16, share) << 16
                | channel(from >> 8, to >> 8, share) << 8
                | channel(from, to, share);
    }

    private static int channel(int from, int to, double share) {
        int start = from & 255;
        return (int) Math.round(start + ((to & 255) - start) * share);
    }
}
