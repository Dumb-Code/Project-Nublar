package net.dumbcode.projectnublar.api.fossil;

import java.util.function.ToIntFunction;
import net.dumbcode.projectnublar.worldgen.FossilRolls;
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
        long total = 0;
        for (int i = 0; i < Quality.BY_RANK.size(); i++) {
            total += weight.applyAsInt(Quality.BY_RANK.get(i));
        }
        if (total <= 0) {
            return null;
        }
        if (total <= Integer.MAX_VALUE) {
            return FossilRolls.pickWeighted(random.nextInt((int) total), Quality.BY_RANK, weight);
        }
        // Each configured weight fits in an int, but their sum can exceed the picker's range.
        long roll = (long) (random.nextDouble() * total);
        for (int i = 0; i < Quality.BY_RANK.size(); i++) {
            Quality quality = Quality.BY_RANK.get(i);
            roll -= weight.applyAsInt(quality);
            if (roll < 0) {
                return quality;
            }
        }
        throw new IllegalStateException("Quality weights changed during the roll");
    }
}
