package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * How large an animal of a skin set is and how it moves, as the server and the clients both know
 * it. The server has more in the {@link SkinProfile}. Immutable.
 *
 * @param adultHeightBlocks the height of an adult of average size, in blocks
 * @param walkSpeed the walk of an adult, in blocks per second; 0 for a species that names no speed
 * @param runSpeed the run of an adult, in blocks per second; 0 for a species that names no speed
 * @param ambleSpeed the slowest pace of an adult, in blocks per second: its walk for a species that
 *     names none ({@link SpeciesData.Movement#ambleSpeed})
 * @param turnRateDegrees the top turn rate of an adult, in degrees per tick
 * @param hatchlingTurnRateDegrees the top turn rate at hatch, in degrees per tick
 * @param gait how the clips of the species' model step; empty for a species that shows its walk
 *     clip at every pace. One for the species, so each of its sets has the same
 * @param gaitByModel the gait of each model that does not step as the species' model does, by the
 *     name of the model. The same in each set of a species
 */
public record SkinNumbers(
        double adultHeightBlocks,
        double walkSpeed,
        double runSpeed,
        double ambleSpeed,
        double turnRateDegrees,
        double hatchlingTurnRateDegrees,
        Optional<SpeciesGait> gait,
        Map<String, SpeciesGait> gaitByModel) {
    /**
     * Checks the gait and copies the map.
     *
     * @throws NullPointerException if a component, a name or a gait is null
     */
    public SkinNumbers {
        Objects.requireNonNull(gait, "gait");
        gaitByModel = Map.copyOf(gaitByModel);
    }

    /** The numbers of an animal whose species names no pace and no gait: its amble is its walk. */
    public SkinNumbers(
            double adultHeightBlocks,
            double walkSpeed,
            double runSpeed,
            double turnRateDegrees,
            double hatchlingTurnRateDegrees) {
        this(
                adultHeightBlocks,
                walkSpeed,
                runSpeed,
                walkSpeed,
                turnRateDegrees,
                hatchlingTurnRateDegrees,
                Optional.empty(),
                Map.of());
    }

    /** Returns the numbers of an animal with these two blocks. */
    static SkinNumbers of(SpeciesData.Growth growth, SpeciesData.Movement movement) {
        return new SkinNumbers(
                growth.baseHeightBlocks(),
                movement.walkSpeed().orElse(0.0),
                movement.runSpeed().orElse(0.0),
                movement.ambleSpeed(),
                movement.turnRateDegPerTick(),
                movement.hatchlingTurnRateDegPerTick(),
                movement.gait(),
                movement.options().gaitByModel());
    }

    /** Returns whether an animal with these numbers steps as one with the {@code other} ones. */
    boolean hasGaitsOf(SkinNumbers other) {
        return gait.equals(other.gait) && gaitByModel.equals(other.gaitByModel);
    }

    /** Returns these numbers with the gaits of a species. */
    SkinNumbers withGaits(Optional<SpeciesGait> newGait, Map<String, SpeciesGait> newGaitByModel) {
        return new SkinNumbers(
                adultHeightBlocks,
                walkSpeed,
                runSpeed,
                ambleSpeed,
                turnRateDegrees,
                hatchlingTurnRateDegrees,
                newGait,
                newGaitByModel);
    }
}
