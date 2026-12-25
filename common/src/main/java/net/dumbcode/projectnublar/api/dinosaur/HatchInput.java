package net.dumbcode.projectnublar.api.dinosaur;

import java.util.Objects;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * What a hatch roll ({@link CloneRoll}) knows beside the genome of the egg. The id of the baby is
 * known before the roll, so the clone saves the horns that its id has always given ({@link
 * HornLook}). The roll only reads the parents.
 *
 * @param babyId the UUID that the animal gets
 * @param origin {@link EggOrigin#LAB} for a printed egg, {@link EggOrigin#NEST} for a bred young
 * @param mother the genome of the mother; null for a lab egg, and for a nest young whose parents
 *     are not known
 * @param father the genome of the father; null when {@code mother} is null
 * @param sex the sex of a young that is rolled already; null when the hatch rolls it
 */
public record HatchInput(
        UUID babyId,
        EggOrigin origin,
        @Nullable DinoData mother,
        @Nullable DinoData father,
        @Nullable Gender sex) {
    /**
     * Checks the components.
     *
     * @throws NullPointerException if the id or the origin is null
     * @throws IllegalArgumentException if only one parent is given, or a lab egg has parents
     */
    public HatchInput {
        Objects.requireNonNull(babyId, "babyId");
        Objects.requireNonNull(origin, "origin");
        if ((mother == null) != (father == null)) {
            throw new IllegalArgumentException("A young has two known parents or none");
        }
        if (mother != null && origin == EggOrigin.LAB) {
            throw new IllegalArgumentException("A lab egg has no parents");
        }
    }

    /**
     * Returns the input of an egg with no known parents, whose sex the hatch rolls.
     *
     * @param babyId the UUID that the animal gets
     * @param origin where the egg comes from
     * @throws NullPointerException if an argument is null
     */
    public static HatchInput of(UUID babyId, EggOrigin origin) {
        return new HatchInput(babyId, origin, null, null, null);
    }
}
