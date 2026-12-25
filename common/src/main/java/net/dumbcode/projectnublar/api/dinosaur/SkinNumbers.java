package net.dumbcode.projectnublar.api.dinosaur;

/**
 * How large an animal of a skin set is and how it moves, as the server and the clients both know
 * it. The server has more in the {@link SkinProfile}. Immutable.
 *
 * @param adultHeightBlocks the height of an adult of average size, in blocks
 * @param walkSpeed the walk of an adult, in blocks per second; 0 for a species that names no speed
 * @param runSpeed the run of an adult, in blocks per second; 0 for a species that names no speed
 * @param turnRateDegrees the top turn rate of an adult, in degrees per tick
 * @param hatchlingTurnRateDegrees the top turn rate at hatch, in degrees per tick
 */
public record SkinNumbers(
        double adultHeightBlocks,
        double walkSpeed,
        double runSpeed,
        double turnRateDegrees,
        double hatchlingTurnRateDegrees) {
    /** Returns the numbers of an animal with these two blocks. */
    static SkinNumbers of(SpeciesData.Growth growth, SpeciesData.Movement movement) {
        return new SkinNumbers(
                growth.baseHeightBlocks(),
                movement.walkSpeed().orElse(0.0),
                movement.runSpeed().orElse(0.0),
                movement.turnRateDegPerTick(),
                movement.hatchlingTurnRateDegPerTick());
    }
}
