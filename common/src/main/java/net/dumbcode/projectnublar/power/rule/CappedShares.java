package net.dumbcode.projectnublar.power.rule;

import java.util.Arrays;

/** Even shares of a payment or a ride's extra energy, limited by each source's buffer. */
public final class CappedShares {
    private CappedShares() {
        throw new AssertionError("No instances");
    }

    /**
     * Splits whole FE evenly. What one source cannot give goes to the others. When fewer FE remain
     * than sources with room, the first such sources get one FE each.
     *
     * @param total the amount to split in FE
     * @param capFe each source's limit in FE
     * @param shareFe a separate array of the same length, overwritten with each source's share
     * @return the FE left over when all sources reach their limits
     * @throws IllegalArgumentException for a negative total or cap, unequal lengths or one array
     *     used for both caps and shares
     * @throws NullPointerException if either array is null
     */
    public static long split(long total, int[] capFe, int[] shareFe) {
        if (total < 0) {
            throw new IllegalArgumentException("Negative total in FE: " + total);
        }
        if (capFe.length != shareFe.length || capFe == shareFe) {
            throw new IllegalArgumentException("Use separate cap and share arrays of equal size");
        }
        int open = 0;
        for (int cap : capFe) {
            if (cap < 0) {
                throw new IllegalArgumentException("Negative cap in FE: " + cap);
            }
            if (cap > 0) {
                open++;
            }
        }

        Arrays.fill(shareFe, 0);
        long left = total;
        while (left > 0 && open > 0) {
            long share = Math.max(1L, left / open);
            for (int i = 0; i < capFe.length && left > 0; i++) {
                int room = capFe[i] - shareFe[i];
                if (room > 0) {
                    int give = (int) Math.min(Math.min(share, room), left);
                    shareFe[i] += give;
                    left -= give;
                    if (give == room) {
                        open--;
                    }
                }
            }
        }
        return left;
    }
}
