package net.dumbcode.projectnublar.api.fossil;

import java.util.function.ToIntFunction;
import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/** Stateless rolls for a vein's base quality and the quality of each block in it. */
public final class QualitySpread {
    private QualitySpread() {
        throw new AssertionError("No instances");
    }

    /** Picks the base or an adjacent tier using relative weights. Zero spread keeps the base. */
    public static Quality near(Quality base, double roll, double same, double up, double down) {
        double total = same + up + down;
        if (total == 0 || roll < same / total) {
            return base;
        }
        return roll < (same + up) / total ? base.up() : base.down();
    }

    /** Picks a base using the caller's quality weights, or null for a nonpositive total. */
    public static @Nullable Quality base(ToIntFunction<Quality> weight, RandomSource random) {
        int fragmented = weight.applyAsInt(Quality.FRAGMENTED);
        long poorEnd = (long) fragmented + weight.applyAsInt(Quality.POOR);
        long commonEnd = poorEnd + weight.applyAsInt(Quality.COMMON);
        long total = commonEnd + weight.applyAsInt(Quality.PRISTINE);
        if (total <= 0) {
            return null;
        }
        long roll = total <= Integer.MAX_VALUE ? random.nextInt((int) total)
                : (long) (random.nextDouble() * total);
        if (roll < fragmented) {
            return Quality.FRAGMENTED;
        }
        if (roll < poorEnd) {
            return Quality.POOR;
        }
        return roll < commonEnd ? Quality.COMMON : Quality.PRISTINE;
    }
}
