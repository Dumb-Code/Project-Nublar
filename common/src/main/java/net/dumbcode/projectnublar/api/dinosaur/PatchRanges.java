package net.dumbcode.projectnublar.api.dinosaur;

/**
 * The numbers that one patch pattern can have: the range of its seed count and of its coverage. A
 * pattern grows from its seeds until it covers its share of the body, so two animals with one
 * pattern still have different patches. The lead approved the picture of each pattern with these
 * ranges, but for the seeds of {@link #FROSTING}. Immutable.
 *
 * @param minSeeds the fewest seeds
 * @param maxSeeds the most seeds
 * @param minCoverage the smallest share of the body that the white covers, 0 to 1
 * @param maxCoverage the largest share of the body that the white covers, 0 to 1
 */
public record PatchRanges(int minSeeds, int maxSeeds, double minCoverage, double maxCoverage) {
    /** {@link PiebaldPattern#EXTREMITIES}; the seeds are the dark islands. */
    static final PatchRanges EXTREMITIES = new PatchRanges(3, 7, 0.50, 0.75);

    /** {@link PiebaldPattern#SPLASHES}. */
    static final PatchRanges SPLASHES = new PatchRanges(12, 30, 0.12, 0.30);

    /** {@link PiebaldPattern#ROUNDED_SPOTS}; the seeds are the dark spots. */
    static final PatchRanges ROUNDED_SPOTS = new PatchRanges(10, 25, 0.60, 0.80);

    /** {@link PiebaldPattern#MOTTLED}. */
    static final PatchRanges MOTTLED = new PatchRanges(40, 100, 0.45, 0.70);

    /**
     * {@link VitiligoPattern#FROSTING}. Only the coverage is that of the approved picture. The
     * seeds are the 5 to 20 spots that the design gives an animal with vitiligo: a start value.
     */
    static final PatchRanges FROSTING = new PatchRanges(5, 20, 0.20, 0.45);

    /** {@link VitiligoPattern#FACE_FIRST}. */
    static final PatchRanges FACE_FIRST = new PatchRanges(5, 12, 0.08, 0.25);

    /**
     * Checks that an animal can save every number in the ranges ({@link PigmentLook}).
     *
     * @throws IllegalArgumentException if a range ends before it starts, or a number is outside
     *     what a {@link PigmentLook} holds
     */
    public PatchRanges {
        PigmentLook.Bounds.checkSeeds(minSeeds);
        PigmentLook.Bounds.checkSeeds(maxSeeds);
        PigmentLook.Bounds.checkShare("minCoverage", minCoverage);
        PigmentLook.Bounds.checkShare("maxCoverage", maxCoverage);
        if (minSeeds > maxSeeds || minCoverage > maxCoverage) {
            throw new IllegalArgumentException(
                    "A range ends before it starts: seeds %d to %d, coverage %s to %s"
                            .formatted(minSeeds, maxSeeds, minCoverage, maxCoverage));
        }
    }
}
