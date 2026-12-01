package net.dumbcode.projectnublar.api.fossil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.dumbcode.projectnublar.worldgen.FossilRolls;
import net.minecraft.util.RandomSource;

/** Stateless planner for the pieces of one skeleton cluster. */
public final class SkeletonPieces {
    private SkeletonPieces() {
        throw new AssertionError("No instances");
    }

    /**
     * Draws up to the block budget by weight, removing each piece when it reaches its limit.
     * One weighted piece can gain an extra slot. Pieces without a block still occupy slots.
     */
    public static List<FossilSet.Entry> plan(FossilSet set, int blocks, double overMaxChance,
                                             RandomSource random) {
        List<FossilSet.Entry> pieces = set.pieces();
        int total = set.totalWeight();
        if (blocks <= 0 || total <= 0) {
            return List.of();
        }
        var bonus = random.nextDouble() < overMaxChance
                ? FossilRolls.pickWeighted(random.nextInt(total), pieces, FossilSet.Entry::weight)
                : null;
        int[] remaining = new int[pieces.size()];
        long capacity = 0;
        for (int i = 0; i < pieces.size(); i++) {
            var entry = pieces.get(i);
            if (entry.weight() > 0) {
                long limit = (long) entry.quantityMax() + (entry == bonus ? 1 : 0);
                remaining[i] = (int) Math.min(limit, blocks);
                capacity += remaining[i];
            }
        }

        int size = (int) Math.min(blocks, capacity);
        var plan = new ArrayList<FossilSet.Entry>(size);
        for (int draw = 0; draw < size; draw++) {
            int index = pickRemaining(random.nextInt(total), pieces, remaining);
            var chosen = pieces.get(index);
            plan.add(chosen);
            remaining[index]--;
            if (remaining[index] == 0) {
                total -= chosen.weight();
            }
        }
        return Collections.unmodifiableList(plan);
    }

    // The changing limits mask weights by index without building a candidate list for each draw.
    private static int pickRemaining(int roll, List<FossilSet.Entry> pieces, int[] remaining) {
        for (int i = 0; i < remaining.length; i++) {
            if (remaining[i] > 0) {
                roll -= pieces.get(i).weight();
                if (roll < 0) {
                    return i;
                }
            }
        }
        throw new IllegalStateException("Skeleton roll exceeded the remaining weight");
    }
}
