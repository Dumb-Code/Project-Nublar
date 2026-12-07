package net.dumbcode.projectnublar.processor.rule;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Rounding applied to an extracted fraction of a genome. */
public enum DnaRounding {
    NONE {
        @Override
        public double apply(double fraction) {
            return fraction;
        }
    },
    HALF {
        @Override
        public double apply(double fraction) {
            return decimalFraction(fraction)
                    .divide(HALF_PERCENT, 0, RoundingMode.HALF_UP)
                    .multiply(HALF_PERCENT)
                    .doubleValue();
        }
    },
    WHOLE {
        @Override
        public double apply(double fraction) {
            return decimalFraction(fraction).setScale(2, RoundingMode.HALF_UP).doubleValue();
        }
    };

    private static final BigDecimal HALF_PERCENT = new BigDecimal("0.005");

    private static BigDecimal decimalFraction(double fraction) {
        // Discard binary multiplication noise before comparing a yield to a percentage tie.
        return BigDecimal.valueOf(fraction).setScale(15, RoundingMode.HALF_UP);
    }

    /** Returns the genome fraction rounded to the selected percentage step, with ties up. */
    public abstract double apply(double fraction);
}
