package net.dumbcode.projectnublar.client.renderer.bake;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import java.util.function.IntBinaryOperator;
import java.util.function.LongToIntFunction;

/**
 * The recoloured colours of one layer. A layer paints about 100,000 texels with at most some 5,000
 * colours, so each colour is recoloured once for each patch strength and then looked up.
 *
 * <p>Not thread-safe; made for one bake.
 */
final class ColourTable {
    /** The bits of the patch strength, under those of the colour. */
    private static final int STRENGTH_BITS = 8;

    private static final int STRENGTH_MASK = (1 << STRENGTH_BITS) - 1;

    private final Long2IntOpenHashMap recoloured = new Long2IntOpenHashMap();
    private final LongToIntFunction recolour;

    /**
     * Creates an empty table.
     *
     * @param recolour the recolour of a painted texel at a patch strength; it must give the same
     *     colour for the same two values
     */
    ColourTable(IntBinaryOperator recolour) {
        this.recolour =
                entry ->
                        recolour.applyAsInt(
                                (int) (entry >> STRENGTH_BITS), (int) entry & STRENGTH_MASK);
    }

    /**
     * Returns the recoloured colour of a painted texel.
     *
     * @param argb the painted texel
     * @param strength the patch strength, 0 (no patch) to 255
     * @return the colour to lay, ARGB
     */
    int get(int argb, int strength) {
        return this.recoloured.computeIfAbsent(
                (long) argb << STRENGTH_BITS | strength, this.recolour);
    }
}
