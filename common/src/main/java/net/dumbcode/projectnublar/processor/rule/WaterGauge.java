package net.dumbcode.projectnublar.processor.rule;

/** Pixel rows and low-water indication for the Processor's tank. */
public final class WaterGauge {
    private WaterGauge() {
        throw new AssertionError();
    }

    /** Returns the filled rows, keeping any water visible and capping an overfull tank. */
    public static int fillRows(int amountMb, int capacityMb, int heightPx) {
        if (amountMb <= 0 || capacityMb <= 0 || heightPx <= 0) {
            return 0;
        }
        long scaled = (long) Math.min(amountMb, capacityMb) * heightPx;
        return Math.max(1, (int) (scaled / capacityMb));
    }

    /** Returns the row nearest to one run's water level, measured from the bottom. */
    public static int notchRow(int perRunMb, int capacityMb, int heightPx) {
        if (capacityMb <= 0 || heightPx <= 0) {
            return 0;
        }
        long scaled = (long) Math.clamp(perRunMb, 0, capacityMb) * heightPx;
        return (int) ((scaled + capacityMb / 2) / capacityMb);
    }

    /** Returns whether the tank has less water than one run requires. */
    public static boolean isLow(int amountMb, int perRunMb) {
        return amountMb < perRunMb;
    }
}
