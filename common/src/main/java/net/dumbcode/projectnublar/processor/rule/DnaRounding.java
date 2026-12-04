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
            return BigDecimal.valueOf(fraction)
                    .divide(HALF_PERCENT, 0, RoundingMode.HALF_UP)
                    .multiply(HALF_PERCENT)
                    .doubleValue();
        }
    },
    WHOLE {
        @Override
        public double apply(double fraction) {
            return BigDecimal.valueOf(fraction).setScale(2, RoundingMode.HALF_UP).doubleValue();
        }
    };

    private static final BigDecimal HALF_PERCENT = new BigDecimal("0.005");

    /** Returns the genome fraction rounded to the selected percentage step, with ties up. */
    public abstract double apply(double fraction);
}
