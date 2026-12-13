package net.dumbcode.projectnublar.power.rule;

/** Integer prices for delivering whole FE over a line with a loss in ten-thousandths. */
public final class ConduitLoss {
    private static final int FULL_LINE = 10_000;
    private static final int MAX_LOSS = 9000;
    private static final int HUNDREDTHS = 100;
    private static final int PERCENT = 100;

    private ConduitLoss() {
        throw new AssertionError("No instances");
    }

    /**
     * Returns the source cost of a delivery, rounded up to a hundredth of an FE.
     *
     * @param deliveredFe the amount received in whole FE
     * @param loss the line loss in ten-thousandths
     * @throws IllegalArgumentException if the amount is negative or the loss is outside 0 to 9000
     */
    public static long price(int deliveredFe, int loss) {
        if (deliveredFe < 0) {
            throw new IllegalArgumentException("Negative delivery in FE: " + deliveredFe);
        }
        checkLoss(loss);
        long hundredths = (long) deliveredFe * HUNDREDTHS;
        return loss == 0 ? hundredths : Math.ceilDiv(hundredths * FULL_LINE, FULL_LINE - loss);
    }

    static void checkLoss(int loss) {
        if (loss < 0 || loss > MAX_LOSS) {
            throw new IllegalArgumentException("Line loss outside 0 to " + MAX_LOSS + ": " + loss);
        }
    }

    /**
     * Rounds a summed price in hundredths up to the whole FE the sources send.
     *
     * @throws IllegalArgumentException if the price is negative
     */
    public static long wholeFe(long hundredths) {
        if (hundredths < 0) {
            throw new IllegalArgumentException("Negative price in hundredths: " + hundredths);
        }
        return Math.ceilDiv(hundredths, HUNDREDTHS);
    }

    /**
     * Returns the lost share of the rated load as a whole percent, rounding halves up.
     *
     * @param demandFe the rated demand in whole FE
     * @param price the sum of the individual prices in hundredths of an FE
     * @throws IllegalArgumentException if demand is negative or the price cannot cover it
     */
    public static int percent(long demandFe, long price) {
        if (demandFe < 0 || price < 0 || demandFe > price / HUNDREDTHS) {
            throw new IllegalArgumentException("Demand " + demandFe + " FE for price " + price);
        }
        if (price == 0) {
            return 0;
        }
        long lost = price - demandFe * HUNDREDTHS;
        return (int) ((lost * PERCENT + price / 2) / price);
    }
}
