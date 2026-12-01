package net.dumbcode.projectnublar.api.fossil;

/**
 * One period's band of the fossil column: the layers {@code minY} to {@code maxY}, both
 * included. Immutable.
 *
 * @param minY the lowest layer of the band
 * @param maxY the highest layer of the band, at least {@code minY}
 */
public record Band(int minY, int maxY) {
    /**
     * Checks that the band holds at least one layer.
     *
     * @throws IllegalArgumentException if {@code minY} is above {@code maxY}
     */
    public Band {
        if (minY > maxY) {
            throw new IllegalArgumentException(
                    "Band min y " + minY + " is above max y " + maxY);
        }
    }
}
